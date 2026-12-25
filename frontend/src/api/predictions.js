import { apiFetch } from "./client.js";

export function submitPrediction(matchId, payload) {
  return apiFetch(`/api/matches/${matchId}/predictions`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function fetchMyPredictions(matchId) {
  return apiFetch(`/api/matches/${matchId}/predictions/me`);
}

export function fetchLeaderboard(matchId) {
  return apiFetch(`/api/matches/${matchId}/leaderboard`);
}
