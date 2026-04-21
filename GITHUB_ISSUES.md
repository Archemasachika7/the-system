# The System — GitHub Issues Backlog
# Copy each block directly into GitHub Issues. Labels shown in brackets.

---

## MILESTONE 1 — Foundation

### Issue #1 [setup] [P0]
**Title:** Initialize Android project + Room database

**Tasks:**
- [ ] Create Android project with namespace `com.thesystem`
- [ ] Add all dependencies from `app/build.gradle.kts`
- [ ] Wire `SystemDatabase` with all 14 entities
- [ ] Verify Room compiles — run `./gradlew kspDebugKotlin`
- [ ] Add `local.properties` to `.gitignore`
- [ ] Create `secrets.example` documenting required keys

**Definition of done:** `./gradlew assembleDebug` passes with no errors.

---

### Issue #2 [auth] [P0]
**Title:** Supabase Auth + Hunter profile creation flow

**Tasks:**
- [ ] Run SQL migration `001_initial_schema.sql` in Supabase dashboard
- [ ] Add Supabase client singleton via Hilt `NetworkModule`
- [ ] Build `AuthViewModel`: email login + Google OAuth
- [ ] On login: create `HunterEntity` in Room → enqueue to `SyncQueue`
- [ ] Build `ProfileSetupScreen`: display_name, bio (160 char), avatar upload
- [ ] Upload avatar to Supabase Storage `avatars/` bucket
- [ ] Store `avatar_url` in `HunterEntity`
- [ ] Encrypt JWT in `EncryptedSharedPreferences`

**Definition of done:** User can sign up, set profile pic + bio, and data persists across app restarts.

---

### Issue #3 [workers] [P0]
**Title:** Register all WorkManager workers on app startup

**Tasks:**
- [ ] Create `WorkManagerInitializer` called from `Application.onCreate()`
- [ ] Register `DeadlineWorker` — periodic 15 min
- [ ] Register `VerificationWorker` — periodic 30 min, network required
- [ ] Register `StatsAggregatorWorker` — daily at midnight via `setInitialDelay`
- [ ] Register `SyncWorker` — periodic 1 hour, network required
- [ ] Add Hilt `@HiltWorkerFactory` binding
- [ ] Write unit tests for `DeadlineWorker` penalty calculation logic

**Definition of done:** All 4 workers appear in Android Studio's Background Task Inspector running on schedule.

---

## MILESTONE 2 — Core Quest Engine

### Issue #4 [verification] [P1]
**Title:** Codeforces API auto-verification

**Tasks:**
- [ ] Create `CodeforcesApiService` (Retrofit) — endpoint: `https://codeforces.com/api/user.status`
- [ ] Filter: `verdict == "OK"` AND `programmingLanguage contains "Python"` AND `creationTimeSeconds > quest.createdAt`
- [ ] On match: call `verificationDao.markVerified()` + `questDao.markVerified()` + `hunterDao.addXp()`
- [ ] Wire into `VerificationWorker.checkCodeforces()`
- [ ] Handle rate limiting (CF API: 1 req/sec)
- [ ] Write integration test with mock CF response JSON

**Definition of done:** A solved CF problem in Python auto-marks the linked quest as VERIFIED within 30 minutes.

---

### Issue #5 [verification] [P1]
**Title:** Companion web app + YT lecture tracking API

**Tasks:**
- [ ] Create Next.js app in `/companion-app`
- [ ] Supabase client in companion app (same project)
- [ ] `/api/lectures` endpoint: POST to log a lecture, GET to list by hunter_id
- [ ] Auth: Supabase JWT validation on all endpoints
- [ ] Android: create `CompanionApiService` (Retrofit) polling companion
- [ ] On new lecture found: create `YtLectureEntity` + linked `QuestEntity` if applicable
- [ ] Deploy to Vercel via CI/CD (Job 4 in `ci.yml`)

**Definition of done:** Logging a lecture on companion web app creates a quest in the Android app within 30 min.

---

### Issue #6 [verification] [P2]
**Title:** CodeChef scraper (Jsoup)

**Tasks:**
- [ ] Create `CodechefScraper` using Jsoup
- [ ] Parse recent submissions from `codechef.com/users/{handle}`
- [ ] Match by problem code + verdict = "AC"
- [ ] Wire into `VerificationWorker.checkCodechef()`
- [ ] Respect robots.txt — scrape max 1x per hour per user
- [ ] Handle HTML structure changes gracefully (log + skip, never crash)

**Definition of done:** An accepted CodeChef submission auto-verifies a linked quest.

---

## MILESTONE 3 — AI Layer

### Issue #7 [ai] [P1]
**Title:** Gemma 4 anti-cheat evaluator

