import { apiFetch } from "./client.js";

export function fetchChatMessages(matchId) {
  return apiFetch(`/api/matches/${matchId}/chat`);
}

export function postChatMessage(matchId, text) {
  return apiFetch(`/api/matches/${matchId}/chat`, {
    method: "POST",
    body: JSON.stringify({ text }),
  });
}
