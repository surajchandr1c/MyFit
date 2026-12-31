import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient as createSupabaseAdminClient } from "@supabase/supabase-js";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import { getSupabaseServerEnv } from "@/utils/supabase/serverEnv";
import { getVerifiedEnvAdminFromCookies } from "@/utils/adminAuth";

const ALLOWED_CATEGORIES = new Set(["announcement", "feature", "bugfix", "update", "custom"]);

async function resolveAdminEmail(request: Request): Promise<string | null> {
  const envAdmin = await getVerifiedEnvAdminFromCookies();
  if (envAdmin) return envAdmin.email;

  const cookieStore = await cookies();
  const supabase = createClient(cookieStore, { secure: isSecureCookieContext(request) });
  const { data: userData } = await supabase.auth.getUser();
  if (!userData?.user) return null;
  const { data: profile } = await supabase
    .from("profiles")
    .select("is_admin, email")
    .eq("id", userData.user.id)
    .single();
  if (!profile?.is_admin) return null;
  return profile.email ?? userData.user.email ?? "admin";
}

export async function GET(request: Request) {
  try {
    const adminEmail = await resolveAdminEmail(request);
    if (!adminEmail) {
      return NextResponse.json({ error: "Admin authentication required." }, { status: 401 });
    }

    const { url, secretKey } = getSupabaseServerEnv();
    if (!url || !secretKey) {
      return NextResponse.json({ error: "SUPABASE_SECRET_KEY is not configured on the server." }, { status: 500 });
    }

    const admin = createSupabaseAdminClient(url, secretKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });

    const { data, error } = await admin
      .from("app_notifications")
      .select("id, title, message, category, target_type, target_user_ids, sent_by_email, created_at")
      .order("created_at", { ascending: false })
      .limit(50);

    if (error) {
      return NextResponse.json({ error: error.message }, { status: 500 });
    }
    return NextResponse.json({ notifications: data ?? [] });
  } catch {
    return NextResponse.json({ error: "Failed to load notifications." }, { status: 500 });
  }
}

export async function POST(request: Request) {
  try {
    const adminEmail = await resolveAdminEmail(request);
    if (!adminEmail) {
      return NextResponse.json({ error: "Admin authentication required." }, { status: 401 });
    }

    const body = await request.json();
    const title = String(body.title ?? "").trim();
    const message = String(body.message ?? "").trim();
    const rawCategory = String(body.category ?? "custom").trim().toLowerCase();
    const category = ALLOWED_CATEGORIES.has(rawCategory) ? rawCategory : "custom";
    const targetType = body.target_type === "selected" ? "selected" : "all";
    const targetUserIds: string[] = Array.isArray(body.target_user_ids)
      ? body.target_user_ids.map((v: unknown) => String(v).trim()).filter(Boolean)
      : [];

    if (!title || title.length > 100) {
      return NextResponse.json({ error: "Title is required (max 100 characters)." }, { status: 400 });
    }
    if (!message || message.length > 1000) {
      return NextResponse.json({ error: "Message is required (max 1000 characters)." }, { status: 400 });
    }
    if (targetType === "selected" && targetUserIds.length === 0) {
      return NextResponse.json({ error: "Select at least one user when sending to selected users." }, { status: 400 });
    }

    const { url, secretKey } = getSupabaseServerEnv();
    if (!url || !secretKey) {
      return NextResponse.json({ error: "SUPABASE_SECRET_KEY is not configured on the server." }, { status: 500 });
    }

    const admin = createSupabaseAdminClient(url, secretKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });

    const { data, error } = await admin
      .from("app_notifications")
      .insert({
        title,
        message,
        category,
        target_type: targetType,
        target_user_ids: targetType === "selected" ? targetUserIds : [],
        sent_by_email: adminEmail,
      })
      .select()
      .single();

    if (error) {
      return NextResponse.json({ error: error.message }, { status: 500 });
    }

    return NextResponse.json({ ok: true, notification: data });
  } catch {
    return NextResponse.json({ error: "Failed to send notification." }, { status: 500 });
  }
}
