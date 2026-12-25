function chipStyle(badge) {
  if (badge === "W") return "bg-rose-600 text-white";
  if (badge === "4") return "bg-sky-500 text-slate-950";
  if (badge === "6") return "bg-amber-400 text-slate-950";
  if (badge.toLowerCase().includes("wd") || badge.toLowerCase().includes("nb")) {
    return "bg-purple-600 text-white";
  }
  return "bg-slate-800 text-slate-200";
}

export default function BallFeed({ balls }) {
  const ordered = [...balls].reverse();

  return (
    <section
      className="rounded-2xl border border-slate-800 bg-slate-900/90 p-4 sm:p-5"
      aria-label="Ball by ball commentary"
    >
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-bold uppercase tracking-wider text-slate-300">Ball-by-Ball Feed</h2>
        <span className="text-xs text-slate-500">{balls.length} deliveries</span>
      </div>

      {ordered.length === 0 ? (
        <p className="rounded-xl border border-dashed border-slate-700 p-6 text-center text-sm text-slate-400">
          No deliveries yet. Start the simulator as Admin to stream live balls every 2 seconds.
        </p>
      ) : (
        <ul className="max-h-[420px] space-y-2.5 overflow-y-auto pr-1" aria-live="polite" aria-relevant="additions">
          {ordered.map((ball) => (
            <li
              key={ball.seq}
              className="flex items-start gap-3 rounded-xl border border-slate-800/80 bg-slate-950/60 p-3"
            >
              <div className="flex flex-col items-center gap-1">
                <span className="text-[11px] font-bold tabular-nums text-slate-400">
                  {ball.displayOver}
                </span>
                <span
                  className={`inline-flex h-8 min-w-8 items-center justify-center rounded-full px-2 text-xs font-extrabold ${chipStyle(ball.badge)}`}
                >
                  {ball.badge}
                </span>
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-xs font-semibold text-emerald-300">
                  {ball.bowler} to {ball.batter}
                  <span className="ml-2 text-[10px] font-normal text-slate-500">
                    Inn {ball.innings} · seq #{ball.seq}
                  </span>
                </p>
                <p className="mt-0.5 text-sm leading-snug text-slate-200">{ball.commentary}</p>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