**Tasks:**
- [ ] Create `GemmaApiService` (Retrofit or OkHttp) calling Gemma 4 Cloud API
- [ ] System prompt: strict evaluator, returns only JSON `{score: float, pass: bool, feedback: string}`
- [ ] `EvalRepository.evaluate(questId, summaryText)` → `AiEvalEntity`
- [ ] Pass threshold: score >= 7.0
- [ ] Retry policy: 2 free retries, 3rd fail = `PenaltyEventEntity` (AI_EVAL_FAIL)
- [ ] Build `SummarySubmitScreen` with Gemma feedback display
- [ ] Store all attempts in `ai_eval` table

**Definition of done:** Submitting a shallow summary scores < 7 and shows feedback. A detailed summary scores ≥ 7 and awards XP.

---

### Issue #8 [ai] [P2]
**Title:** Gemma 4 daily debrief + AI micro-quest generator

**Tasks:**
- [ ] `DebriefWorker` (11pm daily): aggregate day's data → Gemma 4 API → store `DailyDebriefEntity`
- [ ] `MicroQuestGenerator`: reads weak track data from Room → Gemma 4 → parse JSON array of quests
- [ ] Build `DailyDebriefScreen` showing formatted debrief text
- [ ] Build "Generate quests for available time" UI — input minutes → show 3 AI quests
- [ ] Each micro-quest: `is_ai_generated = true`, auto-linked to correct track

**Definition of done:** App generates 3 personalized quests given "I have 45 minutes".

---

## MILESTONE 4 — UI + Polish

### Issue #9 [ui] [P1]
**Title:** Dashboard screen (main hunter HQ)

**Tasks:**
- [ ] Implement `DashboardScreen` matching the approved UI design
- [ ] HP/XP/Streak bars with animated fills
- [ ] Quest board: 3 columns (Active / Pending Verify / Completed)
- [ ] Skill track progress cards (5 tracks)
- [ ] System log (recent activity feed)
- [ ] Metric cards (day count, quests, CF problems, penalties)
- [ ] Dark glassmorphism aesthetic from approved mockup
- [ ] Orbitron font for headers, Rajdhani for body

**Definition of done:** Dashboard renders all live data from Room via Flow/StateFlow.

---

### Issue #10 [ui] [P2]
**Title:** Hunter profile screen

**Tasks:**
- [ ] Profile picture (Coil), display name, title badge, bio
- [ ] HP/XP bars, rank badge (F→S)
- [ ] Unlockable titles list
- [ ] Badges grid
- [ ] Profile theme selector (DEFAULT/SHADOW/CRIMSON/VOID)
- [ ] Edit profile bottom sheet
- [ ] Season history card

**Definition of done:** Full profile screen rendered with real data.

---

### Issue #11 [feature] [P2]
**Title:** Activity heatmap (52-week GitHub-style grid)

**Tasks:**
- [ ] Read `DailyStatsEntity` for past 365 days
- [ ] Render 52×7 grid in Compose Canvas
- [ ] Cell color = `intensityScore` mapped to cyan ramp
- [ ] Tap cell: show day's stats in bottom sheet
- [ ] Per-track filter toggle
- [ ] Best streak highlight

**Definition of done:** Heatmap renders 1 year of activity data with working tap interaction.

---

### Issue #12 [feature] [P2]
**Title:** Android home screen widget (Glance API)

**Tasks:**
- [ ] `SystemWidget` using Glance AppWidget
- [ ] Show: HP bar, today's active quests, streak count
- [ ] Pitch-black background, Orbitron font
- [ ] Updates every 30 min via WorkManager
- [ ] Tap to open dashboard deep link

**Definition of done:** Widget visible on home screen, updates automatically.

---

## MILESTONE 5 — Sync + Seasons

### Issue #13 [infra] [P1]
**Title:** Supabase offline sync (SyncWorker full implementation)

**Tasks:**
- [ ] `SyncWorker.doWork()`: process `SyncQueue` batch via Supabase PostgREST
- [ ] Upsert strategy: `on_conflict=id` for all tables
- [ ] Exponential backoff: retry delay = `2^retryCount` minutes, max 5 retries
- [ ] `NetworkMonitor` LiveData — only sync when connected
- [ ] On login on new device: pull all data from Supabase → seed Room

**Definition of done:** Data survives device wipe and restores on re-login.

---

### Issue #14 [feature] [P3]
**Title:** Seasons system + rank ladder

**Tasks:**
- [ ] `SeasonWorker`: monitor `season.ends_at`, trigger season close sequence
- [ ] Season close: archive stats → partial rank reset → create new `SeasonEntity`
- [ ] Gemma 4 generates Season Report text
- [ ] `SeasonEndScreen`: animated rank reveal
- [ ] Rank progression: F→E needs 1000 XP in season, E→D needs 2500, etc.

**Definition of done:** Season closes automatically at end date, rank updates, new season begins.
