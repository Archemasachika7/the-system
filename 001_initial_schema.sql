-- ============================================================
-- THE SYSTEM — Supabase PostgreSQL Migration
-- Version: 001_initial_schema
-- Mirrors the Room schema exactly. Room = source of truth.
-- Supabase = remote sync + auth + realtime.
-- ============================================================

-- Enable UUID extension
create extension if not exists "pgcrypto";

-- ─────────────────────────────────────────────
-- ENUMS
-- ─────────────────────────────────────────────

create type hunter_rank as enum ('F','E','D','C','B','A','S');
create type profile_theme as enum ('DEFAULT','SHADOW','CRIMSON','VOID');
create type quest_type as enum ('DSA','ML','CIVIL','YT_LECTURE','PROJECT','CUSTOM');
create type quest_severity as enum ('S','A','B','C','D');
create type quest_status as enum ('PENDING','ACTIVE','PENDING_VERIFY','VERIFIED','FAILED','EXPIRED');
create type verification_method as enum ('CF_API','CODECHEF_SCRAPE','AI_EVAL','COMPANION_API','MANUAL');
create type verification_status as enum ('PENDING','IN_PROGRESS','VERIFIED','FAILED','SKIPPED');
create type penalty_type as enum ('DEADLINE_BREACH','AI_EVAL_FAIL','MANUAL_PENALTY','STREAK_BREAK');
create type session_source as enum ('MANUAL','AUTO_QUEST','BACKGROUND');
create type skill_track_type as enum ('DSA','ML','CIVIL','YT','PROJECT','CUSTOM');
create type notification_type as enum ('DEADLINE_WARN_2H','DEADLINE_WARN_30M','BREACH','STREAK_REMINDER','MORNING_BRIEF','SEASON_END','XP_MILESTONE');
create type sync_operation as enum ('INSERT','UPDATE','DELETE');
create type sync_status as enum ('PENDING','IN_FLIGHT','DONE','FAILED');

-- ─────────────────────────────────────────────
-- HUNTER
-- ─────────────────────────────────────────────

create table hunter (
    id                  uuid primary key default gen_random_uuid(),
    supabase_uid        uuid references auth.users(id) on delete cascade,
    username            text not null unique,
    display_name        text not null,
    bio                 text default '' check (char_length(bio) <= 160),
    avatar_url          text,
    title               text default 'Awakened',
    title_unlocked_ids  jsonb default '[]',
    badges_json         jsonb default '[]',
    profile_theme       profile_theme default 'DEFAULT',
    preferred_track_id  uuid,                              -- FK set after skill_track created
    codeforces_handle   text,
    codechef_handle     text,
    rank                hunter_rank default 'F',
    hp                  int default 100 check (hp >= 0),
    max_hp              int default 100,
    xp                  int default 0 check (xp >= 0),
    level               int default 1,
    streak              int default 0,
    best_streak         int default 0,
    current_season_id   uuid,
    total_playtime_ms   bigint default 0,
    last_synced_at      bigint default 0,
    created_at          timestamptz default now(),
    updated_at          timestamptz default now()
);

-- RLS: hunters can only read/write their own row
alter table hunter enable row level security;
create policy "hunter_own" on hunter
    using (supabase_uid = auth.uid())
    with check (supabase_uid = auth.uid());

-- ─────────────────────────────────────────────
-- SKILL_TRACK
-- ─────────────────────────────────────────────

create table skill_track (
    id              uuid primary key default gen_random_uuid(),
    hunter_id       uuid not null references hunter(id) on delete cascade,
    name            text not null,
    type            skill_track_type not null,
    total_xp        int default 0,
    earned_xp       int default 0,
    completion_pct  float default 0,
    color_hex       text default '#00D4FF',
    icon_slug       text default 'code',
    created_at      timestamptz default now()
);

alter table skill_track enable row level security;
create policy "track_own" on skill_track
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- SEASON
-- ─────────────────────────────────────────────

