import Link from "next/link";
import fs from "fs";
import path from "path";
import { AnimatedMobileNav, AnimatedTopNav } from "@/components/AnimatedNav";
import {
  AlarmClock,
  CheckCircle2,
  Download,
  Dumbbell,
  ShieldCheck,
  Smartphone,
  Timer,
  TrendingUp,
  Volume2,
  WifiOff,
} from "lucide-react";

export const dynamic = "force-dynamic";

interface ReleaseInfo {
  versionName: string;
  versionCode: number;
  releaseDate: string;
  fileSizeLabel: string;
  fileSizeBytes: number;
  sha256: string;
  downloadUrl: string;
  minAndroid: string;
  changelog: string[];
}

interface ReleasesData {
  latest: ReleaseInfo;
  previousVersions: ReleaseInfo[];
}

interface SupabaseReleaseRow {
  version_name: string;
  version_code: number;
  download_url: string;
  sha256_checksum: string;
  file_size_bytes: number | string;
  release_notes?: string | null;
  is_latest?: boolean | null;
  published_at?: string | null;
}

function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return "—";
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function getLocalReleases(): ReleasesData {
  const file = path.join(process.cwd(), "public", "releases.json");
  const raw = fs.readFileSync(file, "utf-8");
  return JSON.parse(raw) as ReleasesData;
}

async function getReleases(): Promise<ReleasesData> {
  const fallback = getLocalReleases();
  const url = process.env.SUPABASE_URL;
  const key = process.env.SUPABASE_PUBLISHABLE_KEY ?? process.env.SUPABASE_ANON_KEY;
  if (!url || !key) return fallback;

  try {
    const res = await fetch(
      `${url.replace(/\/$/, "")}/rest/v1/app_releases?select=version_name,version_code,download_url,sha256_checksum,file_size_bytes,release_notes,is_latest,published_at&order=version_code.desc`,
      {
        headers: { apikey: key },
        cache: "no-store",
        signal: AbortSignal.timeout(2000),
      }
    );
    if (!res.ok) return fallback;
    const data = (await res.json()) as SupabaseReleaseRow[];
    if (!Array.isArray(data) || data.length === 0) return fallback;

    const mapped: ReleaseInfo[] = data.map((row) => ({
      versionName: row.version_name,
      versionCode: row.version_code,
      releaseDate: row.published_at ? String(row.published_at).slice(0, 10) : fallback.latest.releaseDate,
      fileSizeLabel: formatBytes(Number(row.file_size_bytes)),
      fileSizeBytes: Number(row.file_size_bytes) || 0,
      sha256: row.sha256_checksum,
      downloadUrl: row.download_url,
      minAndroid: "Android 8.0 (API 26)+",
      changelog: row.release_notes
        ? String(row.release_notes).split("\n").map((s) => s.trim()).filter(Boolean)
        : fallback.latest.changelog,
    }));

    const latestIdx = Math.max(0, data.findIndex((r) => r.is_latest));
    const latest = mapped[latestIdx];
    const previousVersions = mapped.filter((_, idx) => idx !== latestIdx);
    return { latest, previousVersions };
  } catch {
    return fallback;
  }
}

const features = [
  {
    icon: Dumbbell,
    title: "379+ Exercise Library & 6-Day Split",
    desc: "Push A/B, Pull A/B, Legs A/B & Rest Day — edit plans, create custom exercises, reset to default anytime & browse 10 duplicate-free muscle tabs.",
    accent: "text-fitgreen",
  },
  {
    icon: Timer,
    title: "Pro Boxing Round Timer",
    desc: "Beginner, Standard, Advanced & Custom presets with bell start/end, 10s warning clapper, pinned live banner & screen-off accuracy.",
    accent: "text-fitorange",
  },
  {
    icon: AlarmClock,
    title: "Radial Arc Workout Alarms",
    desc: "Spin-wheel dual-ring hour/minute picker with haptics, multi-day repeat, custom sounds, snooze/dismiss & reboot recovery.",
    accent: "text-fitgreen",
  },
  {
    icon: Volume2,
    title: "Updates & Admin Notifications",
    desc: "Built-in bell notification center for new features, bug fixes, custom announcements & one-tap APK update alerts.",
    accent: "text-fitorange",
  },
  {
    icon: TrendingUp,
    title: "Gender-Aware BMI & Progress",
    desc: "Weight (kg/lbs), height (cm/ft-in), Male/Female BMI verdict, estimated body fat %, charts, streaks & PR tracking.",
    accent: "text-fitgreen",
  },
  {
    icon: WifiOff,
    title: "Offline-First & Private Accounts",
    desc: "Fast local Room database, bcrypt-hashed accounts, strict per-user data isolation & seamless progress tracking offline.",
    accent: "text-fitorange",
  },
];

