import fs from "fs";
import path from "path";
import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { createClient, isSecureCookieContext } from "@/utils/supabase/server";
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
    };

    // Option 1: Verified server-side bcrypt env admin session
    const envAdmin = await getVerifiedEnvAdminFromCookies();
    if (envAdmin) {
      // If SUPABASE_SERVICE_ROLE_KEY is configured on server, write straight to Supabase DB.
      const supaUrl = process.env.SUPABASE_URL;
      const serviceKey = process.env.SUPABASE_SERVICE_ROLE_KEY;
      if (supaUrl && serviceKey) {
        if (releasePayload.is_latest) {
          await fetch(`${supaUrl.replace(/\/$/, "")}/rest/v1/app_releases?is_latest=eq.true`, {
            method: "PATCH",
            headers: {
              apikey: serviceKey,
              Authorization: `Bearer ${serviceKey}`,
              "Content-Type": "application/json",
            },
            body: JSON.stringify({ is_latest: false }),
          });
        }
        const dbRes = await fetch(`${supaUrl.replace(/\/$/, "")}/rest/v1/app_releases`, {
          method: "POST",
          headers: {
            apikey: serviceKey,
            Authorization: `Bearer ${serviceKey}`,
            "Content-Type": "application/json",
            Prefer: "resolution=merge-duplicates,return=representation",
          },
          body: JSON.stringify(releasePayload),
        });
        if (dbRes.ok) {
          return NextResponse.json({ ok: true, release: await dbRes.json() });
        }
      }

      // Otherwise update local public/releases.json atomically (self-hosted mode).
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
      return NextResponse.json({ ok: true, release: entry });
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
