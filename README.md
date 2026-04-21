# THE SYSTEM

> *"Arise."*

A gamified productivity engine for Android. Solo Leveling-inspired. Self-enforcing. AI-powered. Built as a capstone portfolio piece demonstrating full-lifecycle Android engineering.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Local DB | Room (SQLite) — offline-first source of truth |
| Remote DB | Supabase PostgreSQL |
| Auth | Supabase Auth (email + Google OAuth) |
| Storage | Supabase Storage (avatars) |
| Realtime | Supabase Realtime (quest status sync) |
| Background | WorkManager (penalty engine, verification, stats) |
| AI | Gemma 4 Cloud API (anti-cheat + micro-quests + debrief) |
| DI | Hilt |
| Networking | Retrofit + OkHttp + Ktor (Supabase) |
| Scraping | Jsoup (CodeChef verification) |
| Widget | Glance API (home screen HP/streak widget) |
| CI/CD | GitHub Actions → signed .apk |
| Companion App | Next.js on Vercel (YT lecture tracker + API bridge) |

---

## Architecture

```
UI (Compose Screens)
     ↕  StateFlow / LiveData
ViewModels
     ↕  suspend functions
Repositories  ←→  Room DAO (source of truth)
                      ↕  SyncWorker
                  Supabase PostgreSQL

WorkManager Workers (run independent of UI lifecycle):
  - DeadlineWorker      → penalty enforcement (15 min)
  - VerificationWorker  → CF API + Companion API + CodeChef (30 min)
  - StatsAggregatorWorker → daily stats + streak (midnight)
  - SyncWorker          → Supabase sync (1 hour, network required)
```

---

## Skill Tracks

| Track | Verification | AI Required |
|---|---|---|
| DSA / Codeforces | CF API (auto) | No |
| Machine Learning | Manual / AI eval | Yes (summary) |
| Civil Engineering | Manual / companion | Yes (summary) |
| YT Lectures | Companion web app | Yes (summary) |
| Projects | GitHub push / manual | Optional |

---

## Penalty System

Quest severity maps to HP deduction on deadline breach:

| Severity | HP Lost | XP Lost |
|---|---|---|
| S | 40 | 60% of reward |
| A | 30 | 60% of reward |
| B | 20 | 60% of reward |
| C | 15 | 60% of reward |
| D | 10 | 60% of reward |

HP floor = 1. HP = 1 triggers System Warning state.

---

## Required GitHub Secrets

```
SUPABASE_URL              → Supabase project URL
SUPABASE_ANON_KEY         → Supabase anon/public key
GEMMA_API_KEY             → Gemma 4 Cloud API key
COMPANION_BASE_URL        → Vercel deployment URL
KEYSTORE_BASE64           → base64-encoded release keystore
KEYSTORE_PASSWORD         → keystore password
KEY_ALIAS                 → signing key alias
KEY_PASSWORD              → signing key password
VERCEL_TOKEN              → Vercel deployment token
VERCEL_ORG_ID             → Vercel org ID
VERCEL_PROJECT_ID         → Vercel project ID
```

---

## Build + Run

```bash
# Clone
git clone https://github.com/YOUR_USERNAME/the-system.git
cd the-system

# Add secrets to local.properties (never commit this file)
echo "SUPABASE_URL=your_url" >> local.properties
echo "SUPABASE_ANON_KEY=your_key" >> local.properties
echo "GEMMA_API_KEY=your_key" >> local.properties
echo "COMPANION_BASE_URL=https://your-app.vercel.app" >> local.properties

# Run Supabase migration
# → Paste supabase/migrations/001_initial_schema.sql into Supabase SQL Editor

# Build debug APK
./gradlew assembleDebug

# Run tests
./gradlew test
```

---

## Issue Backlog

See `docs/GITHUB_ISSUES.md` for all 14 issues ready to file.

Build order:
1. #1 Room setup → #2 Auth → #3 Workers
2. #4 CF Verification → #5 Companion API → #6 CodeChef
3. #7 Gemma Anti-Cheat → #8 AI Debrief
4. #9 Dashboard UI → #10 Profile → #11 Heatmap → #12 Widget
5. #13 Supabase Sync → #14 Seasons

---

## Database

14 Room entities. Mirrors Supabase PostgreSQL schema exactly.
All tables have Row Level Security enabled — hunters can only access their own data.

---

*Season I active. The System is watching.*
