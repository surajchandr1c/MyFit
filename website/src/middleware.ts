import { type NextRequest } from "next/server";
import { updateSession } from "@/utils/supabase/middleware";

export async function middleware(request: NextRequest) {
  return await updateSession(request);
}

// Only refresh Supabase auth cookies on routes that actually require sessions.
// Keeping public pages (/, /privacy, /terms) free of middleware auth calls prevents latency/timeouts.
export const config = {
  matcher: ["/admin/:path*", "/api/admin/:path*", "/api/auth/:path*"],
};
