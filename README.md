# 🏏 Krikbuzz — Real-Time Live Cricket Match Centre

A full-stack live cricket platform with real-time WebSocket ball-by-ball updates, role-based access control, over predictions with automatic scoring, moderated rate-limited fan chat, and grounded AI Q&A powered by **Gemini** with automatic **Groq** failover.

## 🌐 Live Demo
- **Frontend :** https://krikbuzz-live-web-seven.vercel.app/
  

> *Note: The backend runs on Render's free tier, so the first request after ~15 minutes of inactivity may take 30–60 seconds to wake up.*

---

## ✨ Key Features

- **Auth & Roles (JWT + BCrypt)** — Signup/login with stateless JWT tokens. Only `ADMIN` can create matches or control the live simulator (`FAN` receives `403 Forbidden`).
- **Live Match Simulator & Scorecard** — Bowls 1 delivery every 2 seconds (`start` / `pause` / `+1 ball` / `reset cycle`). Scorecard is always computed from raw `balls` data (runs, wickets, legal balls, overs, CRR, extras, batting & bowling tables).
- **Zero-Gap WebSocket Streaming** — Spring native WebSocket (`/ws/matches/{id}?lastSeq=N`). Automatically replays missed deliveries on reconnect and deduplicates by sequence number.
- **Over Predictions & Leaderboard** — Fans pick run buckets (`0-4`, `5-8`, `9-12`, `13-16`, `17+`) before an over starts. Late and duplicate picks are rejected (`409 Conflict`). Exact matches award `+10` points and broadcast live leaderboard updates.
- **Moderated & Rate-Limited Live Chat** — Sliding-window rate limit blocks the 6th message within 60 seconds (`429 Too Many Requests`). Moderation filter blocks abusive language including basic leetspeak normalization (`422 Unprocessable Entity`).
- **AI Commentary, Match Summary & Grounded "Ask the Match"** — Uses **Gemini** (`gemini-2.0-flash`) as primary and automatically falls back to **Groq** (`llama-3.1-8b-instant`). Strictly grounded in database match facts and refuses to answer when data is missing or out of scope.
- **Mobile-First Responsive UI** — Tabbed layout on mobile and split-screen dashboard on desktop, with loading states, error boundaries, and accessibility support (skip link, ARIA live regions).

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| **Frontend** | React 18, Vite, Tailwind CSS, React Router v6 |
| **Backend** | Java 21, Spring Boot 3.5, Maven |
| **Security** | Spring Security, JWT (`jjwt`), BCrypt |
| **Realtime** | Spring Native WebSocket |
| **Database** | PostgreSQL (Neon in production), Spring Data JPA / Hibernate |
| **AI** | Google Gemini API (primary), Groq API (backup) |
| **Testing** | JUnit 5, Spring MockMvc, Node.js `load.js` |
| **Deployment** | Vercel (Frontend), Render Docker (Backend), Neon (PostgreSQL) |

---

## 📁 Project Structure

```text
krikbuzz/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/krikbuzz/
│       ├── auth/         # signup, login, JWT, BCrypt, roles (FAN / ADMIN)
│       ├── match/        # matches, balls, scorecard calculator
│       ├── simulator/    # 2s ball simulator (ADMIN only)
│       ├── realtime/     # Spring native WebSocket hub + lastSeq replay
│       ├── prediction/   # locking, unique constraints, scoring, leaderboard
│       ├── chat/         # rate limit (429), moderation (422)
│       ├── ai/           # Gemini -> Groq fallback, commentary, Ask, summary
│       └── common/       # health check, global errors, data initializer
├── frontend/
│   ├── vercel.json
│   ├── vite.config.js    # proxies /api and /ws -> http://localhost:8080
│   └── src/
│       ├── pages/        # Login, Matches, MatchCentre
│       ├── components/   # Scoreboard, BallFeed, Predict, Chat, Ask, Navbar, ErrorBoundary
│       ├── hooks/        # useAuth, useMatchSocket
│       └── api/          # REST API client wrappers
├── load.js               # 50 concurrent WebSocket clients, 0-gap assertion
└── README.md
```

---

## 🗄️ Database Schema

