// Server-only helper for @supabase/server (JWT verification via JWKS + admin DB access).
// Never import this file from any "use client" component.

export function getSupabaseServerEnv() {
  return {
    url: process.env.SUPABASE_URL,
    publishableKey:
      process.env.SUPABASE_PUBLISHABLE_KEY ?? process.env.SUPABASE_ANON_KEY,
    secretKey:
      process.env.SUPABASE_SECRET_KEY?.trim() ||
      process.env.SUPABASE_SERVICE_ROLE_KEY?.trim() ||
      undefined,
    jwksUrl:
      process.env.SUPABASE_JWKS_URL ??
      (process.env.SUPABASE_URL
        ? `${process.env.SUPABASE_URL.replace(/\/$/, "")}/auth/v1/.well-known/jwks.json`
        : undefined),
  };
}
