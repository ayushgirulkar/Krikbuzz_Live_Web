import { useState } from "react";
import { Link } from "react-router-dom";
import { askMatch, fetchSummary } from "../api/ai.js";
import { useAuth } from "../hooks/useAuth.jsx";

const SUGGESTIONS = [
  "What is the current score and run rate?",
  "Who is the top batter?",
  "Who is the leading bowler?",
  "What was the weather?",
];

export default function Ask({ matchId }) {
  const { user } = useAuth();
  const [question, setQuestion] = useState("");
  const [response, setResponse] = useState(null);
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submitQuestion(qText) {
    const q = (qText ?? question).trim();
    if (!q) return;
    setError("");
    setLoading(true);
    setResponse(null);
    try {
      const res = await askMatch(matchId, q);
      setResponse({ question: q, ...res });
      if (!qText) setQuestion("");
    } catch (err) {
      setError(err.message || "Could not ask the match");
    } finally {
      setLoading(false);
    }
  }

  async function handleSummary() {
    setError("");
    setLoading(true);
    try {
      const res = await fetchSummary(matchId);
      setSummary(res);
    } catch (err) {
      setError(err.message || "Could not generate summary");
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="rounded-2xl border border-slate-800 bg-slate-900/90 p-4 sm:p-5" aria-label="Ask the match AI">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-sm font-bold uppercase tracking-wider text-slate-300">Ask the Match (AI)</h2>
          <p className="text-[11px] text-slate-500">Gemini primary · Groq backup · Refuses if data is missing</p>
        </div>
        {user && (
          <button
            type="button"
            onClick={handleSummary}
            disabled={loading}
            className="rounded-lg border border-emerald-700/60 bg-emerald-950/40 px-2.5 py-1 text-[11px] font-semibold text-emerald-300 hover:bg-emerald-900/50 disabled:opacity-50"
          >
            Match Summary
          </button>
        )}
      </div>

      {!user ? (
        <p className="rounded-xl border border-dashed border-slate-700 p-4 text-center text-xs text-slate-400">
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Sign in
          </Link>{" "}
          to ask factual questions grounded strictly in live match data.
        </p>
      ) : (
        <div className="space-y-3">
          <div className="flex flex-wrap gap-1.5">
            {SUGGESTIONS.map((s) => (
              <button
                key={s}
                type="button"
                onClick={() => {
                  setQuestion(s);
                  submitQuestion(s);
                }}
                className="rounded-full border border-slate-700 bg-slate-950 px-2.5 py-1 text-[11px] text-slate-300 hover:border-emerald-500/60 hover:text-white"
              >
                {s}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              submitQuestion();
            }}
            className="flex gap-2"
          >
            <label htmlFor="ask-input" className="sr-only">
              Ask a question about this match
            </label>
            <input
              id="ask-input"
              type="text"
              maxLength={300}
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              placeholder="Ask about score, run rate, top batter, last ball…"
              className="flex-1 rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-emerald-400 focus:outline-none"
            />
            <button
              type="submit"
              disabled={loading || !question.trim()}
              className="rounded-xl bg-emerald-500 px-4 py-2 text-xs font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              {loading ? "…" : "Ask"}
            </button>
          </form>

          {error && (
            <div role="alert" className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
              {error}
            </div>
          )}

          {response && (
            <div
              role="status"
              className={`rounded-xl border px-3.5 py-3 text-xs leading-relaxed ${
                response.refusal
                  ? "border-amber-500/40 bg-amber-500/10 text-amber-100"
                  : "border-emerald-500/40 bg-emerald-500/10 text-emerald-100"
              }`}
            >
              <div className="mb-1 flex items-center justify-between text-[10px] font-bold uppercase tracking-wide opacity-80">
                <span>{response.refusal ? "Refused — Insufficient Data" : "Grounded Answer"}</span>
                <span>{response.provider}</span>
              </div>
              <p className="font-medium text-white">{response.answer}</p>
            </div>
          )}

          {summary && (
            <div className="rounded-xl border border-sky-500/40 bg-sky-500/10 px-3.5 py-3 text-xs text-sky-100">
              <div className="mb-1 flex items-center justify-between text-[10px] font-bold uppercase tracking-wide opacity-80">
                <span>AI Summary</span>
                <span>{summary.provider}</span>
              </div>
              <p>{summary.summary}</p>
            </div>
          )}
        </div>
      )}
    </section>
  );
}