create table season (
    id              uuid primary key default gen_random_uuid(),
    hunter_id       uuid not null references hunter(id) on delete cascade,
    number          int not null,
    title           text not null,
    started_at      bigint not null,
    ends_at         bigint not null,
    rank_at_start   hunter_rank default 'F',
    rank_at_end     hunter_rank,
    total_xp_earned int default 0,
    report_text     text
);

alter table season enable row level security;
create policy "season_own" on season
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- ROADMAP
-- ─────────────────────────────────────────────

create table roadmap (
    id              uuid primary key default gen_random_uuid(),
    hunter_id       uuid not null references hunter(id) on delete cascade,
    track_id        uuid references skill_track(id) on delete set null,
    title           text not null,
    description     text default '',
    target_date     bigint,
    total_xp        int default 0,
    earned_xp       int default 0,
    completion_pct  float default 0,
    is_active       boolean default true,
    created_at      timestamptz default now()
);

alter table roadmap enable row level security;
create policy "roadmap_own" on roadmap
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- QUEST
-- ─────────────────────────────────────────────

create table quest (
    id                  uuid primary key default gen_random_uuid(),
    hunter_id           uuid not null references hunter(id) on delete cascade,
    track_id            uuid references skill_track(id) on delete set null,
    roadmap_id          uuid references roadmap(id) on delete set null,
    title               text not null,
    description         text default '',
    type                quest_type not null,
    severity            quest_severity default 'C',
    status              quest_status default 'ACTIVE',
    xp_reward           int not null,
    hp_penalty          int not null,
    deadline_at         bigint not null,
    completed_at        bigint,
    verification_method verification_method not null,
    external_ref        text,
    is_ai_generated     boolean default false,
    ai_context          text,
    created_at          timestamptz default now(),
    updated_at          timestamptz default now()
);

create index quest_hunter_status on quest(hunter_id, status);
create index quest_deadline on quest(deadline_at);

alter table quest enable row level security;
create policy "quest_own" on quest
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- VERIFICATION
-- ─────────────────────────────────────────────

create table verification (
    id              uuid primary key default gen_random_uuid(),
    quest_id        uuid not null unique references quest(id) on delete cascade,
    method          verification_method not null,
    status          verification_status default 'PENDING',
    external_id     text,
    raw_response    text,
    attempts        int default 0,
    verified_at     bigint,
    last_attempt_at bigint
);

alter table verification enable row level security;
create policy "verification_own" on verification
    using (quest_id in (select id from quest where hunter_id = (select id from hunter where supabase_uid = auth.uid())));

-- ─────────────────────────────────────────────
-- AI_EVAL
-- ─────────────────────────────────────────────

create table ai_eval (
    id              uuid primary key default gen_random_uuid(),
    quest_id        uuid not null references quest(id) on delete cascade,
    summary_text    text not null,
    score           float not null check (score >= 0 and score <= 10),
    passed          boolean not null,
    feedback_text   text,
    model_used      text default 'gemma-3-27b-it',
    evaluated_at    bigint default extract(epoch from now()) * 1000
);

alter table ai_eval enable row level security;
create policy "ai_eval_own" on ai_eval
    using (quest_id in (select id from quest where hunter_id = (select id from hunter where supabase_uid = auth.uid())));

-- ─────────────────────────────────────────────
-- PENALTY_EVENT (append-only)
-- ─────────────────────────────────────────────

create table penalty_event (
    id          uuid primary key default gen_random_uuid(),
    hunter_id   uuid not null references hunter(id) on delete cascade,
    quest_id    uuid references quest(id) on delete set null,
    type        penalty_type not null,
    hp_deducted int not null,
    xp_deducted int not null,
    reason      text not null,
    fired_at    bigint default extract(epoch from now()) * 1000
);

