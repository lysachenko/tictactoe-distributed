# Distributed Tic Tac Toe — Microservices

A distributed Tic Tac Toe application where two microservices play an automated game against each other, observable live through a web UI.

Built for the Flamingo Backend Engineer home assignment.

## Architecture

```
                         ┌────────────────────────┐
                         │     API Gateway :8080  │
                         │ (Spring Cloud Gateway  │
                         │   reactive / Netty)    │
                         └────────────┬───────────┘
                    ┌─────────────────┼─────────────────┐
                    ▼                 ▼                 ▼
          ┌───────────────┐  ┌─────────────────┐  ┌────────────────┐
          │  UI Service   │  │ Session Service │  │ Engine Service │
          │     :8083     │  │      :8082      │─▶│     :8081      │
          │  (Thymeleaf)  │  │  (H2 in-memory) │  │ (H2 in-memory) │
          └───────────────┘  └─────────────────┘  └────────────────┘
```

| Service | Responsibility | Storage |
|---|---|---|
| **Game Engine Service** | Board state, move validation, win/draw detection | H2 in-memory (JPA) |
| **Game Session Service** | Session lifecycle, automated move generation, orchestrates play by calling the Engine | H2 in-memory (JPA) |
| **UI Service** | Renders the board, exposes "Start Simulation", polls session status | Thymeleaf + vanilla JS |
| **API Gateway** | Single entry point; routes `/` to UI, `/gs/api/v1/**` to Session Service, `/ge/api/v1/**` to Engine Service, plus the Session Service's WebSocket endpoint | Spring Cloud Gateway (reactive/Netty) |

## Tech stack

| | |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.1.0 / Spring Framework 7 |
| Gateway | Spring Cloud Gateway, reactive/Netty flavor (`spring-cloud-2025.1.2` release train) |
| Inter-service HTTP | Spring `RestClient` |
| Persistence | H2 (in-memory), Spring Data JPA - both services |
| UI | Thymeleaf + vanilla JS (polling by default; WebSocket or SSE push behind `feature.realtime.mode`) |
| API docs | springdoc-openapi - Swagger UI at `/swagger-ui.html` on each service directly, and through the Gateway at `/gs/swagger-ui.html` / `/ge/swagger-ui.html` |
| Build | Maven (multi-module reactor) |
| Testing | JUnit 5, Mockito, AssertJ, `@WebMvcTest`, WireMock, real multi-context integration tests |
| Containerization | Docker multi-stage builds, Docker Compose |

## Configuration (`.env`)

Docker Compose reads `.env` at the project root automatically - it's the one place to flip behavior without touching `docker-compose.yml`. Everything below is a plain edit-and-restart:

| Variable | Values | Effect |
|---|---|---|
| `FEATURE_REALTIME_MODE` | `none` \| `websocket` \| `sse` | How the UI gets live board updates - polling, STOMP/WebSocket push, or SSE push. See "Real-time updates" below. |
| `GAME_SESSION_MOVE_STRATEGY` | `random` \| `rule-based` | How `game-session-service` picks each automated move - uniformly random, or a simple heuristic (win if possible, else block, else center/corner). |
| `ENGINE_PORT`, `SESSION_PORT`, `UI_PORT`, `GATEWAY_PORT` | any free port | Host-side ports each service is published on. |
| `ENGINE_SERVICE_HOST`, `SESSION_SERVICE_HOST`, `UI_SERVICE_HOST` | hostname | Container names / internal DNS hostnames services use to reach each other. Only change if a name collides with something else on your Docker network. |

After editing `.env`, just re-run `docker compose up --build` - no config file elsewhere needs to change.

## Running the whole system

**Requirement: Docker + Docker Compose only.**

```bash
docker compose up --build
```

Then open **http://localhost:8080** and click **Start Simulation**.

This single command builds all four services (multi-stage Maven build inside Docker, no local JDK/Maven required) and starts them wired together, with health checks gating startup order (Engine → Session → UI → Gateway).

To stop:
```bash
docker compose down
```

## API reference

Each service owns its own versioned API path (`/api/v1/...`); the Gateway only adds a per-service routing prefix (`/ge`, `/gs`) on top, stripped before forwarding - see "Through the Gateway" below.

### Game Engine Service ([Swagger UI](http://localhost:8080/ge/swagger-ui.html), or [directly](http://localhost:8081/swagger-ui.html) - optional, only when running the service standalone)

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/games?gameId={id}` | Create a new game |
| `POST` | `/api/v1/games/{gameId}/move` | Submit a move: `{"player":"X","position":4}` |
| `GET` | `/api/v1/games/{gameId}` | Current board + status |

### Game Session Service ([Swagger UI](http://localhost:8080/gs/swagger-ui.html), or [directly](http://localhost:8082/swagger-ui.html) - optional, only when running the service standalone)

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/sessions` | Create a session (also registers a game with the Engine) |
| `POST` | `/api/v1/sessions/{sessionId}/simulate` | Run the automated game to completion |
| `GET` | `/api/v1/sessions/{sessionId}` | Session status, board, move history |

## Testing

