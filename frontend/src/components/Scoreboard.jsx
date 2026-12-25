function badgeClass(badge) {
  if (badge === "W") return "bg-rose-600 text-white";
  if (badge === "4") return "bg-sky-500 text-slate-950";
  if (badge === "6") return "bg-amber-400 text-slate-950";
  if (badge.toLowerCase().includes("wd") || badge.toLowerCase().includes("nb")) {
    return "bg-purple-500/80 text-white";
  }
  return "bg-slate-800 text-slate-200";
}

export default function Scoreboard({ scorecard, socketStatus }) {
  if (!scorecard) {
    return (
      <section className="animate-pulse rounded-2xl border border-slate-800 bg-slate-900 p-5" aria-busy="true">
        <div className="h-5 w-32 rounded bg-slate-800" />
        <div className="mt-4 h-10 w-48 rounded bg-slate-800" />
        <div className="mt-4 h-4 w-full rounded bg-slate-800" />
      </section>
    );
  }

  const curr = scorecard.current;
  const isLive = scorecard.status === "LIVE";

  return (
    <section
      className="overflow-hidden rounded-2xl border border-emerald-900/60 bg-gradient-to-br from-pitch-900 via-slate-900 to-slate-950 shadow-xl"
      aria-label="Live scoreboard"
    >
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/10 px-4 py-3 sm:px-6">
        <div className="flex items-center gap-2">
          <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-bold uppercase tracking-wide ${
              isLive
                ? "bg-rose-500/20 text-rose-300"
                : scorecard.status === "COMPLETED"
                  ? "bg-emerald-500/20 text-emerald-300"
                  : "bg-slate-700/60 text-slate-300"
            }`}
          >
            {isLive && <span className="live-dot h-2 w-2 rounded-full bg-rose-500" />}
            {scorecard.status}
          </span>
          <span className="text-xs text-slate-400">
            Cycle #{scorecard.currentCycle} · {scorecard.oversLimit} overs
          </span>
        </div>

        <span
          className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
            socketStatus === "connected"
              ? "bg-emerald-500/15 text-emerald-300"
              : "bg-amber-500/15 text-amber-300"
          }`}
          role="status"
          aria-live="polite"
        >
          WS: {socketStatus}
        </span>
      </div>

      <div className="px-4 py-5 sm:px-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-emerald-300">
              {scorecard.teamA} vs {scorecard.teamB} · {scorecard.venue}
            </p>
            <h1 className="mt-1 text-2xl font-extrabold text-white sm:text-3xl">
              {curr.battingTeam}{" "}
              <span className="tabular-nums text-emerald-400">
                {curr.runs}/{curr.wickets}
              </span>
            </h1>
            <p className="mt-1 text-sm text-slate-300 tabular-nums">
              Overs <strong className="text-white">{curr.overs}</strong> · CRR{" "}
              <strong className="text-white">{curr.runRate}</strong> · Extras{" "}
              <strong className="text-white">{curr.extras}</strong>
            </p>
          </div>

          {scorecard.targetRuns && (
            <div className="rounded-xl bg-white/5 px-4 py-2 text-right">
              <p className="text-[11px] uppercase tracking-wider text-slate-400">Target</p>
              <p className="text-2xl font-black tabular-nums text-amber-300">{scorecard.targetRuns}</p>
            </div>
          )}
        </div>

        {scorecard.resultText && (
          <div className="mt-4 rounded-xl border border-emerald-500/30 bg-emerald-500/10 px-4 py-2.5 text-sm font-semibold text-emerald-200">
            {scorecard.resultText}
          </div>
        )}

        <div className="mt-4 flex flex-wrap items-center gap-1.5" aria-label="Recent deliveries">
          <span className="mr-1 text-xs font-semibold uppercase tracking-wide text-slate-400">Recent:</span>
          {curr.recentBalls.length === 0 ? (
            <span className="text-xs text-slate-500">Waiting for first ball…</span>
          ) : (
            curr.recentBalls.map((b, i) => (
              <span
                key={`${b}-${i}`}
                className={`inline-flex h-7 min-w-7 items-center justify-center rounded-full px-2 text-xs font-bold tabular-nums ${badgeClass(b)}`}
              >
                {b}
              </span>
            ))
          )}
        </div>

        {(curr.batters.length > 0 || curr.bowlers.length > 0) && (
          <div className="mt-5 grid gap-4 border-t border-white/10 pt-4 md:grid-cols-2">
            <div>
              <h2 className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-400">Batting</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="text-slate-500">
                    <tr>
                      <th className="py-1">Batter</th>
                      <th className="py-1 text-right">R</th>
                      <th className="py-1 text-right">B</th>
                      <th className="py-1 text-right">4s/6s</th>
                      <th className="py-1 text-right">SR</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-white/5 text-slate-200">
                    {curr.batters.map((bat) => (
                      <tr key={bat.name}>
                        <td className="py-1.5 font-medium">
                          {bat.name}
                          {!bat.out && <span className="ml-1 text-emerald-400">*</span>}
                        </td>
                        <td className="py-1.5 text-right font-bold tabular-nums">{bat.runs}</td>
                        <td className="py-1.5 text-right tabular-nums text-slate-400">{bat.balls}</td>
                        <td className="py-1.5 text-right tabular-nums text-slate-400">
                          {bat.fours}/{bat.sixes}
                        </td>
                        <td className="py-1.5 text-right tabular-nums text-slate-300">{bat.strikeRate}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div>
              <h2 className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-400">Bowling</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="text-slate-500">
                    <tr>
                      <th className="py-1">Bowler</th>
                      <th className="py-1 text-right">O</th>
                      <th className="py-1 text-right">R</th>
                      <th className="py-1 text-right">W</th>
                      <th className="py-1 text-right">Eco</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-white/5 text-slate-200">
                    {curr.bowlers.map((bowl) => (
                      <tr key={bowl.name}>
                        <td className="py-1.5 font-medium">{bowl.name}</td>
                        <td className="py-1.5 text-right tabular-nums text-slate-400">{bowl.overs}</td>
                        <td className="py-1.5 text-right tabular-nums">{bowl.runs}</td>
                        <td className="py-1.5 text-right font-bold tabular-nums text-emerald-400">{bowl.wickets}</td>
                        <td className="py-1.5 text-right tabular-nums text-slate-300">{bowl.economy}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
