-- MyFit — Complete Initial Schema, RLS, Auth Trigger, Storage Policies & Realtime
-- Migration: 20261231000001_initial_myfit_schema.sql

create extension if not exists "pgcrypto";

-- 1. PROFILES
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text not null,
    display_name text not null default 'Athlete',
    photo_url text,
    age int,
    height_cm numeric(5,2),
    weight_kg numeric(5,2),
    fitness_goal text not null default 'Muscle Building',
    experience_level text not null default 'Intermediate',
    is_admin boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    created_at timestamptz not null default now()
);

-- 2. SHARED & CUSTOM EXERCISES
create table if not exists public.exercises (
    id text primary key,
    owner_user_id uuid references auth.users(id) on delete cascade,
    name text not null,
    muscle_group text not null,
    difficulty text not null default 'Intermediate',
    equipment text not null default 'Bodyweight',
    instructions text not null,
    common_mistakes text not null default '',
    recommended_sets_reps text not null default '3 × 10',
    image_key text not null default 'chest',
    is_custom boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- 3. WORKOUT DAYS (Per-User 6-Day Split + Sunday Rest)
create table if not exists public.workout_days (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    day_of_week int not null check (day_of_week between 1 and 7),
    title text not null,
    subtitle text not null default '',
    target_muscles_csv text not null default '',
    is_rest_day boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    unique(user_id, day_of_week)
);

-- 4. ROUTINE EXERCISES
create table if not exists public.routine_exercises (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    workout_day_id text not null references public.workout_days(id) on delete cascade,
    exercise_id text not null,
    exercise_name text not null,
    muscle_group text not null,
    sets int not null default 3,
    reps text not null default '10',
    weight_kg numeric(6,2) not null default 0,
    rest_seconds int not null default 75,
    instructions text not null default '',
    image_key text not null default 'chest',
    order_index int not null default 0,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- 5. WORKOUT SESSIONS
create table if not exists public.workout_sessions (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    workout_title text not null,
    date_iso text not null,
    duration_seconds int not null default 0,
    total_sets int not null default 0,
    completed_sets int not null default 0,
    total_volume_kg numeric(10,2) not null default 0,
    notes text not null default '',
    completed_at bigint not null
);

-- 6. EXERCISE LOGS
create table if not exists public.exercise_logs (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    session_id text not null references public.workout_sessions(id) on delete cascade,
    exercise_name text not null,
    muscle_group text not null,
    date_iso text not null,
    set_number int not null,
    reps_completed int not null,
    weight_kg numeric(6,2) not null default 0,
    completed_at bigint not null
);

-- 7. BODY WEIGHTS
create table if not exists public.body_weights (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    date_iso text not null,
    weight_kg numeric(5,2) not null,
    note text not null default '',
    recorded_at bigint not null
);

-- 8. ALARM CONFIGS
create table if not exists public.alarm_configs (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    day_of_week int not null check (day_of_week between 1 and 7),
    workout_title text not null,
    hour int not null check (hour between 0 and 23),
    minute int not null check (minute between 0 and 59),
    enabled boolean not null default true,
    is_rest_reminder boolean not null default false,
    sound_key text not null default 'alarm_classic',
    vibrate boolean not null default true,
    snooze_minutes int not null default 10,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    unique(user_id, day_of_week)
);

-- 9. PUBLIC APP RELEASES & DOWNLOAD TELEMETRY
create table if not exists public.app_releases (
    id uuid primary key default gen_random_uuid(),
    version_name text not null unique,
    version_code int not null unique,
    download_url text not null,
    sha256_checksum text not null,
    file_size_bytes bigint not null,
    release_notes text not null default '',
    is_latest boolean not null default false,
    download_count bigint not null default 0,
    published_at timestamptz not null default now()
);

-- ==========================================================
-- ROW LEVEL SECURITY (Strict multi-user isolation)
-- ==========================================================
alter table public.profiles enable row level security;
alter table public.exercises enable row level security;
alter table public.workout_days enable row level security;
alter table public.routine_exercises enable row level security;
alter table public.workout_sessions enable row level security;
alter table public.exercise_logs enable row level security;
alter table public.body_weights enable row level security;
alter table public.alarm_configs enable row level security;
alter table public.app_releases enable row level security;

create policy "profiles_select_own" on public.profiles for select using (auth.uid() = id);
create policy "profiles_insert_own" on public.profiles for insert with check (auth.uid() = id and is_admin = false);
create policy "profiles_update_own" on public.profiles for update using (auth.uid() = id) with check (auth.uid() = id and is_admin = (select is_admin from public.profiles where id = auth.uid()));
create policy "profiles_delete_own" on public.profiles for delete using (auth.uid() = id);

create policy "exercises_select" on public.exercises for select using (owner_user_id is null or auth.uid() = owner_user_id);
create policy "exercises_insert_own" on public.exercises for insert with check (auth.uid() = owner_user_id and is_custom = true);
create policy "exercises_update_own" on public.exercises for update using (auth.uid() = owner_user_id and is_custom = true);
create policy "exercises_delete_own" on public.exercises for delete using (auth.uid() = owner_user_id and is_custom = true);

create policy "workout_days_own" on public.workout_days for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "routine_exercises_own" on public.routine_exercises for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "workout_sessions_own" on public.workout_sessions for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "exercise_logs_own" on public.exercise_logs for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "body_weights_own" on public.body_weights for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "alarm_configs_own" on public.alarm_configs for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "releases_public_read" on public.app_releases for select using (true);
grant select on public.app_releases to anon, authenticated;
create policy "releases_admin_write" on public.app_releases for all
    using (exists (select 1 from public.profiles where id = auth.uid() and is_admin = true))
    with check (exists (select 1 from public.profiles where id = auth.uid() and is_admin = true));

-- Atomic download counter RPC (safe for anonymous public clicks)
create or replace function public.increment_release_download(release_id uuid)
returns void language plpgsql security definer as $$
begin
    update public.app_releases
    set download_count = download_count + 1
    where id = release_id;
end;
$$;

-- Seed default profile + 6-day split + exact Thursday Push B on new user signup
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer as $$
declare
    uid text := new.id::text;
begin
    insert into public.profiles (id, email, display_name)
    values (new.id, coalesce(new.email, ''), coalesce(new.raw_user_meta_data->>'display_name', split_part(coalesce(new.email, 'athlete'), '@', 1)))
    on conflict (id) do nothing;

    insert into public.workout_days (id, user_id, day_of_week, title, subtitle, target_muscles_csv, is_rest_day) values
        (uid || '_day_1', new.id, 1, 'Push A', 'Chest, Shoulders & Triceps', 'Chest,Shoulders,Triceps', false),
        (uid || '_day_2', new.id, 2, 'Pull A', 'Back, Biceps & Rear Deltoids', 'Back,Biceps,Shoulders', false),
        (uid || '_day_3', new.id, 3, 'Legs A', 'Quads, Hamstrings, Glutes, Calves & Core', 'Legs,Glutes,Calves,Abs and Core', false),
        (uid || '_day_4', new.id, 4, 'Push B', 'Upper Chest, Delts & Push Strength', 'Chest,Shoulders,Triceps', false),
        (uid || '_day_5', new.id, 5, 'Pull B', 'Back Width, Biceps & Rear Deltoids', 'Back,Biceps,Shoulders', false),
        (uid || '_day_6', new.id, 6, 'Legs B', 'Legs, Glutes, Calves & Core Power', 'Legs,Glutes,Calves,Abs and Core', false),
        (uid || '_day_7', new.id, 7, 'Rest Day', 'Active Recovery & Mobility', 'Cardio,Abs and Core', true)
    on conflict do nothing;

    insert into public.routine_exercises (id, user_id, workout_day_id, exercise_id, exercise_name, muscle_group, sets, reps, weight_kg, rest_seconds, order_index) values
        (uid || '_re_4_0', new.id, uid || '_day_4', 'ex_incline_bench', 'Incline Bench Press', 'Chest', 2, '10', 35, 75, 0),
        (uid || '_re_4_1', new.id, uid || '_day_4', 'ex_db_flat_bench', 'Dumbbell Flat Bench Press', 'Chest', 2, '10', 15, 75, 1),
        (uid || '_re_4_2', new.id, uid || '_day_4', 'ex_wide_pushups', 'Wide-Grip Push-ups', 'Chest', 2, '8-12', 0, 60, 2),
        (uid || '_re_4_3', new.id, uid || '_day_4', 'ex_arnold_press', 'Dumbbell Arnold Press', 'Shoulders', 2, '10', 10, 75, 3),
        (uid || '_re_4_4', new.id, uid || '_day_4', 'ex_front_raise', 'Dumbbell Front Raises', 'Shoulders', 2, '12', 6, 60, 4),
        (uid || '_re_4_5', new.id, uid || '_day_4', 'ex_close_pushups', 'Close-Grip Push-ups', 'Triceps', 2, '8', 0, 60, 5)
    on conflict do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_user();

-- ==========================================================
-- STORAGE: apk-releases bucket + strict admin-only write RLS
-- ==========================================================
insert into storage.buckets (id, name, public)
values ('apk-releases', 'apk-releases', true)
on conflict (id) do nothing;

create policy "apk_releases_public_read"
    on storage.objects for select
    using (bucket_id = 'apk-releases');

create policy "apk_releases_admin_insert"
    on storage.objects for insert
    with check (
        bucket_id = 'apk-releases'
        and exists (select 1 from public.profiles where id = auth.uid() and is_admin = true)
    );

create policy "apk_releases_admin_update"
    on storage.objects for update
    using (
        bucket_id = 'apk-releases'
        and exists (select 1 from public.profiles where id = auth.uid() and is_admin = true)
    );

create policy "apk_releases_admin_delete"
    on storage.objects for delete
    using (
        bucket_id = 'apk-releases'
        and exists (select 1 from public.profiles where id = auth.uid() and is_admin = true)
    );

-- ==========================================================
-- REALTIME: enable live updates for sessions, routines, weights & releases
-- ==========================================================
do $$
begin
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'workout_sessions') then
        alter publication supabase_realtime add table public.workout_sessions;
    end if;
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'routine_exercises') then
        alter publication supabase_realtime add table public.routine_exercises;
    end if;
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'body_weights') then
        alter publication supabase_realtime add table public.body_weights;
    end if;
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'app_releases') then
        alter publication supabase_realtime add table public.app_releases;
    end if;
end $$;
