import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Privacy Policy — MyFit",
};

export default function PrivacyPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-10 text-slate-200 sm:px-6 sm:py-14 lg:py-16">
      <Link href="/" className="text-sm font-semibold text-fitgreen hover:underline">← Back to Home</Link>
      <h1 className="mt-4 text-2xl font-extrabold text-white sm:text-3xl">Privacy Policy — MyFit</h1>
      <p className="mt-2 text-xs text-slate-400">Effective Date: December 31, 2026</p>
      <div className="mt-8 space-y-6 text-sm leading-relaxed text-slate-300">
        <section>
          <h2 className="text-lg font-bold text-white">1. Offline-First Storage & Account Privacy</h2>
          <p className="mt-2">
            Users sign in or create an account on first launch so workouts, exercise logs, weights, body weight records, alarm schedules, and timer preferences stay saved privately per user. Passwords are hashed using bcrypt (never stored in plaintext).
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-white">2. Optional Cloud Sync & Security</h2>
          <p className="mt-2">
            When Cloud Sync is enabled, your profile and training records are transmitted over HTTPS and protected with PostgreSQL Row Level Security (RLS) so no other user can read or write your data. All website authentication and admin calls run strictly server-side with HttpOnly cookies.
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-white">3. Data & Account Deletion</h2>
          <p className="mt-2">
            Delete your account and all stored records anytime inside the app via <strong>Profile → Delete Account & All Data</strong>, or contact{" "}
            <a href="mailto:support@myfitroutine.app" className="font-semibold text-fitgreen hover:underline">
              support@myfitroutine.app
            </a>.
          </p>
        </section>
      </div>
    </main>
  );
}
