# MyFit Routine — Backend Setup (Supabase)

## Architecture
- **Database**: PostgreSQL with strict **Row Level Security (RLS)** isolating every user's workouts, routines, exercise logs, body weight history, alarms, and profile data.
- **Auth**: Supabase Email/Password Auth with password reset emails and automatic trigger seeding the default 6-day split (including Thursday Push B).
- **Storage**: Public `apk-releases` bucket for signed APK downloads; uploads restricted to authenticated admins.
- **Edge Function**: `publish-release` validates an authenticated admin JWT before writing release metadata or marking a version as latest.

## Deployment Steps
1. Create a new Supabase project at https://supabase.com.
2. Run the SQL migration:
   ```bash
   supabase db push
   # or paste backend/supabase/migrations/0001_initial_schema.sql in the SQL Editor
   ```
3. Deploy the admin release Edge Function:
   ```bash
   supabase functions deploy publish-release
   ```
4. Promote your administrator account in SQL Editor:
   ```sql
   update public.profiles set is_admin = true where email = 'you@yourdomain.com';
   ```
5. Pass only the **public** URL and **anon** key into Android & Next.js:
   - Android (`gradle.properties` or `-P` flags — never commit private secrets):
     ```
     SUPABASE_URL=https://YOUR_PROJECT.supabase.co
     SUPABASE_ANON_KEY=YOUR_PUBLIC_ANON_KEY
     ```
   - Next.js (`website/.env.local`):
     ```
     NEXT_PUBLIC_SUPABASE_URL=https://YOUR_PROJECT.supabase.co
     NEXT_PUBLIC_SUPABASE_ANON_KEY=YOUR_PUBLIC_ANON_KEY
     ```
6. **Never** embed `SUPABASE_SERVICE_ROLE_KEY` in the Android APK or public website client bundle.
