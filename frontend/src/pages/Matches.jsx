import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { createMatch, listMatches } from "../api/matches.js";
import { useAuth } from "../hooks/useAuth.jsx";

export default function Matches() {
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showNew, setShowNew] = useState(false);
  const [teamA, setTeamA] = useState("");
  const [teamB, setTeamB] = useState("");
  const [venue, setVenue] = useState("");
  const [oversLimit, setOversLimit] = useState(5);

  const { isAdmin } = useAuth();

  async function load() {
    setLoading(true);
    setError("");
    try {
      const data = await listMatches();
      setMatches(data);
    } catch (err) {
      setError(err.message || "Failed to load matches");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
    const interval = window.setInterval(() => {
      listMatches().then(setMatches).catch(() => {});
    }, 5000);
    return () => window.clearInterval(interval);
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    try {
      await createMatch({ teamA, teamB, venue, oversLimit: Number(oversLimit) });
      setTeamA("");
      setTeamB("");
      setVenue("");
      setShowNew(false);
      await load();
    } catch (err) {
      setError(err.message || "Could not create match");
    }
  }

  return (
    <div>
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Live &amp; Upcoming Matches</h1>
          <p className="text-sm text-slate-400">Open any match centre for real-time WebSocket commentary.</p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={load}
            className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:bg-slate-800"
          >
            Refresh
          </button>
          {isAdmin && (
            <button
              type="button"
              onClick={() => setShowNew((s) => !s)}
              className="rounded-lg bg-emerald-500 px-3.5 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400"
            >
              {showNew ? "Close" : "+ New Match"}
            </button>
          )}
        </div>
      </div>

      {showNew && isAdmin && (
        <form
          onSubmit={handleCreate}
          className="mb-6 grid gap-3 rounded-2xl border border-emerald-900/60 bg-slate-900 p-4 sm:grid-cols-5"
        >
          <input
            required
            placeholder="Team A (e.g. RCB)"
            value={teamA}
            onChange={(e) => setTeamA(e.target.value)}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            required
            placeholder="Team B (e.g. KKR)"
            value={teamB}
            onChange={(e) => setTeamB(e.target.value)}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            placeholder="Venue"
            value={venue}
            onChange={(e) => setVenue(e.target.value)}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            type="number"
            min={1}
            max={20}
            value={oversLimit}
            onChange={(e) => setOversLimit(e.target.value)}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
            aria-label="Overs limit"
          />
          <button
            type="submit"
            className="rounded-lg bg-emerald-500 px-4 py-2 text-sm font-bold text-slate-950 hover:bg-emerald-400"
          >
            Create
          </button>
        </form>
      )}

      {error && (
        <div role="alert" className="mb-4 rounded-xl border border-rose-500/40 bg-rose-500/10 p-4 text-sm text-rose-200">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2" aria-busy="true">
          {[1, 2].map((i) => (
            <div key={i} className="h-36 animate-pulse rounded-2xl border border-slate-800 bg-slate-900 p-5" />
          ))}
        </div>
      ) : matches.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-700 p-10 text-center text-sm text-slate-400">
          No matches found yet.
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {matches.map((m) => (
            <Link
              key={m.id}
              to={`/matches/${m.id}`}
              className="group rounded-2xl border border-slate-800 bg-slate-900 p-5 transition hover:border-emerald-500/60 hover:bg-slate-900/80"
            >
              <div className="flex items-center justify-between gap-2">
                <span
                  className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-[11px] font-bold uppercase ${
                    m.status === "LIVE"
                      ? "bg-rose-500/20 text-rose-300"
                      : m.status === "COMPLETED"
                        ? "bg-emerald-500/20 text-emerald-300"
                        : "bg-slate-700/60 text-slate-300"
                  }`}
                >
                  {m.status === "LIVE" && <span className="live-dot h-1.5 w-1.5 rounded-full bg-rose-500" />}
                  {m.status}
                </span>
                <span className="text-xs text-slate-500">{m.oversLimit} overs</span>
              </div>

              <h2 className="mt-3 text-xl font-extrabold text-white group-hover:text-emerald-300">
                {m.teamA} <span className="text-slate-500">vs</span> {m.teamB}
              </h2>
              <p className="mt-0.5 text-xs text-slate-400">{m.venue}</p>

              <div className="mt-4 flex items-end justify-between border-t border-slate-800 pt-3">
                <div>
                  <p className="text-xs text-slate-400">{m.scorecard.battingTeam}</p>
                  <p className="text-xl font-black tabular-nums text-emerald-400">
                    {m.scorecard.runs}/{m.scorecard.wickets}{" "}
                    <span className="text-sm font-medium text-slate-400">({m.scorecard.overs})</span>
                  </p>
                </div>
                <span className="text-xs font-semibold text-emerald-400 group-hover:translate-x-0.5 transition">
                  Open Match Centre →
                </span>
              </div>
              {m.resultText && <p className="mt-2 text-xs font-medium text-emerald-300">{m.resultText}</p>}
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
