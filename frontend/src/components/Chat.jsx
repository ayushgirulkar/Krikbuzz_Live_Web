import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { fetchChatMessages, postChatMessage } from "../api/chat.js";
import { useAuth } from "../hooks/useAuth.jsx";

export default function Chat({ matchId, lastEvent }) {
  const { user } = useAuth();
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState("");
  const [error, setError] = useState("");
  const [sending, setSending] = useState(false);
  const bottomRef = useRef(null);

  useEffect(() => {
    if (!matchId) return;
    fetchChatMessages(matchId).then(setMessages).catch(() => {});
  }, [matchId]);

  useEffect(() => {
    if (lastEvent?.type === "chat" && lastEvent.payload) {
      const incoming = lastEvent.payload;
      setMessages((prev) => (prev.some((m) => m.id === incoming.id) ? prev : [...prev, incoming]));
    }
  }, [lastEvent]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }, [messages.length]);

  async function handleSend(e) {
    e.preventDefault();
    if (!text.trim()) return;
    setError("");
    setSending(true);
    try {
      const created = await postChatMessage(matchId, text.trim());
      setMessages((prev) => (prev.some((m) => m.id === created.id) ? prev : [...prev, created]));
      setText("");
    } catch (err) {
      if (err.status === 429) {
        setError("Rate limit (429): max 5 messages per minute. Take a breather!");
      } else if (err.status === 422) {
        setError(`Moderation (422): ${err.message}`);
      } else {
        setError(err.message || "Could not send message");
      }
    } finally {
      setSending(false);
    }
  }

  return (
    <section className="rounded-2xl border border-slate-800 bg-slate-900/90 p-4 sm:p-5" aria-label="Live fan chat">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-bold uppercase tracking-wider text-slate-300">Live Chat</h2>
        <span className="text-[11px] text-slate-500">5 msgs / min · Moderated</span>
      </div>

      <div className="mb-3 max-h-60 space-y-2 overflow-y-auto rounded-xl border border-slate-800/70 bg-slate-950/60 p-3">
        {messages.length === 0 ? (
          <p className="py-6 text-center text-xs text-slate-500">No messages yet. Say hi to fellow fans!</p>
        ) : (
          messages.map((m) => (
            <div key={m.id} className="text-xs leading-relaxed">
              <span className="font-bold text-emerald-300">{m.userName}</span>
              <span className="ml-1.5 text-[10px] text-slate-500">
                {new Date(m.createdAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}
              </span>
              <p className="text-slate-200">{m.text}</p>
            </div>
          ))
        )}
        <div ref={bottomRef} />
      </div>

      {!user ? (
        <p className="text-center text-xs text-slate-400">
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Sign in
          </Link>{" "}
          to join the conversation.
        </p>
      ) : (
        <form onSubmit={handleSend} className="space-y-2">
          {error && (
            <div role="alert" className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
              {error}
            </div>
          )}
          <div className="flex gap-2">
            <label htmlFor="chat-input" className="sr-only">
              Chat message
            </label>
            <input
              id="chat-input"
              type="text"
              maxLength={500}
              value={text}
              onChange={(e) => setText(e.target.value)}
              placeholder="React to the latest ball…"
              className="flex-1 rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-emerald-400 focus:outline-none"
            />
            <button
              type="submit"
              disabled={sending || !text.trim()}
              className="rounded-xl bg-emerald-500 px-4 py-2 text-xs font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              Send
            </button>
          </div>
        </form>
      )}
    </section>
  );
}
