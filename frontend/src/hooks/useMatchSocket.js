import { useEffect, useRef, useState } from "react";

function buildWsUrl(matchId, lastSeq) {
  const configured = import.meta.env.VITE_WS_BASE;
  if (configured) {
    return `${configured}/ws/matches/${matchId}?lastSeq=${lastSeq}`;
  }
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  return `${protocol}//${window.location.host}/ws/matches/${matchId}?lastSeq=${lastSeq}`;
}

export function useMatchSocket(matchId, { onEvent } = {}) {
  const [status, setStatus] = useState("connecting");
  const [scorecard, setScorecard] = useState(null);
  const [balls, setBalls] = useState([]);
  const [lastSeq, setLastSeq] = useState(0);

  const lastSeqRef = useRef(0);
  const seenSeqRef = useRef(new Set());
  const onEventRef = useRef(onEvent);
  onEventRef.current = onEvent;

  useEffect(() => {
    if (!matchId) return;

    let cancelled = false;
    let socket = null;
    let reconnectTimer = null;
    let pingTimer = null;
    let attempt = 0;

    // Reset state when switching matches
    lastSeqRef.current = 0;
    seenSeqRef.current = new Set();
    setLastSeq(0);
    setBalls([]);
    setScorecard(null);
    setStatus("connecting");

    function connect() {
      if (cancelled) return;
      setStatus(attempt === 0 ? "connecting" : "reconnecting");
      const url = buildWsUrl(matchId, lastSeqRef.current);
      socket = new WebSocket(url);

      socket.addEventListener("open", () => {
        if (cancelled) return;
        attempt = 0;
        setStatus("connected");
        pingTimer = window.setInterval(() => {
          if (socket?.readyState === WebSocket.OPEN) {
            socket.send("ping");
          }
        }, 25000);
      });

      socket.addEventListener("message", (event) => {
        if (cancelled) return;
        let msg;
        try {
          msg = JSON.parse(event.data);
        } catch {
          return;
        }
        if (msg.type === "pong") return;

        if (msg.type === "snapshot" || msg.type === "scorecard") {
          setScorecard(msg.payload);
        } else if (msg.type === "cycle_reset") {
          setScorecard(msg.payload);
          setBalls([]);
          seenSeqRef.current = new Set();
        } else if (msg.type === "ball" && msg.payload) {
          const ball = msg.payload;
          if (!seenSeqRef.current.has(ball.seq)) {
            seenSeqRef.current.add(ball.seq);
            if (ball.seq > lastSeqRef.current) {
              lastSeqRef.current = ball.seq;
              setLastSeq(ball.seq);
            }
            setBalls((prev) => [...prev, ball].sort((a, b) => a.seq - b.seq));
          }
        }

        if (onEventRef.current) {
          onEventRef.current(msg);
        }
      });

      socket.addEventListener("close", () => {
        window.clearInterval(pingTimer);
        if (cancelled) return;
        setStatus("disconnected");
        attempt++;
        const delay = Math.min(1000 * Math.pow(1.5, attempt), 8000);
        reconnectTimer = window.setTimeout(connect, delay);
      });

      socket.addEventListener("error", () => {
        try {
          socket?.close();
        } catch {
          // ignore
        }
      });
    }

    connect();

    return () => {
      cancelled = true;
      window.clearInterval(pingTimer);
      window.clearTimeout(reconnectTimer);
      try {
        socket?.close();
      } catch {
        // ignore
      }
    };
  }, [matchId]);

  return { status, scorecard, balls, lastSeq, setScorecard, setBalls };
}
