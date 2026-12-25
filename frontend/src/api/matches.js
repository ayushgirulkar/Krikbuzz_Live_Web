import { apiFetch } from "./client.js";

export function listMatches() {
  return apiFetch("/api/matches");
}

export function getMatch(matchId) {
  return apiFetch(`/api/matches/${matchId}`);
}

export function getScorecard(matchId) {
  return apiFetch(`/api/matches/${matchId}/scorecard`);
}

export function getBalls(matchId, afterSeq) {
  const query = afterSeq != null ? `?afterSeq=${afterSeq}` : "";
  return apiFetch(`/api/matches/${matchId}/balls${query}`);
}

export function simulateAction(matchId, action = "step") {
  return apiFetch(`/api/matches/${matchId}/simulate?action=${action}`, {
    method: "POST",
  });
}

export function createMatch(payload) {
  return apiFetch("/api/matches", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}
