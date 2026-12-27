import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getMatch, simulateAction } from "../api/matches.js";
import { useAuth } from "../hooks/useAuth.jsx";
import { useMatchSocket } from "../hooks/useMatchSocket.js";
import Scoreboard from "../components/Scoreboard.jsx";
import BallFeed from "../components/BallFeed.jsx";
import Predict from "../components/Predict.jsx";
import Chat from "../components/Chat.jsx";
import Ask from "../components/Ask.jsx";

const TABS = [
  { id: "feed", label: "Ball Feed" },
  { id: "predict", label: "Predict" },
  { id: "chat", label: "Chat" },
  { id: "ask", label: "Ask AI" },
];

export default function MatchCentre() {
  const { matchId } = useParams();
  const { isAdmin } = useAuth();
  const [activeTab, setActiveTab] = useState("feed");
  const [simulating, setSimulating] = useState(false);
  const [simFeedback, setSimFeedback] = useState("");
  const [loadError, setLoadError] = useState("");
  const [realtimeEvents, setRealtimeEvents] = useState(null);

  const handleEvent = useCallback((msg) => {
    setRealtimeEvents(msg);
  }, []);

  const { status, scorecard, balls } = useMatchSocket(matchId, { onEvent: handleEvent });

  useEffect(() => {
    let active = true;
    setLoadError("");
    getMatch(matchId)
      .then((m) => {
        if (active) setSimulating(Boolean(m.simulating));
      })
      .catch((err) => {
        if (active) setLoadError(err.message || "Could not load match");
      });
    return () => {
      active = false;
    };
  }, [matchId]);

  async function runSim(action) {
    setSimFeedback("");
    try {
      const res = await simulateAction(matchId, action);
      setSimulating(Boolean(res.simulating));
      setSimFeedback(res.message || `Action ${action} executed`);
    } catch (err) {
      setSimFeedback(err.message || "Simulation request failed");
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Link to="/" className="text-xs font-semibold text-emerald-400 hover:underline">
          ← All matches
        </Link>

        {isAdmin && (
          <div className="flex flex-wrap items-center gap-1.5" aria-label="Admin simulator controls">
            <button
              type="button"
              onClick={() => runSim("start")}
              className="rounded-lg bg-emerald-500 px-3 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400"
            >
              {simulating ? "Running…" : "Start Live (2s)"}
            </button>
            <button
              type="button"
              onClick={() => runSim("stop")}
              className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:bg-slate-800"
            >
              Pause
            </button>
            <button
              type="button"
              onClick={() => runSim("step")}
              className="rounded-lg border border-sky-700/60 bg-sky-950/50 px-3 py-1.5 text-xs font-semibold text-sky-200 hover:bg-sky-900/60"
            >
              +1 Ball
            </button>
            <button
              type="button"
              onClick={() => runSim("reset")}
              className="rounded-lg border border-amber-700/60 bg-amber-950/50 px-3 py-1.5 text-xs font-semibold text-amber-200 hover:bg-amber-900/60"
            >
              Reset Cycle
            </button>
          </div>
        )}
      </div>

      {simFeedback && (
        <div role="status" className="rounded-xl border border-emerald-800/60 bg-emerald-950/40 px-3.5 py-2 text-xs text-emerald-200">
          {simFeedback}
        </div>
      )}

      {loadError && (
        <div role="alert" className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-4 text-sm text-rose-200">
          {loadError}
        </div>
      )}

      <Scoreboard scorecard={scorecard} socketStatus={status} />

      {/* Mobile tab bar */}
      <div className="flex gap-1 rounded-xl bg-slate-900 p-1 lg:hidden" role="tablist" aria-label="Match centre sections">
        {TABS.map((t) => (
          <button
            key={t.id}
            type="button"
            role="tab"
            aria-selected={activeTab === t.id}
            onClick={() => setActiveTab(t.id)}
            className={`flex-1 rounded-lg px-2 py-2 text-xs font-bold transition ${
              activeTab === t.id ? "bg-emerald-500 text-slate-950" : "text-slate-400 hover:text-white"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Desktop split layout / Mobile tabbed layout */}
      <div className="grid gap-4 lg:grid-cols-12">
        <div className={`space-y-4 lg:col-span-7 ${activeTab === "feed" ? "block" : "hidden lg:block"}`}>
          <BallFeed balls={balls} />
          <div className="hidden lg:block">
            <Ask matchId={matchId} />
          </div>
        </div>

        <div className="space-y-4 lg:col-span-5">
          <div className={activeTab === "predict" ? "block" : "hidden lg:block"}>
            <Predict matchId={matchId} scorecard={scorecard} lastEvent={realtimeEvents} />
          </div>
          <div className={activeTab === "chat" ? "block" : "hidden lg:block"}>
            <Chat matchId={matchId} lastEvent={realtimeEvents} />
          </div>
          <div className={activeTab === "ask" ? "block lg:hidden" : "hidden"}>
            <Ask matchId={matchId} />
          </div>
        </div>
      </div>
    </div>
  );
}
