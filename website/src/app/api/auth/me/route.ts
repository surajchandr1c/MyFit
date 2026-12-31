import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import { getVerifiedEnvAdminFromCookies } from "@/utils/adminAuth";

export async function GET(request: Request) {
  // Check server-signed HttpOnly admin session first.
  const envAdmin = await getVerifiedEnvAdminFromCookies();
  if (envAdmin) {
    return NextResponse.json({
      authenticated: true,
      email: envAdmin.email,
      isAdmin: true,
    });
  }

  try {
    const cookieStore = await cookies();
    const supabase = createClient(cookieStore, {
      secure: isSecureCookieContext(request),
    });
    const { data, error } = await supabase.auth.getUser();

    if (error || !data.user) {
      return NextResponse.json({ authenticated: false }, { status: 200 });
    }

    const { data: profile } = await supabase
      .from("profiles")
      .select("is_admin")
      .eq("id", data.user.id)
      .single();

    return NextResponse.json({
      authenticated: true,
      email: data.user.email,
      isAdmin: Boolean(profile?.is_admin),
    });
  } catch {
    return NextResponse.json({ authenticated: false }, { status: 200 });
  }
}
