import fs from "fs";
import path from "path";
import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient as createSupabaseAdminClient } from "@supabase/supabase-js";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
import { getSupabaseServerEnv } from "@/utils/supabase/serverEnv";
import { getVerifiedEnvAdminFromCookies } from "@/utils/adminAuth";

export async function POST(request: Request) {
  try {
    const body = await request.json();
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
      return NextResponse.json(
        { error: "Missing required release fields." },
        { status: 400 }
      );
    }

    const releasePayload = {
      version_name: String(version_name).trim(),
      version_code: Number(version_code),
      download_url: String(download_url).trim(),
      sha256_checksum: String(sha256_checksum).trim(),
      file_size_bytes: Number(file_size_bytes || 0),
      release_notes: String(release_notes ?? "").trim(),
      is_latest: Boolean(mark_latest),
      published_at: new Date().toISOString(),
    };

    // Option 1: Verified server-side bcrypt env admin session
    const envAdmin = await getVerifiedEnvAdminFromCookies();
    if (envAdmin) {
      // Use official supabase-js client (handles both sb_secret_* and legacy service_role JWTs).
      const { url: supaUrl, secretKey: serviceKey } = getSupabaseServerEnv();
      if (supaUrl && serviceKey) {
        const adminClient = createSupabaseAdminClient(supaUrl, serviceKey, {
          auth: { persistSession: false, autoRefreshToken: false },
        });

        if (releasePayload.is_latest) {
          const { error: clearErr } = await adminClient
            .from("app_releases")
            .update({ is_latest: false })
            .eq("is_latest", true);
          if (clearErr) {
            return NextResponse.json(
              { error: `Failed to update previous latest release: ${clearErr.message}` },
              { status: 500 }
            );
          }
        }

        const { data: saved, error: saveErr } = await adminClient
          .from("app_releases")
          .upsert(releasePayload, { onConflict: "version_name" })
          .select()
          .single();

        if (saveErr) {
          return NextResponse.json(
            { error: `Supabase publish failed: ${saveErr.message}` },
            { status: 500 }
          );
        }

        return NextResponse.json({ ok: true, release: saved, storage: "supabase" });
      }

      // Fallback only when no server secret key is configured (local self-hosted mode).
      const relFile = path.join(process.cwd(), "public", "releases.json");
      const current = JSON.parse(fs.readFileSync(relFile, "utf8"));
      const entry = {
        versionName: releasePayload.version_name,
        versionCode: releasePayload.version_code,
        releaseDate: new Date().toISOString().slice(0, 10),
        fileSizeLabel: `${(releasePayload.file_size_bytes / (1024 * 1024)).toFixed(2)} MB`,
        fileSizeBytes: releasePayload.file_size_bytes,
        sha256: releasePayload.sha256_checksum,
        downloadUrl: releasePayload.download_url,
        minAndroid: "Android 8.0 (API 26)+",
        changelog: releasePayload.release_notes
          .split("\n")
          .map((s) => s.trim())
          .filter(Boolean),
      };
      if (releasePayload.is_latest) {
        const prev = [current.latest, ...(current.previousVersions ?? [])].filter(
          (v) => v && v.versionName !== entry.versionName
        );
        fs.writeFileSync(relFile, JSON.stringify({ latest: entry, previousVersions: prev }, null, 2));
      } else {
        const prev = [entry, ...(current.previousVersions ?? []).filter((v: { versionName: string }) => v.versionName !== entry.versionName)];
        fs.writeFileSync(relFile, JSON.stringify({ latest: current.latest, previousVersions: prev }, null, 2));
      }
      return NextResponse.json({ ok: true, release: entry, storage: "local" });
    }

    // Option 2: Verified Supabase Auth admin JWT
    const cookieStore = await cookies();
    const supabase = createClient(cookieStore, {
      secure: isSecureCookieContext(request),
    });

    const { data: userData, error: userErr } = await supabase.auth.getUser();
    if (userErr || !userData.user) {
      return NextResponse.json({ error: "Sign in required." }, { status: 401 });
    }

    const { data: profile } = await supabase
      .from("profiles")
      .select("is_admin")
      .eq("id", userData.user.id)
      .single();

    if (!profile?.is_admin) {
      return NextResponse.json({ error: "Admin privileges required." }, { status: 403 });
    }

    const { data, error } = await supabase.functions.invoke("publish-release", {
      body: { ...releasePayload, mark_latest: releasePayload.is_latest },
    });

    if (error) {
      return NextResponse.json({ error: error.message }, { status: 500 });
    }
    return NextResponse.json({ ok: true, release: data });
  } catch {
    return NextResponse.json({ error: "Publish request failed." }, { status: 500 });
  }
}
