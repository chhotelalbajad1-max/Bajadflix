# BAJAD FLIX

Cinema-first movie & TV series streaming Android app (`app/`) paired with a self-hosted Node.js + Express media API (`backend/`) and CLI-only admin bootstrap (`scripts/cli-admin.js`).

## Folder Tree
```
.
├── app/                     # Native Android app (Kotlin, Jetpack Compose, Material 3, Room, Media3 ExoPlayer)
│   └── src/main/java/com/example/
│       ├── data/            # Models, Room DB, SAF MediaScanner, SRT-to-VTT parser, Retrofit API, PBKDF2 hasher
│       └── ui/              # Dark cinema theme, Home, Search, Detail, Player, Watchlist, Profile, Admin screens
├── backend/                 # Self-hosted Node.js + Express REST API
│   ├── .env.example
│   ├── package.json
│   └── src/
│       ├── controllers/     # health, catalog, stream (Range 206), subtitles (VTT), auth, progress, admin
│       ├── db/              # Atomic persistent store + seeded fixtures
│       ├── middleware/      # JWT auth, rate limiter, structured request logger & error handler
│       ├── routes/          # /api/* routes
│       └── services/        # Path traversal guard, SRT-to-VTT converter, MP4/MKV/WebM scanner
├── scripts/
│   └── cli-admin.js         # CLI-only admin account provisioning (no public admin signup)
└── README.md
```

## Self-Hosted Backend Quick Start (Linux / Termux)
```bash
cd backend
cp .env.example .env
# Set a strong JWT_SECRET and point MEDIA_ROOT to your video directory
npm install
npm run scan
node ../scripts/cli-admin.js create --email admin@local.flix --name "Admin" --password "ChangeThisStrongPass123!"
npm start
```

## Connecting the Android App
1. Launch **BAJAD FLIX** — it boots immediately with curated sample titles, multi-season series, timed VTT/SRT subtitle scripts, Continue Watching, and custom ExoPlayer controls.
2. Open **Profile → Self-Hosted Server** and enter your server URL (e.g., `http://192.168.1.20:4000` or your Cloudflare Tunnel domain) and tap **Test & Sync**.
3. Or tap **Choose Media Folder** to index local MP4/MKV/WebM + sibling `.srt`/`.vtt` files directly on-device using Android's zero-permission Storage Access Framework.

## REST API Contracts
- `GET /api/health`
- `GET /api/catalog?page=&search=&genre=&type=movie|series`
- `GET /api/catalog/:id`
- `GET /api/stream/:id` (strict HTTP `206 Partial Content` Range streaming)
- `GET /api/subtitles/:id/:lang` (serves `text/vtt`, converts `.srt` on the fly)
- `POST /api/auth/login`, `POST /api/auth/register` (strictly `user` role), `GET /api/auth/me`
- `GET/PUT /api/progress/:mediaId`
- `POST /api/admin/scan`, `GET/PATCH /api/admin/media/:id` (admin JWT required)
- `GET /api/tmdb/trending?type=movie|tv&page=1&language=en-US` (auth + rate-limited proxy)
- `GET /api/tmdb/search?q=inception&page=1&language=en-US` (auth + rate-limited proxy)
- `GET /api/tmdb/movie/:id?language=en-US` (auth + rate-limited proxy)
- `GET /api/tmdb/tv/:id?language=en-US` (auth + rate-limited proxy)

## Secure TMDB Proxy Setup (Production)
Set `TMDB_API_KEY` (v3 key or v4 Bearer token) and `FIREBASE_PROJECT_ID` in `backend/.env`. All `/api/tmdb/*` endpoints require `Authorization: Bearer <Firebase ID token or server JWT>`, enforce per-user sliding-window rate limiting (`TMDB_RATE_LIMIT_MAX` / `TMDB_RATE_LIMIT_WINDOW_MS`), cache responses in memory (`TMDB_CACHE_TTL_MS`), and never expose the API key to clients.

## Production Checklist
- [ ] Set a high-entropy `JWT_SECRET`, `TMDB_API_KEY`, and `FIREBASE_PROJECT_ID` in `backend/.env`.
- [ ] Before shipping a public release APK, remove `TMDB_API_KEY` from the Android app's `.env`/Secrets and route TMDB calls to your hosted `/api/tmdb/*` proxy with the user's Firebase ID token.
- [ ] Restrict `CORS_ORIGINS` to trusted frontends only.
- [ ] Terminate TLS via Nginx or Cloudflare Tunnel; proxy passes `Range` and respects `X-Accel-Buffering: no`.
- [ ] Provision admin accounts strictly via `node scripts/cli-admin.js`.
- [ ] Run backend behind a process supervisor (`systemd`, `pm2`, or Docker restart policy).

