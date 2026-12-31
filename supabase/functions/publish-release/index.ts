// Supabase Edge Function: publish-release
// Protected by verified admin JWT (is_admin = true) — never exposes service_role key to clients.

import { serve } from "https://deno.land/std@0.208.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

serve(async (req) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { "Content-Type": "application/json" },
    });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const authHeader = req.headers.get("Authorization");

  if (!authHeader?.startsWith("Bearer ")) {
    return new Response(JSON.stringify({ error: "Unauthorized" }), {
      status: 401,
      headers: { "Content-Type": "application/json" },
    });
  }

  const adminClient = createClient(supabaseUrl, serviceKey);
  const token = authHeader.replace("Bearer ", "");
  const { data: userData, error: userErr } = await adminClient.auth.getUser(token);
  if (userErr || !userData.user) {
    return new Response(JSON.stringify({ error: "Invalid token" }), {
      status: 401,
      headers: { "Content-Type": "application/json" },
    });
  }

  const { data: profile } = await adminClient
    .from("profiles")
    .select("is_admin")
    .eq("id", userData.user.id)
    .single();

  if (!profile?.is_admin) {
    return new Response(JSON.stringify({ error: "Admin privileges required" }), {
      status: 403,
      headers: { "Content-Type": "application/json" },
    });
  }

  const body = await req.json();
  const {
    version_name,
    version_code,
    download_url,
    sha256_checksum,
    file_size_bytes,
    release_notes,
    mark_latest,
  } = body;

  if (!version_name || !version_code || !download_url || !sha256_checksum) {
    return new Response(JSON.stringify({ error: "Missing required release fields" }), {
      status: 400,
      headers: { "Content-Type": "application/json" },
    });
  }

  if (mark_latest) {
    await adminClient.from("app_releases").update({ is_latest: false }).eq("is_latest", true);
  }

  const { data, error } = await adminClient
    .from("app_releases")
    .upsert(
      {
        version_name,
        version_code,
        download_url,
        sha256_checksum,
        file_size_bytes: file_size_bytes ?? 0,
        release_notes: release_notes ?? "",
        is_latest: Boolean(mark_latest),
        published_at: new Date().toISOString(),
      },
      { onConflict: "version_name" }
    )
    .select()
    .single();

  if (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }

  return new Response(JSON.stringify({ ok: true, release: data }), {
    headers: { "Content-Type": "application/json" },
  });
});
