/**
 * Krikbuzz WebSocket load & gap test (50 concurrent clients, asserts 0 seq gap).
 *
 * Uses Node.js 22 built-in WebSocket (no npm install required).
 *
 * Usage:
 *   node load.js
 *   MATCH_ID=1 CLIENTS=50 WS_BASE=ws://localhost:8080 DURATION_MS=15000 node load.js
 */

const WS_BASE = process.env.WS_BASE || "ws://localhost:8080";
const MATCH_ID = process.env.MATCH_ID || "1";
const CLIENTS = Number(process.env.CLIENTS || 50);
const DURATION_MS = Number(process.env.DURATION_MS || 12000);
const LAST_SEQ = Number(process.env.LAST_SEQ || 0);

const url = `${WS_BASE}/ws/matches/${MATCH_ID}?lastSeq=${LAST_SEQ}`;

console.log(`Connecting ${CLIENTS} WebSocket clients to ${url} for ${DURATION_MS}ms...`);

const stats = [];
let connected = 0;
let errors = 0;

function connectClient(index) {
  const client = {
    index,
    seqs: new Set(),
    ordered: [],
    messages: 0,
    opened: false,
    failed: false,
  };
  stats.push(client);

  const ws = new WebSocket(url);

  ws.addEventListener("open", () => {
    client.opened = true;
    connected++;
  });

  ws.addEventListener("message", (event) => {
    client.messages++;
    try {
      const data = JSON.parse(event.data);
      if (data.type === "ball" && typeof data.seq === "number") {
        if (!client.seqs.has(data.seq)) {
          client.seqs.add(data.seq);
          client.ordered.push(data.seq);
        }
      }
    } catch {
      // Ignore non-JSON heartbeat payloads
    }
  });

  ws.addEventListener("error", () => {
    client.failed = true;
    errors++;
  });

  return ws;
}

const sockets = [];
for (let i = 0; i < CLIENTS; i++) {
  sockets.push(connectClient(i));
}

setTimeout(() => {
  let totalGaps = 0;
  let maxSeqSeen = 0;
  let totalBallsReceived = 0;

  for (const c of stats) {
    const sorted = [...c.seqs].sort((a, b) => a - b);
    totalBallsReceived += sorted.length;
    if (sorted.length > 0) {
      maxSeqSeen = Math.max(maxSeqSeen, sorted[sorted.length - 1]);
      for (let i = 1; i < sorted.length; i++) {
        const gap = sorted[i] - sorted[i - 1] - 1;
        if (gap > 0) {
          totalGaps += gap;
          console.error(`Client #${c.index} gap between seq ${sorted[i - 1]} and ${sorted[i]}`);
        }
      }
    }
  }

  for (const ws of sockets) {
    try {
      ws.close();
    } catch {
      // ignore close errors
    }
  }

  console.log("=== LOAD TEST SUMMARY ===");
  console.log(`Clients connected : ${connected}/${CLIENTS}`);
  console.log(`Socket errors     : ${errors}`);
  console.log(`Total ball events : ${totalBallsReceived}`);
  console.log(`Max seq seen      : ${maxSeqSeen}`);
  console.log(`Total seq gaps    : ${totalGaps}`);

  if (connected === CLIENTS && errors === 0 && totalGaps === 0) {
    console.log("PASS: 50 clients check passed with 0 gap!");
    process.exit(0);
  } else {
    console.error("FAIL: Check connection count, errors, or sequence gaps.");
    process.exit(1);
  }
}, DURATION_MS);
