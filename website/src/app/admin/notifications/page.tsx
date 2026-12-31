"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { Bell, CheckSquare, Search, Send, ShieldCheck, Square, Users } from "lucide-react";

interface UserRow {
  id: string;
  email: string;
  display_name: string;
  created_at: string;
}

interface NotificationRow {
  id: string;
  title: string;
  message: string;
  category: string;
  target_type: "all" | "selected";
  target_user_ids: string[];
  sent_by_email: string;
  created_at: string;
}

const CATEGORIES = [
  { key: "announcement", label: "Announcement" },
  { key: "feature", label: "New Feature" },
  { key: "bugfix", label: "Bug Fix" },
  { key: "update", label: "App Update" },
  { key: "custom", label: "Custom" },
];

export default function AdminNotificationsPage() {
  const [authChecked, setAuthChecked] = useState(false);
  const [isAdmin, setIsAdmin] = useState(false);

  const [users, setUsers] = useState<UserRow[]>([]);
  const [history, setHistory] = useState<NotificationRow[]>([]);
  const [search, setSearch] = useState("");

  const [targetType, setTargetType] = useState<"all" | "selected">("all");
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());
  const [category, setCategory] = useState("announcement");
  const [title, setTitle] = useState("");
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [status, setStatus] = useState<string | null>(null);

  const loadData = async () => {
    const [uRes, nRes] = await Promise.all([
      fetch("/api/admin/users", { credentials: "same-origin" }),
      fetch("/api/admin/notifications", { credentials: "same-origin" }),
    ]);
    if (uRes.ok) {
      const uData = await uRes.json();
      setUsers(uData.users ?? []);
    }
    if (nRes.ok) {
      const nData = await nRes.json();
      setHistory(nData.notifications ?? []);
    }
  };

  useEffect(() => {
    fetch("/api/auth/me", { credentials: "same-origin" })
      .then((res) => res.json())
      .then((data) => {
        const ok = Boolean(data?.authenticated && data?.isAdmin);
        setIsAdmin(ok);
        setAuthChecked(true);
        if (ok) {
          void loadData();
        }
      })
      .catch(() => setAuthChecked(true));
  }, []);

  const filteredUsers = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return users;
    return users.filter(
      (u) =>
        u.email.toLowerCase().includes(q) ||
        u.display_name.toLowerCase().includes(q)
    );
  }, [users, search]);

  const toggleUser = (id: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    setSending(true);
    setStatus("Sending notification...");
    try {
      const res = await fetch("/api/admin/notifications", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "same-origin",
        body: JSON.stringify({
          title: title.trim(),
          message: message.trim(),
          category,
          target_type: targetType,
          target_user_ids: targetType === "selected" ? Array.from(selectedIds) : [],
        }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        setStatus(`Error: ${data.error ?? res.status}`);
      } else {
        setStatus(
          targetType === "all"
            ? "Notification sent to ALL users!"
            : `Notification sent to ${selectedIds.size} selected user(s)!`
        );
        setTitle("");
        setMessage("");
        setSelectedIds(new Set());
        await loadData();
      }
    } catch {
      setStatus("Network error while sending notification.");
    } finally {
      setSending(false);
    }
  };

  if (!authChecked) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-12 text-center text-sm text-slate-400">
        Verifying admin session...
      </main>
    );
  }

  if (!isAdmin) {
    return (
      <main className="mx-auto max-w-xl px-4 py-14 text-slate-200">
        <div className="rounded-2xl border border-white/10 bg-surface p-6 text-center">
          <Bell className="mx-auto h-10 w-10 text-fitorange" />
          <h1 className="mt-3 text-xl font-extrabold text-white">Admin Sign In Required</h1>
          <p className="mt-2 text-sm text-slate-400">
            Sign in through the hidden admin console before sending user notifications.
          </p>
          <Link
            href="/admin"
            className="mt-5 inline-flex rounded-xl bg-fitgreen px-5 py-2.5 text-sm font-bold text-black hover:bg-green-400"
          >
            Go to /admin Sign In
          </Link>
        </div>
      </main>
    );
  }

  return (
    <main className="mx-auto max-w-4xl px-4 py-10 text-slate-200 sm:px-6 sm:py-12">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link href="/admin" className="text-sm font-semibold text-fitgreen hover:underline">
          ← Back to Release Admin
        </Link>
        <span className="inline-flex items-center gap-1.5 rounded-full border border-fitgreen/30 bg-fitgreen/10 px-3 py-1 text-[11px] font-bold text-fitgreen">
          <ShieldCheck className="h-3.5 w-3.5" />
          Server-Side Verified
        </span>
      </div>

      <div className="mt-4 flex items-center gap-3">
        <Bell className="h-7 w-7 text-fitorange" />
        <div>
          <h1 className="text-2xl font-extrabold text-white sm:text-3xl">Send User Notifications</h1>
          <p className="text-xs text-slate-400 sm:text-sm">
            Broadcast announcements to all users at once, or target selected accounts with a custom message.
          </p>
        </div>
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-5">
        {/* Composer Form */}
        <form
          onSubmit={handleSend}
          className="space-y-4 rounded-2xl border border-white/10 bg-surface p-5 lg:col-span-3"
        >
          {/* Target Audience Toggle */}
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">Recipients</p>
            <div className="mt-2 grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setTargetType("all")}
                className={`flex min-h-[44px] items-center justify-center gap-2 rounded-xl border text-sm font-bold transition ${
                  targetType === "all"
                    ? "border-fitgreen bg-fitgreen text-black"
                    : "border-white/10 bg-charcoal text-slate-300 hover:border-white/25"
                }`}
              >
                <Users className="h-4 w-4" />
                All Users
              </button>
              <button
                type="button"
                onClick={() => setTargetType("selected")}
                className={`flex min-h-[44px] items-center justify-center gap-2 rounded-xl border text-sm font-bold transition ${
                  targetType === "selected"
                    ? "border-fitorange bg-fitorange text-black"
                    : "border-white/10 bg-charcoal text-slate-300 hover:border-white/25"
                }`}
              >
                <CheckSquare className="h-4 w-4" />
                Selected ({selectedIds.size})
              </button>
            </div>
          </div>

          {/* Searchable User Checklist when Selected */}
          {targetType === "selected" && (
            <div className="rounded-xl border border-white/10 bg-charcoal p-3">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-500" />
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search user by name or email..."
                  className="w-full rounded-lg border border-white/10 bg-obsidian py-2 pl-9 pr-3 text-xs text-white outline-none focus:border-fitorange"
                />
              </div>
              <div className="mt-2 flex items-center justify-between text-[11px] text-slate-400">
                <span>{filteredUsers.length} account(s)</span>
                <div className="flex gap-3">
                  <button
                    type="button"
                    onClick={() => setSelectedIds(new Set(filteredUsers.map((u) => u.id)))}
                    className="font-semibold text-fitgreen hover:underline"
                  >
                    Select All
                  </button>
                  <button
                    type="button"
                    onClick={() => setSelectedIds(new Set())}
                    className="font-semibold text-slate-400 hover:underline"
                  >
                    Clear
                  </button>
                </div>
              </div>
              <ul className="mt-2 max-h-44 space-y-1 overflow-y-auto pr-1">
                {filteredUsers.length === 0 ? (
                  <li className="py-3 text-center text-xs text-slate-500">No registered users found.</li>
                ) : (
                  filteredUsers.map((u) => {
                    const checked = selectedIds.has(u.id);
                    return (
                      <li key={u.id}>
                        <button
                          type="button"
                          onClick={() => toggleUser(u.id)}
                          className={`flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-left text-xs transition ${
                            checked ? "bg-fitorange/15 text-white" : "hover:bg-white/5 text-slate-300"
                          }`}
                        >
                          {checked ? (
                            <CheckSquare className="h-4 w-4 shrink-0 text-fitorange" />
                          ) : (
                            <Square className="h-4 w-4 shrink-0 text-slate-500" />
                          )}
                          <div className="min-w-0 flex-1">
                            <p className="truncate font-semibold">{u.display_name}</p>
                            <p className="truncate text-[11px] text-slate-400">{u.email}</p>
                          </div>
                        </button>
                      </li>
                    );
                  })
                )}
              </ul>
            </div>
          )}

          {/* Category Selector */}
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">Category</p>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {CATEGORIES.map((c) => (
                <button
                  key={c.key}
                  type="button"
                  onClick={() => setCategory(c.key)}
                  className={`rounded-full px-3 py-1 text-xs font-bold transition ${
                    category === c.key
                      ? "bg-fitgreen text-black"
                      : "bg-charcoal text-slate-300 hover:bg-white/10"
                  }`}
                >
                  {c.label}
                </button>
              ))}
            </div>
          </div>

          <label className="block text-xs font-semibold text-slate-300">
            Notification Title
            <input
              required
              maxLength={100}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. New Exercises & Radial Alarm Picker!"
              className="mt-1 min-h-[44px] w-full rounded-xl border border-white/10 bg-charcoal px-3 py-2 text-sm text-white outline-none focus:border-fitgreen"
            />
          </label>

          <label className="block text-xs font-semibold text-slate-300">
            Custom Message
            <textarea
              required
              rows={4}
              maxLength={1000}
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="Write your custom message for users..."
              className="mt-1 w-full rounded-xl border border-white/10 bg-charcoal px-3 py-2 text-sm text-white outline-none focus:border-fitgreen"
            />
          </label>

          <button
            type="submit"
            disabled={sending || (targetType === "selected" && selectedIds.size === 0)}
            className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl bg-fitgreen px-5 py-3 text-sm font-extrabold text-black transition hover:bg-green-400 disabled:opacity-40"
          >
            <Send className="h-4 w-4" />
            {sending
              ? "Sending..."
              : targetType === "all"
                ? "Send to All Users"
                : `Send to ${selectedIds.size} Selected User(s)`}
          </button>

          {status && (
            <p className="rounded-xl bg-charcoal p-3 text-xs font-semibold text-fitorange">
              {status}
            </p>
          )}
        </form>

        {/* Live Preview & Sent History */}
        <div className="space-y-5 lg:col-span-2">
          <div className="rounded-2xl border border-fitgreen/30 bg-charcoal p-4">
            <p className="text-[10px] font-bold uppercase tracking-widest text-fitgreen">
              Live Phone Preview
            </p>
            <div className="mt-3 rounded-2xl border border-white/10 bg-obsidian p-3.5 shadow-lg">
              <div className="flex items-center justify-between text-[10px] text-slate-400">
                <span className="font-bold text-fitgreen">MyFit • {category.toUpperCase()}</span>
                <span>now</span>
              </div>
              <p className="mt-1 text-sm font-bold text-white">
                {title.trim() || "Your notification title"}
              </p>
              <p className="mt-0.5 text-xs leading-relaxed text-slate-300">
                {message.trim() || "Your custom message appears here in the user's bell center and phone notification."}
              </p>
            </div>
          </div>

          <div className="rounded-2xl border border-white/10 bg-surface p-4">
            <p className="text-xs font-bold uppercase tracking-wider text-fitorange">
              Recent Sent ({history.length})
            </p>
            <ul className="mt-3 max-h-80 space-y-2.5 overflow-y-auto pr-1">
              {history.length === 0 ? (
                <li className="text-xs text-slate-500">No messages sent yet.</li>
              ) : (
                history.map((n) => (
                  <li key={n.id} className="rounded-xl border border-white/10 bg-charcoal p-3">
                    <div className="flex items-center justify-between gap-2 text-[10px]">
                      <span className="font-bold uppercase text-fitgreen">{n.category}</span>
                      <span className="text-slate-400">
                        {n.target_type === "all"
                          ? "All Users"
                          : `${n.target_user_ids?.length ?? 0} User(s)`}
                      </span>
                    </div>
                    <p className="mt-1 text-xs font-bold text-white">{n.title}</p>
                    <p className="mt-0.5 text-xs text-slate-300">{n.message}</p>
                    <p className="mt-1.5 text-[10px] text-slate-500">
                      {new Date(n.created_at).toLocaleString()}
                    </p>
                  </li>
                ))
              )}
            </ul>
          </div>
        </div>
      </div>
    </main>
  );
}
