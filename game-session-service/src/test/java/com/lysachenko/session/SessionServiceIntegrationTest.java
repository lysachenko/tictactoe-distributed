package com.lysachenko.session;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class SessionServiceIntegrationTest {

  private static WireMockServer wireMockServer;

  @LocalServerPort
  private int port;

  @Autowired
  private TestRestTemplate restTemplate;

  @DynamicPropertySource
  static void engineBaseUrl(DynamicPropertyRegistry registry) {
    wireMockServer = new WireMockServer(0);
    wireMockServer.start();
    registry.add("game-engine.base-url", () -> "http://localhost:" + wireMockServer.port());
    // These tests only care about the final outcome, not watching it happen; production uses
    // game-session.move-delay-ms from application.yml.
    registry.add("game-session.move-delay-ms", () -> 0);
  }

  @BeforeEach
  void resetStubs() {
    wireMockServer.resetAll();
  }

  @Test
  void fullGameFlow_createSimulateAndReadOutcome() {
    wireMockServer.stubFor(post(urlPathEqualTo("/api/v1/games"))
        .willReturn(okJson("""
            {"gameId":"ignored","board":"_________","status":"IN_PROGRESS"}""")));

    // First poll: empty board, in progress
    wireMockServer.stubFor(get(urlMatching("/api/v1/games/.*"))
        .inScenario("game-flow")
        .whenScenarioStateIs(Scenario.STARTED)
        .willReturn(okJson("""
            {"gameId":"g","board":"_________","status":"IN_PROGRESS"}"""))
        .willSetStateTo("moved-once"));

    wireMockServer.stubFor(post(urlMatching("/api/v1/games/.*/move"))
        .inScenario("game-flow")
        .whenScenarioStateIs("moved-once")
        .willReturn(okJson("""
            {"gameId":"g","board":"XXXO_____","status":"X_WON"}""")));

    // Any subsequent GET returns the same finished state (loop should stop before reaching it)
    wireMockServer.stubFor(get(urlMatching("/api/v1/games/.*"))
        .inScenario("game-flow")
        .whenScenarioStateIs("moved-once")
        .willReturn(okJson("""
            {"gameId":"g","board":"XXXO_____","status":"X_WON"}""")));

    ResponseEntity<String> createResponse = restTemplate.postForEntity("/api/v1/sessions", null, String.class);
    assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    assertThat(createResponse).isNotNull();
    assertThat(createResponse.getBody()).isNotNull();
    String sessionId = extractField(createResponse.getBody(), "sessionId");
    assertThat(sessionId).isNotBlank();

    ResponseEntity<String> simulateResponse =
        restTemplate.postForEntity("/api/v1/sessions/" + sessionId + "/simulate", null, String.class);
    assertThat(simulateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(simulateResponse.getBody()).contains("X_WON");

    ResponseEntity<String> getResponse =
        restTemplate.getForEntity("/api/v1/sessions/" + sessionId, String.class);
    assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(getResponse.getBody()).contains(sessionId);
  }

  @Test
  void getSession_returns404ForUnknownId() {
    ResponseEntity<String> response =
        restTemplate.getForEntity("/api/v1/sessions/does-not-exist", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void createSession_returns502WhenEngineUnreachable() {
    wireMockServer.stubFor(post(urlPathEqualTo("/api/v1/games"))
        .willReturn(aResponse().withStatus(500)));

    ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/sessions", null, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    assertThat(response.getBody()).contains("GAME_ENGINE_UNAVAILABLE");
  }

  private String extractField(String json, String field) {
    // Minimal extraction to avoid pulling in a JSON parser dependency just for this assertion.
    String marker = "\"" + field + "\":\"";
    int start = json.indexOf(marker);
    if (start == -1) {
      return null;
    }
    start += marker.length();
    int end = json.indexOf('"', start);
    return json.substring(start, end);
  }
}
