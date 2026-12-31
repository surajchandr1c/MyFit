"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Bell, Eye, EyeOff, Lock, LogOut, ShieldCheck, UploadCloud } from "lucide-react";

export default function AdminReleasePage() {
  const [userEmail, setUserEmail] = useState<string | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  const [versionName, setVersionName] = useState("1.0.1");
  const [versionCode, setVersionCode] = useState("2");
  const [downloadUrl, setDownloadUrl] = useState("");
  const [sha256, setSha256] = useState("");
  const [fileSizeBytes, setFileSizeBytes] = useState("");
  const [notes, setNotes] = useState("");
  const [markLatest, setMarkLatest] = useState(true);
  const [status, setStatus] = useState<string | null>(null);

  useEffect(() => {
    fetch("/api/auth/me", { credentials: "same-origin" })
      .then((res) => res.json())
      .then((data) => {
        if (data?.authenticated) {
          setUserEmail(data.email ?? null);
          setIsAdmin(Boolean(data.isAdmin));
        }
      })
      .catch(() => {});
  }, []);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setStatus("Signing in securely on server...");
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "same-origin",
        body: JSON.stringify({ email: email.trim(), password }),
      });
      const data = await res.json().catch(() => ({}));
      setPassword(""); // Clear plaintext password from memory immediately
      if (!res.ok) {
        setStatus(`Login failed: ${data.error ?? res.status}`);
      } else {
        setUserEmail(data.email ?? null);
        setIsAdmin(Boolean(data.isAdmin));
        setStatus("Signed in via HttpOnly server session.");
      }
    } catch {
      setPassword("");
      setStatus("Network error while signing in. Please try again.");
    }
  };

  const handleLogout = async () => {
    await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }).catch(() => {});
    setUserEmail(null);
    setIsAdmin(false);
    setStatus("Signed out.");
  };

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    setStatus("Publishing release via server...");
    try {
      const res = await fetch("/api/admin/publish", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "same-origin",
        body: JSON.stringify({
          version_name: versionName.trim(),
          version_code: Number(versionCode),
          download_url: downloadUrl.trim(),
          sha256_checksum: sha256.trim(),
          file_size_bytes: Number(fileSizeBytes || 0),
          release_notes: notes.trim(),
          mark_latest: markLatest,
        }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        setStatus(`Error: ${data.error ?? res.status}`);
      } else {
        setStatus(`Published v${versionName} successfully.`);
        setDownloadUrl("");
        setSha256("");
        setFileSizeBytes("");
        setNotes("");
      }
    } catch {
      setStatus("Network error while publishing release.");
    }
  };

  return (
    <main className="mx-auto max-w-2xl px-4 py-10 text-slate-200 sm:px-6 sm:py-14 lg:py-16">
      <Link href="/" className="text-sm font-semibold text-fitgreen hover:underline">
        ← Back to Download Page
      </Link>
      <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-start gap-2.5 sm:items-center sm:gap-3">
          <Lock className="mt-0.5 h-6 w-6 shrink-0 text-fitorange sm:mt-0 sm:h-7 sm:w-7" />
          <h1 className="text-2xl font-extrabold text-white sm:text-3xl">Release Management Admin</h1>
        </div>
        {userEmail && (
          <button
            onClick={handleLogout}
            className="inline-flex min-h-[40px] w-fit items-center gap-1.5 rounded-lg border border-white/10 px-3 py-1.5 text-xs text-slate-300 hover:bg-surface"
          >
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </button>
        )}
      </div>

      <p className="mt-3 flex items-center gap-2 rounded-xl border border-fitgreen/25 bg-fitgreen/10 px-4 py-2.5 text-xs text-fitgreen">
        <ShieldCheck className="h-4 w-4 shrink-0" />
        All API keys, tokens, bcrypt password verification, and admin checks run strictly server-side using HttpOnly cookies.
      </p>

      {!userEmail ? (
        <form onSubmit={handleLogin} className="mt-8 space-y-4 rounded-2xl border border-white/10 bg-surface p-6">
          <h2 className="text-lg font-bold text-white">Admin Sign In</h2>
          <label className="block text-xs font-semibold text-slate-300">
            Admin Email
            <input
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-1 min-h-[44px] w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white outline-none transition focus:border-fitgreen"
            />
          </label>
          <label className="block text-xs font-semibold text-slate-300">
            Password
            <div className="relative mt-1">
              <input
                type={showPassword ? "text" : "password"}
                required
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="min-h-[44px] w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 pr-11 text-sm text-white outline-none transition focus:border-fitgreen"
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? "Hide password" : "Show password"}
                className="absolute right-1.5 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-md text-slate-400 transition hover:bg-white/5 hover:text-white"
              >
                {showPassword ? (
                  <EyeOff className="h-4 w-4" />
                ) : (
                  <Eye className="h-4 w-4" />
                )}
              </button>
            </div>
          </label>
          <button
            type="submit"
            className="w-full rounded-xl bg-fitgreen px-5 py-3 text-sm font-bold text-black hover:bg-green-400"
          >
            Sign In
          </button>
          {status && <p className="rounded-lg bg-charcoal p-3 text-xs text-fitorange">{status}</p>}
        </form>
      ) : (
        <div className="mt-8 space-y-5">
          <Link
            href="/admin/notifications"
            className="flex items-center justify-between gap-3 rounded-2xl border border-fitorange/35 bg-fitorange/10 p-4 transition hover:bg-fitorange/15"
          >
            <div className="flex items-center gap-3">
              <Bell className="h-6 w-6 shrink-0 text-fitorange" />
              <div>
                <p className="text-sm font-extrabold text-white">Send User Notifications</p>
                <p className="text-xs text-slate-300">
                  Broadcast custom messages to all users or selected accounts
                </p>
              </div>
            </div>
            <span className="shrink-0 text-xs font-bold text-fitorange">Open →</span>
          </Link>

        <form onSubmit={handlePublish} className="space-y-4 rounded-2xl border border-white/10 bg-surface p-6">
          <p className="text-xs text-fitgreen">
            Signed in as: {userEmail} {isAdmin ? "• Admin Verified" : "• Read-only (Admin role required to publish)"}
          </p>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block text-xs font-semibold text-slate-300">
              Version Name
              <input value={versionName} onChange={(e) => setVersionName(e.target.value)} className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
            </label>
            <label className="block text-xs font-semibold text-slate-300">
              Version Code
              <input value={versionCode} onChange={(e) => setVersionCode(e.target.value)} className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
            </label>
          </div>
          <label className="block text-xs font-semibold text-slate-300">
            HTTPS APK Download URL
            <input value={downloadUrl} onChange={(e) => setDownloadUrl(e.target.value)} placeholder="https://.../myfit-v1.0.1.apk" className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
          </label>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block text-xs font-semibold text-slate-300">
              SHA-256 Checksum
              <input value={sha256} onChange={(e) => setSha256(e.target.value)} className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
            </label>
            <label className="block text-xs font-semibold text-slate-300">
              File Size (bytes)
              <input value={fileSizeBytes} onChange={(e) => setFileSizeBytes(e.target.value)} className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
            </label>
          </div>
          <label className="block text-xs font-semibold text-slate-300">
            Release Notes (one line per bullet)
            <textarea rows={3} value={notes} onChange={(e) => setNotes(e.target.value)} className="mt-1 w-full rounded-lg border border-white/10 bg-charcoal px-3 py-2 text-sm text-white" />
          </label>
          <label className="flex items-center gap-2 text-sm text-slate-300">
            <input type="checkbox" checked={markLatest} onChange={(e) => setMarkLatest(e.target.checked)} />
            Mark as latest public release
          </label>
          <button
            type="submit"
            disabled={!isAdmin}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-fitgreen px-5 py-3 text-sm font-bold text-black hover:bg-green-400 disabled:opacity-40"
          >
            <UploadCloud className="h-4 w-4" />
            Publish Release
          </button>
          {status && <p className="rounded-lg bg-charcoal p-3 text-xs text-fitorange">{status}</p>}
        </form>
        </div>
      )}
    </main>
  );
}
