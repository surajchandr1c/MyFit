import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import { ADMIN_SESSION_COOKIE } from "@/utils/adminAuth";

export async function POST(request: Request) {
  const secure = isSecureCookieContext(request);
  const res = NextResponse.json({ ok: true });
  res.cookies.set(ADMIN_SESSION_COOKIE, "", {
    httpOnly: true,
    sameSite: "lax",
    secure,
    path: "/",
    maxAge: 0,
  });

  try {
    const cookieStore = await cookies();
    const supabase = createClient(cookieStore, { secure });
    await supabase.auth.signOut();
  } catch {
    // Ignore if no Supabase session existed.
  }
  return res;
}