const faqs = [
  {
    q: "Is MyFit free to download and use?",
    a: "Yes. Every core workout, timer, boxing bell, alarm, exercise library, and progress feature works free and offline.",
  },
  {
    q: "Do I need an account?",
    a: "Yes. MyFit asks you to sign in or create an account on first launch so all your workouts, sets, weights, PRs, and alarms are saved privately and kept isolated per user.",
  },
  {
    q: "Will alarms still ring after restarting my phone?",
    a: "Yes, enabled alarms are automatically rescheduled on device boot and time/timezone changes. On Android 12+, allow Exact Alarms and disable aggressive battery optimization for best reliability.",
  },
  {
    q: "How do I verify the APK is authentic?",
    a: "Compare the SHA-256 checksum shown at the top of this page with the output of sha256sum (Linux/macOS) or Get-FileHash -Algorithm SHA256 (Windows PowerShell).",
  },
];

export default async function HomePage() {
  const { latest, previousVersions } = await getReleases();

  return (
    <div className="min-h-screen bg-obsidian text-slate-100">
      {/* Header — Phone-first compact bar + scrollable pill nav */}
      <header className="sticky top-0 z-40 border-b border-white/10 bg-obsidian/90 backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-3 px-4 py-3 sm:px-6 sm:py-4">
          <Link href="/" className="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <img
              src="/logo.png"
              alt="MyFit Logo"
              className="h-9 w-9 shrink-0 rounded-xl sm:h-10 sm:w-10"
            />
            <div className="min-w-0">
              <p className="truncate text-sm font-extrabold tracking-tight text-white sm:text-base">
                MyFit
              </p>
              <p className="truncate text-[10px] font-semibold uppercase tracking-widest text-fitgreen sm:text-[11px]">
                v{latest.versionName} • Android
              </p>
            </div>
          </Link>

          <AnimatedTopNav />
        </div>

        {/* Phone & Tablet horizontal scrollable animated pill nav bar */}
        <AnimatedMobileNav />
      </header>

      <main>
        {/* Hero — Phone-first single column → Laptop 2-column */}
        <section className="relative overflow-hidden border-b border-white/5">
          <div className="mx-auto grid max-w-6xl items-center gap-8 px-4 py-10 sm:gap-10 sm:px-6 sm:py-14 lg:grid-cols-2 lg:gap-12 lg:py-20">
            <div>
              <span className="inline-flex items-center gap-2 rounded-full border border-fitgreen/30 bg-fitgreen/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-fitgreen sm:text-xs">
                Signed Release • {latest.minAndroid}
              </span>
              <h1 className="mt-4 text-3xl font-extrabold leading-[1.12] tracking-tight text-white sm:mt-5 sm:text-4xl lg:text-5xl">
                Train Smarter.{" "}
                <span className="text-fitgreen">Build Muscle.</span>{" "}
                <span className="text-fitorange">Never Miss a Round.</span>
              </h1>
              <p className="mt-4 max-w-xl text-sm leading-relaxed text-slate-300 sm:mt-5 sm:text-base">
                MyFit is an offline-first Android fitness app combining a customizable
                6-day muscle-building split, smart workout alarms, rest timers, a
                professional boxing round timer with bell alerts, and progress analytics.
              </p>

              {/* Phone-first full-width CTA → Tablet/Laptop inline */}
              <div className="mt-6 flex flex-col gap-3 sm:mt-8 sm:flex-row sm:flex-wrap sm:items-center sm:gap-4">
                <a
                  href={latest.downloadUrl}
                  download={`myfit-v${latest.versionName}.apk`}
                  className="inline-flex min-h-[52px] w-full items-center justify-center gap-2.5 whitespace-nowrap rounded-2xl bg-fitgreen px-6 py-3.5 text-sm font-extrabold text-black shadow-lg shadow-fitgreen/20 transition hover:bg-green-400 active:scale-[0.99] sm:w-auto sm:px-7 sm:py-4 sm:text-base"
                >
                  <Download className="h-5 w-5 shrink-0" />
                  Download APK v{latest.versionName}
                </a>
                <div className="flex items-center justify-between text-xs text-slate-400 sm:block sm:text-left">
                  <p className="font-semibold text-slate-200">App Size: {latest.fileSizeLabel}</p>
                  <p>Released: {latest.releaseDate}</p>
                </div>
              </div>

              <div className="mt-5 rounded-xl border border-white/10 bg-charcoal p-3.5 sm:mt-6 sm:p-4">
                <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400 sm:text-xs">
                  SHA-256 Verification Checksum
                </p>
                <code className="mt-1 block break-all font-mono text-[11px] leading-relaxed text-fitgreen sm:text-xs">
                  {latest.sha256}
                </code>
              </div>
            </div>

            {/* App UI Preview Cards — Phone stacked → Tablet/Laptop 2-col */}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 sm:gap-5">
              <div className="rounded-2xl border border-fitgreen/30 bg-gradient-to-br from-[#0e2a1a] via-surface to-charcoal p-5 shadow-2xl sm:rounded-3xl sm:p-6">
                <p className="text-[11px] font-bold uppercase tracking-wider text-fitgreen sm:text-xs">
                  Thursday • Today
                </p>
                <h2 className="mt-1.5 text-2xl font-extrabold text-white">Push B</h2>
                <p className="text-xs text-slate-400">Upper Chest, Delts & Triceps</p>
                <ul className="mt-4 space-y-2 text-xs text-slate-200">
                  <li className="flex items-center justify-between gap-2"><span>Incline Bench Press</span><span className="shrink-0 text-fitgreen">2 × 10</span></li>
                  <li className="flex items-center justify-between gap-2"><span>DB Flat Bench Press</span><span className="shrink-0 text-fitgreen">2 × 10</span></li>
                  <li className="flex items-center justify-between gap-2"><span>Wide-Grip Push-ups</span><span className="shrink-0 text-fitgreen">2 × 8–12</span></li>
                  <li className="flex items-center justify-between gap-2"><span>DB Arnold Press</span><span className="shrink-0 text-fitgreen">2 × 10</span></li>
                  <li className="flex items-center justify-between gap-2"><span>DB Front Raises</span><span className="shrink-0 text-fitgreen">2 × 12</span></li>
                  <li className="flex items-center justify-between gap-2"><span>Close-Grip Push-ups</span><span className="shrink-0 text-fitgreen">2 × 8</span></li>
                </ul>
              </div>

              <div className="flex flex-col justify-between rounded-2xl border border-fitorange/30 bg-gradient-to-br from-[#2b1507] via-surface to-charcoal p-5 shadow-2xl sm:rounded-3xl sm:p-6">
                <div>
                  <p className="text-[11px] font-bold uppercase tracking-wider text-fitorange sm:text-xs">
                    Boxing Timer
                  </p>
                  <p className="mt-1 text-xs text-slate-400">Standard • Round 2 of 3</p>
                </div>
                <div className="mx-auto my-5 flex h-36 w-36 flex-col items-center justify-center rounded-full border-[7px] border-fitgreen/80 bg-black/30 sm:my-6 sm:h-44 sm:w-44 sm:border-8">
                  <span className="text-[10px] font-bold uppercase tracking-widest text-fitgreen sm:text-xs">
                    ROUND
                  </span>
                  <span className="mt-1 font-mono text-3xl font-black text-white sm:text-4xl">
                    02:45
                  </span>
                </div>
                <div className="flex justify-between text-xs text-slate-300">
                  <span>Bell Alerts: ON</span>
                  <span>10s Warning</span>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Features — 1 col phone → 2 col tab → 3 col laptop */}
        <section id="features" className="mx-auto max-w-6xl scroll-mt-24 px-4 py-12 sm:px-6 sm:py-16 lg:py-20">
          <h2 className="text-2xl font-extrabold text-white sm:text-3xl">
            Everything You Need to Train Consistently
          </h2>
          <p className="mt-2 text-sm text-slate-400 sm:text-base">
            Built natively in Kotlin, Jetpack Compose & Material 3 for smooth 60fps performance.
          </p>
          <div className="mt-7 grid grid-cols-1 gap-4 sm:mt-10 sm:grid-cols-2 sm:gap-5 lg:grid-cols-3 lg:gap-6">
            {features.map((f) => {
              const Icon = f.icon;
              return (
                <div
                  key={f.title}
                  className="rounded-2xl border border-white/10 bg-surface p-5 transition hover:border-fitgreen/40 sm:p-6"
                >
                  <Icon className={`h-7 w-7 sm:h-8 sm:w-8 ${f.accent}`} />
                  <h3 className="mt-3.5 text-base font-bold text-white sm:mt-4 sm:text-lg">
                    {f.title}
                  </h3>
                  <p className="mt-1.5 text-sm leading-relaxed text-slate-400 sm:mt-2">
                    {f.desc}
                  </p>
                </div>
              );
            })}
          </div>
        </section>

        {/* Install Guide — 1 col phone → 2 col tab → 4 col laptop */}
        <section id="install" className="scroll-mt-24 border-y border-white/5 bg-charcoal">
          <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 sm:py-16 lg:py-20">
            <div className="flex items-center gap-2.5 sm:gap-3">
              <Smartphone className="h-6 w-6 shrink-0 text-fitgreen sm:h-7 sm:w-7" />
              <h2 className="text-2xl font-extrabold text-white sm:text-3xl">
                Android Installation Guide
              </h2>
            </div>
            <ol className="mt-6 grid grid-cols-1 gap-4 sm:mt-8 sm:grid-cols-2 sm:gap-5 lg:grid-cols-4 lg:gap-6">
              {[
                ["1. Download APK", "Tap the Download APK button above to save the signed release file."],
                ["2. Verify Checksum", "Optional: confirm the file's SHA-256 hash matches the checksum printed above."],
                ["3. Allow Unknown Apps", "Open the APK and enable 'Install from this source' when prompted by Android."],
                ["4. Allow Alarms", "Grant Notifications and Exact Alarms inside the app for reliable daily reminders."],
              ].map(([title, body]) => (
                <li key={title} className="rounded-2xl border border-white/10 bg-surface p-5">
                  <h3 className="text-sm font-bold text-fitgreen sm:text-base">{title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-300">{body}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        {/* Changelog & Previous Versions — 1 col phone → 2 col laptop */}
        <section id="changelog" className="mx-auto max-w-6xl scroll-mt-24 px-4 py-12 sm:px-6 sm:py-16 lg:py-20">
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-2 lg:gap-10">
            <div>
              <h2 className="text-xl font-extrabold text-white sm:text-2xl">
                Changelog — v{latest.versionName}
              </h2>
              <p className="mt-1 text-xs text-slate-400 sm:text-sm">
                Released {latest.releaseDate}
              </p>
              <ul className="mt-5 space-y-3 sm:mt-6">
                {latest.changelog.map((item) => (
                  <li key={item} className="flex items-start gap-2.5 text-sm leading-relaxed text-slate-200 sm:gap-3">
                    <CheckCircle2 className="mt-1 h-4 w-4 shrink-0 text-fitgreen" />
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="self-start rounded-2xl border border-white/10 bg-surface p-5 sm:p-6">
              <h3 className="flex items-center gap-2 text-base font-bold text-white sm:text-lg">
                <ShieldCheck className="h-5 w-5 shrink-0 text-fitorange" />
                Previous Versions
              </h3>
              {previousVersions.length === 0 ? (
                <p className="mt-3 text-sm leading-relaxed text-slate-400 sm:mt-4">
                  v{latest.versionName} is the initial public release. Future archived versions will appear here automatically.
                </p>
              ) : (
                <ul className="mt-4 divide-y divide-white/10 text-sm">
                  {previousVersions.map((v) => (
                    <li key={v.versionName} className="flex items-center justify-between gap-3 py-3">
                      <div className="min-w-0">
                        <p className="truncate font-semibold text-white">v{v.versionName}</p>
                        <p className="text-xs text-slate-400">{v.releaseDate} • {v.fileSizeLabel}</p>
                      </div>
                      <a
                        href={v.downloadUrl}
                        download={`myfit-v${v.versionName}.apk`}
                        className="shrink-0 font-semibold text-fitgreen hover:underline"
                      >
                        Download
                      </a>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        </section>

        {/* FAQ */}
        <section id="faq" className="scroll-mt-24 border-t border-white/5 bg-charcoal">
          <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 sm:py-16 lg:py-20">
            <h2 className="text-2xl font-extrabold text-white sm:text-3xl">
              Frequently Asked Questions
            </h2>
            <div className="mt-6 space-y-3.5 sm:mt-8 sm:space-y-4">
              {faqs.map((f) => (
                <div key={f.q} className="rounded-2xl border border-white/10 bg-surface p-4 sm:p-5">
                  <h3 className="text-sm font-bold text-white sm:text-base">{f.q}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-300">{f.a}</p>
                </div>
              ))}
            </div>
          </div>
        </section>
      </main>

      {/* Footer — Phone centered stacked → Tablet/Laptop row */}
      <footer className="border-t border-white/10 bg-obsidian py-8 text-xs text-slate-400 sm:py-10 sm:text-sm">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-4 text-center sm:flex-row sm:px-6 sm:text-left">
          <p>
            © {new Date().getFullYear()} MyFit. Contact:{" "}
            <a href="mailto:support@myfitroutine.app" className="text-fitgreen hover:underline">
              support@myfitroutine.app
            </a>
          </p>
          <div className="flex flex-wrap items-center justify-center gap-5 sm:gap-6">
            <Link href="/privacy" className="hover:text-white">Privacy Policy</Link>
            <Link href="/terms" className="hover:text-white">Terms</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
