import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import {
  ADMIN_SESSION_COOKIE,
  adminCookieOptions,
  createAdminSessionToken,
  verifyEnvAdminCredentials,
} from "@/utils/adminAuth";

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const email = String(body?.email ?? "").trim();
    const password = String(body?.password ?? "");

    if (!email || !password) {
      return NextResponse.json(
        { error: "Email and password are required." },
        { status: 400 }
      );
    }

    const secure = isSecureCookieContext(request);

    // 1. Verify against server-only bcrypt-hashed env admin credentials first.
    const envAdmin = await verifyEnvAdminCredentials(email, password);
    if (envAdmin.valid && envAdmin.email) {
      const token = createAdminSessionToken(envAdmin.email);
      if (!token) {
        return NextResponse.json(
          { error: "Server session secret is not configured." },
          { status: 500 }
        );
      }
      const res = NextResponse.json({
        email: envAdmin.email,
        isAdmin: true,
      });
      res.cookies.set(ADMIN_SESSION_COOKIE, token, adminCookieOptions(secure));
      return res;
    }

    // 2. Fall back to Supabase server-side Auth (also bcrypt-hashed).
    const cookieStore = await cookies();
    const supabase = createClient(cookieStore, { secure });
    const { data, error } = await supabase.auth.signInWithPassword({
      email,
      password,
    });

    if (error || !data.user) {
      return NextResponse.json(
        { error: "Invalid email or password." },
        { status: 401 }
      );
    }

    const { data: profile } = await supabase
      .from("profiles")
      .select("is_admin")
      .eq("id", data.user.id)
      .single();

    return NextResponse.json({
      email: data.user.email,
      isAdmin: Boolean(profile?.is_admin),
    });
  } catch {
    return NextResponse.json({ error: "Authentication error." }, { status: 500 });
  }
}