| Table | Key Columns & Constraints |
|---|---|
| `users` | `id`, `email` (**UNIQUE**), `password_hash`, `name`, `role` (`FAN` / `ADMIN`), `created_at` |
| `matches` | `id`, `team_a`, `team_b`, `venue`, `status`, `current_cycle`, `current_innings`, `overs_limit`, `target_runs`, `result_text` |
| `balls` | `id`, `match_id`, `seq`, `cycle`, `innings`, `over_num`, `ball_num`, `batter`, `bowler`, `batter_runs`, `extras`, `extra_type`, `wicket`, `commentary` — **UNIQUE(`match_id`, `seq`)** |
| `predictions` | `id`, `user_id`, `match_id`, `cycle`, `innings`, `over_num`, `bucket`, `points`, `scored`, `actual_runs` — **UNIQUE(`user_id`, `match_id`, `cycle`, `innings`, `over_num`)** |
| `chat_messages` | `id`, `match_id`, `user_id`, `text`, `created_at` |

---

## 🚀 Running Locally

### 1. Backend (IntelliJ IDEA / Maven)
1. Open `backend/` as a Maven project (Project SDK: **Java 21+**).
2. Choose one database option:
   - **Quick H2 mode (no DB setup):** set Active Profile to `dev`.
   - **PostgreSQL:** create a database named `krikbuzz` and set `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `JWT_SECRET` (see `backend/.env.example`).
3. Run `com.krikbuzz.KrikbuzzApplication` (starts on `http://localhost:8080`).
4. Verify: `http://localhost:8080/api/health`

*(Optional: add `GEMINI_API_KEY` and `GROQ_API_KEY` environment variables to enable live LLM responses. Without keys, the app uses local template commentary and grounded database facts.)*

### 2. Frontend (VS Code)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` (or the network URL printed by Vite to test live on your phone).

### Local Demo Accounts *(seeded defaults — override in production)*
| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@krikbuzz.local` | `Admin@123` |
| `FAN` | `fan@krikbuzz.local` | `Fan@123` |

---

## 📡 API Reference

### Auth & Health
- `GET /api/health` — service health check
- `POST /api/auth/signup` — register a `FAN` account (BCrypt + JWT)
- `POST /api/auth/login` — authenticate and receive JWT
- `GET /api/auth/me` — current authenticated user profile

### Matches, Scorecard & Simulator
- `GET /api/matches` — list matches with live scorecard summary
- `GET /api/matches/{id}` — match details
- `POST /api/matches` — create match (`ADMIN` only)
- `GET /api/matches/{id}/balls?afterSeq=0` — ordered ball-by-ball feed
- `GET /api/matches/{id}/scorecard` — full computed scorecard
- `POST /api/matches/{id}/simulate?action=start|stop|step|reset` — simulator control (**`ADMIN` only; `FAN` gets `403`**)

### Realtime WebSocket
- `ws://localhost:8080/ws/matches/{matchId}?lastSeq={seq}` (use `wss://` in production)
- Sends initial `snapshot` + replays every missed `ball` (`seq > lastSeq`)
- Broadcasts `ball`, `scorecard`, `cycle_reset`, `leaderboard`, and `chat`

### Predictions & Leaderboard
- `POST /api/matches/{id}/predictions` — lock next-over bucket (`409` on late or duplicate)
- `GET /api/matches/{id}/predictions/me` — current user's picks
- `GET /api/matches/{id}/leaderboard` — cycle leaderboard (`+10` pts exact bucket)

### Chat
- `GET /api/matches/{id}/chat` — recent 100 messages
- `POST /api/matches/{id}/chat` — `422` on abusive content, `429` on 6th message within 60s

### AI
- `POST /api/matches/{id}/ai/ask` — grounded Q&A (refuses when data is missing or out of scope)
- `GET /api/matches/{id}/ai/summary` — concise match summary

---

## 🧪 Testing & Verification

### Scorecard Dry Run
Input deliveries: **`4`, `wide`, `1`, `W`**
- Runs: `4 + 1 + 1` = **`6`**
- Wickets: **`1`**
- Legal balls: **`3`** *(wide excluded)* → Overs: **`0.3`**
- Run rate: `6 ÷ 3 × 6` = **`12.00`**

### Backend JUnit Tests
```bash
cd backend
mvn test
```
Covers auth/403 enforcement, scorecard dry-run math, unique `(match_id, seq)`, WebSocket `lastSeq` replay, late/duplicate prediction rejection, chat `422`/`429`, AI refusal, and Gemini → Groq failover.

### 50-Client WebSocket Load Test (0 Gap)
With the backend running and match `1` simulating:
```bash
node load.js
```
Verified result: **50/50 clients connected, 450 ball events delivered, 0 socket errors, 0 sequence gaps.**

---

## 🗺️ Roadmap (Post-Core)
- Redis pub/sub & distributed rate limiting for horizontal scaling
- PWA manifest & service worker for installable mobile experience
- Web Push notifications for wickets, boundaries, and match results
- Flyway database migrations
