import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { fetchLeaderboard, fetchMyPredictions, submitPrediction } from "../api/predictions.js";
import { useAuth } from "../hooks/useAuth.jsx";

const BUCKETS = ["0-4", "5-8", "9-12", "13-16", "17+"];

export default function Predict({ matchId, scorecard, lastEvent }) {
  const { user } = useAuth();
  const [selectedBucket, setSelectedBucket] = useState("9-12");
  const [selectedOver, setSelectedOver] = useState(0);
  const [myPredictions, setMyPredictions] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const currentInnings = scorecard?.currentInnings || 1;
  const oversLimit = scorecard?.oversLimit || 5;
  const legalBalls = scorecard?.current?.legalBalls || 0;
  const currentOverIndex = Math.floor(legalBalls / 6);
  const nextOpenOver = Math.min(
    oversLimit - 1,
    legalBalls % 6 === 0 && legalBalls === 0 ? 0 : currentOverIndex + 1
  );

  useEffect(() => {
    setSelectedOver(nextOpenOver);
  }, [nextOpenOver, currentInnings, scorecard?.currentCycle]);

  useEffect(() => {
    if (!matchId) return;
    fetchLeaderboard(matchId).then(setLeaderboard).catch(() => {});
    if (user) {
      fetchMyPredictions(matchId).then(setMyPredictions).catch(() => {});
    } else {
      setMyPredictions([]);
    }
  }, [matchId, user, scorecard?.currentCycle]);

  useEffect(() => {
    if (lastEvent?.type === "leaderboard" && Array.isArray(lastEvent.payload)) {
      setLeaderboard(lastEvent.payload);
      if (user) {
        fetchMyPredictions(matchId).then(setMyPredictions).catch(() => {});
      }
    } else if (lastEvent?.type === "cycle_reset") {
      setLeaderboard([]);
      setMyPredictions([]);
      setMessage("");
      setError("");
    }
  }, [lastEvent, matchId, user]);

  async function handleSubmit(e) {
    e.preventDefault();
    setMessage("");
    setError("");
    setSubmitting(true);
    try {
      const created = await submitPrediction(matchId, {
        innings: currentInnings,
        overNum: Number(selectedOver),
        bucket: selectedBucket,
      });
      setMyPredictions((prev) => [...prev, created]);
      setMessage(`Locked "${created.bucket}" for Innings ${created.innings}, Over ${created.overNum + 1}!`);
      fetchLeaderboard(matchId).then(setLeaderboard).catch(() => {});
    } catch (err) {
      setError(err.message || "Could not submit prediction");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="rounded-2xl border border-slate-800 bg-slate-900/90 p-4 sm:p-5" aria-label="Over predictions">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-bold uppercase tracking-wider text-slate-300">Over Predictions</h2>
        <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-300">
          +10 pts exact bucket
        </span>
      </div>

      {!user ? (
        <div className="rounded-xl border border-dashed border-slate-700 p-4 text-center text-sm text-slate-400">
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Sign in
          </Link>{" "}
          to predict runs in upcoming overs and climb the leaderboard.
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-3">
          <div className="flex items-center justify-between gap-2 text-xs">
            <label htmlFor="predict-over" className="font-semibold text-slate-400">
              Innings {currentInnings} · Pick over
            </label>
            <select
              id="predict-over"
              value={selectedOver}
              onChange={(e) => setSelectedOver(Number(e.target.value))}
              className="rounded-lg border border-slate-700 bg-slate-950 px-2.5 py-1.5 text-xs font-semibold text-white"
            >
              {Array.from({ length: oversLimit }, (_, idx) => (
                <option key={idx} value={idx}>
                  Over {idx + 1} ({idx}.1 – {idx}.6)
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-5 gap-1.5" role="group" aria-label="Run buckets">
            {BUCKETS.map((b) => (
              <button
                key={b}
                type="button"
                onClick={() => setSelectedBucket(b)}
                aria-pressed={selectedBucket === b}
                className={`rounded-lg py-2 text-xs font-bold transition ${
                  selectedBucket === b
                    ? "bg-emerald-500 text-slate-950 shadow"
                    : "border border-slate-700 bg-slate-950 text-slate-300 hover:border-emerald-500/60"
                }`}
              >
                {b}
              </button>
            ))}
          </div>

          {error && (
            <div role="alert" className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
              {error}
            </div>
          )}
          {message && (
            <div role="status" className="rounded-lg border border-emerald-500/40 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-200">
              {message}
            </div>
          )}

          <button
            type="submit"
            disabled={submitting || scorecard?.status === "COMPLETED"}
            className="w-full rounded-xl bg-emerald-500 py-2 text-xs font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-50"
          >
            {submitting ? "Locking…" : `Lock Prediction (${selectedBucket})`}
          </button>
        </form>
      )}

      {myPredictions.length > 0 && (
        <div className="mt-4 border-t border-slate-800 pt-3">
          <h3 className="mb-2 text-[11px] font-bold uppercase tracking-wider text-slate-500">My Picks</h3>
          <ul className="space-y-1.5 text-xs">
            {myPredictions.map((p) => (
              <li
                key={p.id}
                className="flex items-center justify-between rounded-lg bg-slate-950/70 px-3 py-1.5"
              >
                <span className="text-slate-300">
                  Inn {p.innings} · Over {p.overNum + 1} ·{" "}
                  <strong className="text-white">{p.bucket}</strong>
                </span>
                {p.scored ? (
                  <span
                    className={`font-bold tabular-nums ${
                      p.points > 0 ? "text-emerald-400" : "text-slate-500"
                    }`}
                  >
                    {p.actualRuns} runs · +{p.points}
                  </span>
                ) : (
                  <span className="text-amber-300">Pending</span>
                )}
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="mt-4 border-t border-slate-800 pt-3">
        <h3 className="mb-2 text-[11px] font-bold uppercase tracking-wider text-slate-500">Leaderboard</h3>
        {leaderboard.length === 0 ? (
          <p className="text-xs text-slate-500">No predictions yet for this cycle.</p>
        ) : (
          <ul className="space-y-1.5 text-xs">
            {leaderboard.slice(0, 6).map((entry) => (
              <li
                key={entry.userId}
                className="flex items-center justify-between rounded-lg bg-slate-950/60 px-3 py-1.5"
              >
                <span className="font-medium text-slate-200">
                  <span className="mr-2 font-bold text-emerald-400">#{entry.rank}</span>
                  {entry.userName}
                </span>
                <span className="font-bold tabular-nums text-white">{entry.points} pts</span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  );
}
