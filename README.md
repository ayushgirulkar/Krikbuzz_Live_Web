# Krikbuzz — Live Cricket Match Centre

Simple two-folder full-stack architecture:
- **`backend/`** — Java 21, Spring Boot 3.5, Spring Security (JWT + BCrypt), Spring native WebSocket, PostgreSQL / JPA *(open in **IntelliJ IDEA**)*
- **`frontend/`** — React 18 + Vite, Tailwind CSS, React Router *(open in **VS Code**)*

No microservices — clean modular packages inside one Spring Boot app and one React app.

---

## Folder Structure

```text
krikbuzz/
├── backend/
│   ├── pom.xml
│   ├── .env.example
│   └── src/main/java/com/krikbuzz/
│       ├── auth/         # signup, login, JWT, BCrypt, roles (FAN / ADMIN)
│       ├── match/        # matches, balls, scorecard calculator
│       ├── simulator/    # 1 ball every 2s (ADMIN only)
│       ├── realtime/     # Spring native WebSocket hub + lastSeq replay
│       ├── prediction/   # over locking, unique constraint, scoring, leaderboard
│       ├── chat/         # sliding-window rate limit (429), moderation (422)
│       ├── ai/           # Gemini primary, Groq backup, commentary, Ask, summary
│       └── common/       # health, global errors, data initializer
├── frontend/
│   ├── package.json
│   ├── vite.config.js    # proxies /api and /ws -> http://localhost:8080
│   └── src/
│       ├── pages/        # Login, Matches, MatchCentre
│       ├── components/   # Scoreboard, BallFeed, Predict, Chat, Ask, Navbar, ErrorBoundary
│       ├── hooks/        # useAuth, useMatchSocket
│       └── api/          # client, auth, matches, predictions, chat, ai
├── load.js               # 50 concurrent WebSocket clients, asserts 0 seq gap
└── README.md
```

---

## Database Schema

| Table | Key Columns & Constraints |
|---|---|
| `users` | `id`, `email` (**UNIQUE**), `password_hash`, `name`, `role` (`FAN`/`ADMIN`), `created_at` |
| `matches` | `id`, `team_a`, `team_b`, `venue`, `status`, `current_cycle`, `current_innings`, `overs_limit`, `target_runs`, `result_text` |
| `balls` | `id`, `match_id`, `seq`, `cycle`, `innings`, `over_num`, `ball_num`, `batter`, `bowler`, `batter_runs`, `extras`, `extra_type`, `wicket`, `commentary` — **UNIQUE(`match_id`, `seq`)** |
| `predictions` | `id`, `user_id`, `match_id`, `cycle`, `innings`, `over_num`, `bucket`, `points`, `scored`, `actual_runs` — **UNIQUE(`user_id`, `match_id`, `cycle`, `innings`, `over_num`)** |
| `chat_messages` | `id`, `match_id`, `user_id`, `text`, `created_at` |

---

## Running Locally