-- No UPDATE or DELETE policy — append-only enforced at DB level
alter table penalty_event enable row level security;
create policy "penalty_select_own" on penalty_event for select
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));
create policy "penalty_insert_own" on penalty_event for insert
    with check (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- SESSION_LOG
-- ─────────────────────────────────────────────

create table session_log (
    id          uuid primary key default gen_random_uuid(),
    hunter_id   uuid not null references hunter(id) on delete cascade,
    quest_id    uuid references quest(id) on delete set null,
    track_id    uuid references skill_track(id) on delete set null,
    started_at  bigint not null,
    ended_at    bigint,
    duration_ms bigint default 0,
    source      session_source default 'MANUAL'
);

alter table session_log enable row level security;
create policy "session_own" on session_log
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- DAILY_STATS
-- ─────────────────────────────────────────────

create table daily_stats (
    id                  uuid primary key default gen_random_uuid(),
    hunter_id           uuid not null references hunter(id) on delete cascade,
    date                text not null,
    quests_completed    int default 0,
    xp_earned           int default 0,
    hp_lost             int default 0,
    minutes_tracked     int default 0,
    intensity_score     float default 0 check (intensity_score >= 0 and intensity_score <= 1),
    track_breakdown     jsonb default '{}',
    unique(hunter_id, date)
);

alter table daily_stats enable row level security;
create policy "stats_own" on daily_stats
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- DAILY_DEBRIEF
-- ─────────────────────────────────────────────

create table daily_debrief (
    id              uuid primary key default gen_random_uuid(),
    hunter_id       uuid not null references hunter(id) on delete cascade,
    date            text not null,
    summary_text    text not null,
    quests_done     int default 0,
    hours_tracked   float default 0,
    xp_earned       int default 0,
    generated_at    bigint default extract(epoch from now()) * 1000,
    unique(hunter_id, date)
);

alter table daily_debrief enable row level security;
create policy "debrief_own" on daily_debrief
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- YT_LECTURE
-- ─────────────────────────────────────────────

create table yt_lecture (
    id                  uuid primary key default gen_random_uuid(),
    quest_id            uuid references quest(id) on delete set null,
    track_id            uuid references skill_track(id) on delete set null,
    ai_eval_id          uuid references ai_eval(id) on delete set null,
    title               text not null,
    channel             text not null,
    duration_min        int not null,
    companion_ref_id    text not null unique,
    watched_at          bigint default extract(epoch from now()) * 1000
);

alter table yt_lecture enable row level security;
create policy "yt_own" on yt_lecture
    using (quest_id in (select id from quest where hunter_id = (select id from hunter where supabase_uid = auth.uid())));

-- ─────────────────────────────────────────────
-- NOTIFICATION
-- ─────────────────────────────────────────────

create table notification (
    id              uuid primary key default gen_random_uuid(),
    hunter_id       uuid not null references hunter(id) on delete cascade,
    type            notification_type not null,
    title           text not null,
    body            text not null,
    scheduled_at    bigint not null,
    fired_at        bigint,
    is_read         boolean default false,
    deep_link       text
);

alter table notification enable row level security;
create policy "notification_own" on notification
    using (hunter_id = (select id from hunter where supabase_uid = auth.uid()));

-- ─────────────────────────────────────────────
-- REALTIME — enable for key tables
-- ─────────────────────────────────────────────

alter publication supabase_realtime add table quest;
alter publication supabase_realtime add table hunter;
alter publication supabase_realtime add table notification;

-- ─────────────────────────────────────────────
-- STORAGE BUCKET — avatars
-- ─────────────────────────────────────────────

insert into storage.buckets (id, name, public) values ('avatars', 'avatars', true);

create policy "avatar_upload" on storage.objects for insert
    with check (bucket_id = 'avatars' and auth.uid()::text = (storage.foldername(name))[1]);

create policy "avatar_read" on storage.objects for select
    using (bucket_id = 'avatars');
