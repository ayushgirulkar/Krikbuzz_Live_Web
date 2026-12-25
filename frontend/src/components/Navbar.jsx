import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth.jsx";

export default function Navbar() {
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/");
  }

  return (
    <header className="sticky top-0 z-30 border-b border-emerald-900/50 bg-pitch-950/95 backdrop-blur">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3 sm:px-6">
        <Link to="/" className="flex items-center gap-2 focus:outline-none focus:ring-2 focus:ring-emerald-400 rounded">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-500 font-black text-slate-950">
            K
          </span>
          <span className="text-lg font-extrabold tracking-tight text-white">
            Krik<span className="text-emerald-400">buzz</span>
          </span>
        </Link>

        <nav className="flex items-center gap-3 text-sm" aria-label="Primary navigation">
          <Link to="/" className="rounded-md px-2.5 py-1.5 text-slate-200 hover:bg-emerald-900/40 hover:text-white">
            Matches
          </Link>

          {user ? (
            <div className="flex items-center gap-2">
              <span className="hidden rounded-full bg-emerald-900/60 px-2.5 py-1 text-xs font-medium text-emerald-200 sm:inline-flex">
                {user.name} · {isAdmin ? "ADMIN" : "FAN"}
              </span>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-md border border-slate-700 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:bg-slate-800"
              >
                Logout
              </button>
            </div>
          ) : (
            <Link
              to="/login"
              className="rounded-md bg-emerald-500 px-3.5 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400"
            >
              Sign in
            </Link>
          )}
        </nav>
      </div>
    </header>
  );
}
