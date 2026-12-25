import { Navigate, Route, Routes } from "react-router-dom";
import Navbar from "./components/Navbar.jsx";
import Login from "./pages/Login.jsx";
import Matches from "./pages/Matches.jsx";
import MatchCentre from "./pages/MatchCentre.jsx";

export default function App() {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-3 focus:top-3 focus:z-50 focus:rounded-lg focus:bg-emerald-500 focus:px-3 focus:py-2 focus:text-xs focus:font-bold focus:text-slate-950"
      >
        Skip to main content
      </a>
      <Navbar />
      <main id="main-content" className="mx-auto max-w-6xl px-3 py-5 sm:px-6">
        <Routes>
          <Route path="/" element={<Matches />} />
          <Route path="/login" element={<Login />} />
          <Route path="/matches/:matchId" element={<MatchCentre />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  );
}
