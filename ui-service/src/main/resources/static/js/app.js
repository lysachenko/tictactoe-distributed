(() => {
  const POLL_INTERVAL_MS = 550;

  const boardEl = document.getElementById('board');
  const cells = Array.from(boardEl.querySelectorAll('.cell'));
  const winLineEl = document.getElementById('win-line');
  const startButton = document.getElementById('start-button');
  const statusDot = document.getElementById('status-dot');
  const statusText = document.getElementById('status-text');
  const errorBanner = document.getElementById('error-banner');
  const moveLog = document.getElementById('move-log');
  const sessionIdLabel = document.getElementById('session-id-label');

  const WINNING_LINES = [
    [0, 1, 2], [3, 4, 5], [6, 7, 8], // rows
    [0, 3, 6], [1, 4, 7], [2, 5, 8], // columns
    [0, 4, 8], [2, 4, 6]             // diagonals
  ];

  let pollTimer = null;
  let stompClient = null;
  let eventSource = null;
  let renderedMoveCount = 0;
  let currentWinLine = null;

  const STATUS_LABELS = {
    CREATED: 'Ready',
    IN_PROGRESS: 'In progress',
    X_WON: 'X wins',
    O_WON: 'O wins',
    DRAW: 'Draw',
    FAILED: 'Simulation failed'
  };

  const TERMINAL_STATUSES = new Set(['X_WON', 'O_WON', 'DRAW', 'FAILED']);

  function setStatus(status) {
    statusText.textContent = STATUS_LABELS[status] ?? status;
    statusDot.className = 'status-dot';
    if (status === 'IN_PROGRESS') {
      statusDot.classList.add('playing');
    }
    if (status === 'X_WON' || status === 'O_WON') {
      statusDot.classList.add('won');
    }
    if (status === 'DRAW') {
      statusDot.classList.add('draw');
    }
    if (status === 'FAILED') {
      statusDot.classList.add('failed');
    }
  }

  function renderBoard(board) {
    for (let i = 0; i < 9; i++) {
      const symbol = board[i];
      const cell = cells[i];
      if (symbol === '_') {
        if (cell.textContent !== '') {
          cell.textContent = '';
          cell.className = 'cell';
        }
        continue;
      }
      // Already rendered on a previous tick - skip it. Re-touching the class list here (even to
      // the same classes) restarts the .filled 'pop' animation and can clobber the 'win' class
      // that updateWinLine() adds separately, leaving the cell visibly stuck mid-animation.
      if (cell.textContent === symbol) {
        continue;
      }
      cell.textContent = symbol;
      cell.classList.add('filled', symbol.toLowerCase());
    }
  }

  function findWinningLine(board) {
    for (const line of WINNING_LINES) {
      const [a, b, c] = line;
      if (board[a] !== '_' && board[a] === board[b] && board[b] === board[c]) {
        return line;
      }
    }
    return null;
  }

  function clearWinLine() {
    currentWinLine = null;
    cells.forEach(c => c.classList.remove('win'));
    winLineEl.classList.remove('visible');
  }

  function drawWinLine(line) {
    const [a, , c] = line;
    const boardRect = boardEl.getBoundingClientRect();
    const rectA = cells[a].getBoundingClientRect();
    const rectC = cells[c].getBoundingClientRect();

    const x1 = rectA.left + rectA.width / 2 - boardRect.left;
    const y1 = rectA.top + rectA.height / 2 - boardRect.top;
    const x2 = rectC.left + rectC.width / 2 - boardRect.left;
    const y2 = rectC.top + rectC.height / 2 - boardRect.top;

    const dx = x2 - x1;
    const dy = y2 - y1;
    const len = Math.hypot(dx, dy);
    const ux = len === 0 ? 0 : dx / len;
    const uy = len === 0 ? 0 : dy / len;

    // Extend past the outer cells' centers so the line reaches their edges.
    const extend = rectA.width * 0.4;
    const startX = x1 - ux * extend;
    const startY = y1 - uy * extend;
    const totalLength = len + extend * 2;
    const angle = Math.atan2(dy, dx) * (180 / Math.PI);

    winLineEl.style.width = `${totalLength}px`;
    winLineEl.style.left = `${startX}px`;
    winLineEl.style.top = `${startY}px`;
    winLineEl.style.transform = `rotate(${angle}deg)`;
    winLineEl.classList.add('visible');

    cells.forEach(cell => cell.classList.remove('win'));
    line.forEach(i => cells[i].classList.add('win'));
  }

  function updateWinLine(board, status) {
    if (status !== 'X_WON' && status !== 'O_WON') {
      clearWinLine();
      return;
    }
    const line = findWinningLine(board);
    if (!line) {
      clearWinLine();
      return;
    }
    currentWinLine = line;
    drawWinLine(line);
  }

  window.addEventListener('resize', () => {
    if (currentWinLine) {
      drawWinLine(currentWinLine);
    }
  });

  function renderMoveLog(moveHistory) {
    if (moveHistory.length === 0) {
      return;
    }
    if (renderedMoveCount === 0) {
      moveLog.innerHTML = '';
    }
    for (let i = renderedMoveCount; i < moveHistory.length; i++) {
      const move = moveHistory[i];
      const li = document.createElement('li');
      const playerSpan = `<span class="player-${move.player.toLowerCase()}">${move.player}</span>`;
      li.innerHTML = `<span>#${i
      + 1} ${playerSpan} &rarr; cell ${move.position}</span>`;
      moveLog.appendChild(li);
    }
    renderedMoveCount = moveHistory.length;
  }

  function showError(message) {
    errorBanner.textContent = message;
    errorBanner.hidden = false;
  }

  function clearError() {
    errorBanner.hidden = true;
    errorBanner.textContent = '';
  }

  async function createSession() {
    const response = await fetch(`${SESSION_API_BASE}`, {method: 'POST'});
    if (!response.ok) {
      throw new Error(`Failed to create session (HTTP ${response.status})`);
    }
    return response.json();
  }

  async function triggerSimulation(sessionId) {
    const response = await fetch(`${SESSION_API_BASE}/${sessionId}/simulate`,
        {method: 'POST'});
    if (!response.ok) {
      const body = await safeJson(response);
      throw new Error(body?.message
          ?? `Simulation request failed (HTTP ${response.status})`);
    }
  }

  async function fetchSession(sessionId) {
    const response = await fetch(`${SESSION_API_BASE}/${sessionId}`);
    if (!response.ok) {
      throw new Error(
          `Failed to fetch session status (HTTP ${response.status})`);
    }
    return response.json();
  }

  async function safeJson(response) {
    try {
      return await response.json();
    } catch {
      return null;
    }
  }

  function stopPolling() {
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  function stopRealtime() {
    if (stompClient) {
      stompClient.disconnect();
      stompClient = null;
    }
  }

  function stopSse() {
    if (eventSource) {
      eventSource.close();
      eventSource = null;
    }
  }

  // Applies a session payload to the UI, regardless of whether it arrived via polling, a
  // WebSocket push or an SSE event - all three carry the same SessionResponse shape.
  function applyUpdate(session) {
    renderBoard(session.board);
    renderMoveLog(session.moveHistory ?? []);
    setStatus(session.status);
    updateWinLine(session.board, session.status);

    if (session.status === 'FAILED' && session.errorMessage) {
      showError(session.errorMessage);
    }

    if (TERMINAL_STATUSES.has(session.status)) {
      stopPolling();
      stopRealtime();
      stopSse();
      startButton.disabled = false;
    }
  }

  function pollSession(sessionId) {
    stopPolling();
    pollTimer = setInterval(async () => {
      try {
        applyUpdate(await fetchSession(sessionId));
      } catch (err) {
        showError(err.message);
        stopPolling();
        startButton.disabled = false;
      }
    }, POLL_INTERVAL_MS);
  }

  // Subscribes to the Session Service's STOMP topic for this session instead of polling.
  // Connects directly to the Session Service (not through the Gateway - see WebSocketConfig
  // on the Session Service for why) so this only works when that service allows it.
  function subscribeRealtime(sessionId) {
    stopRealtime();
    const socket = new SockJS(SESSION_WEBSOCKET_URL);
    stompClient = Stomp.over(socket);
    stompClient.debug = null;
    stompClient.connect({}, () => {
      stompClient.subscribe(`/topic/sessions/${sessionId}`, message => {
        applyUpdate(JSON.parse(message.body));
      });
    }, err => {
      showError('Realtime connection failed, falling back to polling: ' + err);
      pollSession(sessionId);
    });
  }

  // Subscribes via Server-Sent Events instead of polling. Unlike the WebSocket path, this rides
  // the same Gateway-proxied SESSION_API_BASE - SSE is plain HTTP, no special routing needed.
  function subscribeSse(sessionId) {
    stopSse();
    eventSource = new EventSource(`${SESSION_API_BASE}/${sessionId}/stream`);
    eventSource.onmessage = event => {
      applyUpdate(JSON.parse(event.data));
    };
    eventSource.onerror = () => {
      // EventSource fires 'error' for transient auto-reconnect attempts too (readyState
      // CONNECTING); only treat it as a real failure once the browser has given up (CLOSED).
      if (eventSource && eventSource.readyState === EventSource.CLOSED) {
        showError('Realtime connection failed, falling back to polling');
        stopSse();
        pollSession(sessionId);
      }
    };
  }

  async function startSimulation() {
    clearError();
    startButton.disabled = true;
    renderedMoveCount = 0;
    moveLog.innerHTML = '<li class="move-log-empty">No moves yet. Press start.</li>';
    cells.forEach(c => {
      c.textContent = '';
      c.className = 'cell';
    });
    clearWinLine();
    setStatus('CREATED');
    stopPolling();
    stopRealtime();
    stopSse();

    try {
      const session = await createSession();
      sessionIdLabel.textContent = session.sessionId;

      if (REALTIME_MODE === 'websocket') {
        subscribeRealtime(session.sessionId);
      } else if (REALTIME_MODE === 'sse') {
        subscribeSse(session.sessionId);
      } else {
        pollSession(session.sessionId);
      }

      await triggerSimulation(session.sessionId);
      // Final state will be picked up by the ongoing poll/subscription; do one more
      // immediate fetch so the UI doesn't wait for the next tick or a missed push.
      applyUpdate(await fetchSession(session.sessionId));
    } catch (err) {
      showError(err.message);
      stopPolling();
      stopRealtime();
      stopSse();
      startButton.disabled = false;
    }
  }

  startButton.addEventListener('click', startSimulation);
})();
