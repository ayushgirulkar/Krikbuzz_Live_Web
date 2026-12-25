import { apiFetch } from "./client.js";

export function askMatch(matchId, question) {
  return apiFetch(`/api/matches/${matchId}/ai/ask`, {
    method: "POST",
    body: JSON.stringify({ question }),
  });
}

export function fetchSummary(matchId) {
  return apiFetch(`/api/matches/${matchId}/ai/summary`);
}
