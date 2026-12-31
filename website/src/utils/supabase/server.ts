import { createServerClient } from "@supabase/ssr";
import { cookies } from "next/headers";
import { getSupabaseServerEnv } from "@/utils/supabase/serverEnv";

export function isSecureCookieContext(request?: Request): boolean {
  if (request) {
    const proto = request.headers.get("x-forwarded-proto");
    if (proto) return proto.split(",")[0].trim() === "https";
    return request.url.startsWith("https://");
  }
  return process.env.VERCEL === "1" || process.env.FORCE_SECURE_COOKIES === "true";
}

export const createClient = (
  cookieStore: Awaited<ReturnType<typeof cookies>>,
  options?: { secure?: boolean }
) => {
  const { url, publishableKey } = getSupabaseServerEnv();
  const secureCookie = options?.secure ?? isSecureCookieContext();
  return createServerClient(url!, publishableKey!, {
    cookies: {
      getAll() {
        return cookieStore.getAll();
      },
      setAll(cookiesToSet) {
        try {
          cookiesToSet.forEach(({ name, value, options: cookieOpts }) =>
            cookieStore.set(name, value, {
              ...cookieOpts,
              httpOnly: true,
              sameSite: "lax",
              secure: secureCookie,
            })
          );
        } catch {
          // Called from a Server Component; middleware refreshes user sessions.
        }
      },
    },
  });
};
