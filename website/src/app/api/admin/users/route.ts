import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient as createSupabaseAdminClient } from "@supabase/supabase-js";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import { getSupabaseServerEnv } from "@/utils/supabase/serverEnv";
import { getVerifiedEnvAdminFromCookies } from "@/utils/adminAuth";

async function requireAdmin(request: Request): Promise<boolean> {
  const envAdmin = await getVerifiedEnvAdminFromCookies();
  if (envAdmin) return true;

  const cookieStore = await cookies();
  const supabase = createClient(cookieStore, { secure: isSecureCookieContext(request) });
  const { data: userData } = await supabase.auth.getUser();
  if (!userData?.user) return false;
  const { data: profile } = await supabase
    .from("profiles")
    .select("is_admin")
    .eq("id", userData.user.id)
    .single();
  return Boolean(profile?.is_admin);
}

export async function GET(request: Request) {
  try {
    const allowed = await requireAdmin(request);
    if (!allowed) {
      return NextResponse.json({ error: "Admin authentication required." }, { status: 401 });
    }

    const { url, secretKey } = getSupabaseServerEnv();
    if (!url || !secretKey) {
      return NextResponse.json({ error: "SUPABASE_SECRET_KEY is not configured on the server." }, { status: 500 });
    }

    const admin = createSupabaseAdminClient(url, secretKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });

    const [{ data: profiles }, { data: authUsersData }] = await Promise.all([
      admin.from("profiles").select("id, email, display_name, created_at").order("created_at", { ascending: false }),
      admin.auth.admin.listUsers({ perPage: 200 }),
    ]);

    const merged = new Map<string, { id: string; email: string; display_name: string; created_at: string }>();

    for (const p of profiles ?? []) {
      merged.set(p.id, {
        id: p.id,
        email: p.email ?? "",
        display_name: p.display_name ?? "Athlete",
        created_at: p.created_at ?? "",
      });
    }
    for (const u of authUsersData?.users ?? []) {
      if (!merged.has(u.id)) {
        merged.set(u.id, {
          id: u.id,
          email: u.email ?? "",
          display_name: (u.user_metadata?.display_name as string | undefined) || u.email?.split("@")[0] || "Athlete",
          created_at: u.created_at ?? "",
        });
      }
    }

    return NextResponse.json({ users: Array.from(merged.values()) });
  } catch {
    return NextResponse.json({ error: "Failed to load users." }, { status: 500 });
  }
}