### 1. Backend in IntelliJ IDEA (`backend/`)
1. Open the **`backend`** folder in IntelliJ IDEA as a Maven project (Project SDK: **Java 21+**).
2. **Option A — PostgreSQL (default):**
   Create a database named `krikbuzz`:
   ```sql
   CREATE DATABASE krikbuzz;
   ```
   Copy values from `backend/.env.example` into your IntelliJ Run Configuration environment variables (`DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, optional `GEMINI_API_KEY`, `GROQ_API_KEY`).
3. **Option B — Zero-setup H2 in-memory mode (`dev` profile):**
   In IntelliJ Run Configuration → *Active profiles*: set `dev`.
   This uses PostgreSQL-compatibility H2 mode (`jdbc:h2:mem:krikbuzz_dev;MODE=PostgreSQL`).
4. Run `com.krikbuzz.KrikbuzzApplication` — server starts on `http://localhost:8080`.
   Check health: `GET http://localhost:8080/api/health`

### 2. Frontend in VS Code (`frontend/`)
1. Open the **`frontend`** folder in VS Code.
2. Open the integrated terminal and run:
   ```bash
   npm install
   npm run dev
   ```
3. Open `http://localhost:5173` (or the network URL printed by Vite to test **live on your phone**!).
   Vite automatically proxies `/api` and `/ws` to `http://localhost:8080`.

### Demo Accounts (seeded automatically)
| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@krikbuzz.local` | `Admin@123` |
| `FAN` | `fan@krikbuzz.local` | `Fan@123` |

---

## API Overview

### Auth & Health
- `GET /api/health` — service status
- `POST /api/auth/signup` — creates `FAN` user with BCrypt password + returns JWT
- `POST /api/auth/login` — returns JWT + user profile
- `GET /api/auth/me` — current authenticated user

### Matches, Balls & Simulator
- `GET /api/matches` — list all matches with live summary
- `GET /api/matches/{id}` — match details
- `POST /api/matches` — create match (`ADMIN` only)
- `GET /api/matches/{id}/balls?afterSeq=0` — ordered ball feed
- `GET /api/matches/{id}/scorecard` — live computed scorecard
- `POST /api/matches/{id}/simulate?action=start|stop|step|reset` — simulator control (**`ADMIN` only, `FAN` gets `403`**)

### Realtime WebSocket
- `ws://localhost:8080/ws/matches/{matchId}?lastSeq={seq}`
- On connect, sends `snapshot` scorecard + replays every missed `ball` with `seq > lastSeq` (**0 gap**).
- Broadcasts `ball`, `scorecard`, `cycle_reset`, `leaderboard`, and `chat` events.

### Predictions & Leaderboard
- `POST /api/matches/{id}/predictions` — buckets: `0-4`, `5-8`, `9-12`, `13-16`, `17+`
  - Rejects **late** predictions (after over starts) with `409 Conflict`
  - Rejects **duplicate** predictions (same user, match, cycle, innings, over) with `409 Conflict`
- `GET /api/matches/{id}/predictions/me` — current user's picks
- `GET /api/matches/{id}/leaderboard` — cycle leaderboard (+10 pts per exact bucket)

### Chat (Rate Limit + Moderation)
- `GET /api/matches/{id}/chat` — recent 100 messages
- `POST /api/matches/{id}/chat`
  - Abusive text → **`422 Unprocessable Entity`**
  - 6th message within 60 seconds → **`429 Too Many Requests`**

### AI (Gemini primary, Groq backup)
- `POST /api/matches/{id}/ai/ask` — strictly grounded in DB facts; **refuses** (`refusal: true`) when data is missing or question is out of scope
- `GET /api/matches/{id}/ai/summary` — concise match summary

---

## Step 2 Dry Run Verification

Input sequence: **`4`, `wide`, `1`, `W`**
- Runs = `4 + 1 + 1` = **`6`**
- Wickets = **`1`**
- Legal balls = **`3`** (wide is excluded) → Overs = **`0.3`**
- Run rate = `6 ÷ 3 × 6` = **`12.00`**

Verified automatically in `ScorecardAndSimulatorTest#dryRunMatchesExactManualMath`.

---

## Running Tests & Load Check

### Backend JUnit tests
```bash
cd backend
mvn test
```

### 50-Client WebSocket Load Test (0 gap check)
1. Start the backend and start simulation on match `1` as Admin (`POST /api/matches/1/simulate?action=start`).
2. From repo root (Node.js 22+ built-in WebSocket, no installs needed):
   ```bash
   node load.js
   ```
   Optional env overrides: `MATCH_ID=1 CLIENTS=50 WS_BASE=ws://localhost:8080 DURATION_MS=15000 node load.js`.

### Frontend Production Build
```bash
cd frontend
npm run build
```

---

## Step Checklist

- [x] **Step 1:** Setup, health, signup, login, JWT, BCrypt, roles (`FAN` gets `403` on `/simulate`)
- [x] **Step 2:** Simulator (2s), balls API, scorecard (dry run `4, wide, 1, W` verified)
- [x] **Step 3:** Spring native WebSocket hub, `lastSeq` replay, `load.js`
- [x] **Step 4:** React + Vite + Tailwind live screen (mobile-first tabs + desktop split grid)
- [x] **Step 5:** Predictions, locking, unique constraint, auto-scoring, live leaderboard
- [x] **Step 6:** Live chat, sliding-window rate limit (`429` on 6th msg), moderation (`422` on abuse)
- [x] **Step 7:** AI commentary, Ask the match (Gemini primary + Groq backup, refuses when data missing)
- [x] **Step 8:** Loading/error states, ErrorBoundary, skip link, ARIA live regions, JUnit suite, `.env.example`, README
- [ ] **Step 9 (Post-core roadmap):** Match summary endpoint is already included (`GET /api/matches/{id}/ai/summary`); next additions: Redis pub/sub & caching, PWA manifest/service worker, Web Push notifications