```bash
# unit + slice tests, all modules
mvn test

# full-stack integration tests (boots real Engine + Session Service together)
mvn -pl integration-tests -am verify
```

| Layer | What's covered |
|---|---|
| **Unit** | `GameService` win/draw/invalid-move rules, `MoveStrategy` implementations, `SessionService` orchestration (mocked `GameEngineClient`) |
| **Slice** | `@WebMvcTest` for both controllers — request validation, HTTP status mapping |
| **Service integration** | `game-session-service`'s own test boots its full Spring context against a **WireMock** stand-in for the Engine — verifies real HTTP client behavior, error translation (502 on Engine failure), and the full create → simulate → read flow, without needing the real Engine running |
| **Full-stack integration** | `integration-tests` module boots the **real** Game Engine Service and **real** Game Session Service as two separate Spring contexts on random ports and drives a complete automated game through actual HTTP calls between them — no mocks at the service boundary. Also includes a concurrency test firing 5 simultaneous sessions to verify session/game isolation. |

## Real-time updates (optional feature, `none` by default)

By default the UI polls `GET /api/v1/sessions/{id}` every 550ms while a simulation is running — sufficient given `simulate` is itself synchronous and returns the final state directly.

A single 3-way property switches to a push path instead:

```yaml
feature:
  realtime:
    mode: none # none | websocket | sse
```

Set once, in the `.env` file at the project root (`FEATURE_REALTIME_MODE`) — Docker Compose feeds it to both `game-session-service` and `ui-service`, since the two must agree for the feature to work end-to-end.

`game-session-service` picks exactly one `SessionUpdatePublisher` implementation via `@ConditionalOnProperty` on `feature.realtime.mode` (Strategy + Null Object pattern — `SessionService` always calls `publish()` unconditionally and never knows which one it got):

- **`none`** — `NoopSessionUpdatePublisher`. No push; the UI polls.
- **`websocket`** — `WebSocketSessionUpdatePublisher` pushes the same `SessionResponse` payload over a STOMP topic (`/topic/sessions/{id}`) after each move, via `SimpMessagingTemplate`. `app.js` swaps its polling loop for a SockJS/STOMP subscription, connecting through the Gateway's `/gs/ws/**` route (`ui.session-websocket-url: /gs/ws`) rather than `game-session-service`'s port directly - the Gateway's reactive/Netty stack proxies the WebSocket upgrade natively, auto-detecting it via its `WebsocketRoutingFilter` on the same route SockJS's plain-HTTP negotiation requests (e.g. `/ws/info`) also use.
- **`sse`** — `SseSessionUpdatePublisher` pushes via a plain HTTP Server-Sent Events stream (`SseEmitter`, tracked per-session in `SseEmitterRegistry`), exposed at `GET /api/v1/sessions/{id}/stream`. `app.js` subscribes with a browser-native `EventSource` instead. This rides the same `session-api-base-path` through the API Gateway with no special-casing — SSE is just a long-lived HTTP response.

Only the classes for the active mode are loaded — `WebSocketConfig`, `SseEmitterRegistry`, and `SseStreamController` are each gated behind the same `@ConditionalOnProperty`, so e.g. in `sse` mode `/ws/info` 404s and no STOMP broker is registered at all.

To enable, edit `.env`:
```
FEATURE_REALTIME_MODE=sse
```


## Potential improvements / alternative approaches

- **Persistent storage & data recovery** (the assignment's optional enhancement: "consider strategies for persistent storage and data recovery"). Both services go through Spring Data JPA symmetrically, but both still point at H2 in `jdbc:h2:mem:...` mode, so state is lost on restart. Two steps remain, cheapest first:
  1. Switch both services' `spring.datasource.url` from `jdbc:h2:mem:...` to `jdbc:h2:file:...` - zero application code changes, survives a graceful process restart immediately.
  2. For genuine production-grade recovery (backups, point-in-time recovery, access from multiple instances) rather than just surviving a single process's restart, move both from H2 file mode to a real RDBMS (e.g. Postgres).
- Add resilience (retry + circuit breaker, e.g. Resilience4j) around `GameEngineClient` calls instead of a single try/catch translation.
- Persist `Game` history (not just final state) in the Engine for post-game analysis/replay.
- Replace the simple `RuleBasedMoveStrategy` heuristic with a full minimax implementation for a genuinely unbeatable "AI" opponent option.
- `Session.moveHistory` (`@ElementCollection(fetch = EAGER)`) defaults to Hibernate's `FetchMode.SELECT`, so each `findById` issues one extra query for the collection - fine today since every lookup is single-session. If a "list all sessions" endpoint is ever added, that becomes an N+1 (one collection query per row); fix by adding `@Fetch(FetchMode.SUBSELECT)` to collapse it back to a single extra query regardless of how many sessions are loaded.

## Project structure

```
tictactoe-distributed/
├── pom.xml                       # parent, dependency management (Boot 4.1.0 / Cloud 2025.1.2 / Java 25)
├── docker-compose.yml
├── game-engine-service/
├── game-session-service/
├── ui-service/
├── api-gateway/
└── integration-tests/            # full-stack tests spanning engine + session
```
