-- MyFit — Admin Broadcast & Targeted User Notifications
-- Migration: 20270101000001_app_notifications.sql

create table if not exists public.app_notifications (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    message text not null,
    category text not null default 'announcement'
        check (category in ('announcement', 'feature', 'bugfix', 'update', 'custom')),
    target_type text not null default 'all'
        check (target_type in ('all', 'selected')),
    target_user_ids uuid[] not null default '{}',
    sent_by_email text not null default 'admin',
    created_at timestamptz not null default now()
);

alter table public.app_notifications enable row level security;

-- Public/authenticated users see broadcast messages ('all') and targeted messages sent to their UID only.
drop policy if exists "app_notifications_select_visible" on public.app_notifications;
create policy "app_notifications_select_visible"
    on public.app_notifications for select
    using (
        target_type = 'all'
        or (auth.uid() is not null and auth.uid() = any(target_user_ids))
    );

grant select on public.app_notifications to anon, authenticated;

-- Only admins (or server-side SUPABASE_SECRET_KEY) can insert, edit, or delete notifications.
drop policy if exists "app_notifications_admin_write" on public.app_notifications;
create policy "app_notifications_admin_write"
    on public.app_notifications for all
    using (exists (select 1 from public.profiles where id = auth.uid() and is_admin = true))
    with check (exists (select 1 from public.profiles where id = auth.uid() and is_admin = true));

-- Enable Realtime so live clients can subscribe if desired
do $$
begin
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = 'app_notifications') then
        alter publication supabase_realtime add table public.app_notifications;
    end if;
end $$;
