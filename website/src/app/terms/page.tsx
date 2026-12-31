import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Terms & Conditions — MyFit",
};

export default function TermsPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-10 text-slate-200 sm:px-6 sm:py-14 lg:py-16">
      <Link href="/" className="text-sm font-semibold text-fitgreen hover:underline">← Back to Home</Link>
      <h1 className="mt-4 text-2xl font-extrabold text-white sm:text-3xl">Terms & Conditions — MyFit</h1>
      <p className="mt-2 text-xs text-slate-400">Effective Date: December 31, 2026</p>
      <ul className="mt-8 list-disc space-y-4 pl-5 text-sm leading-relaxed text-slate-300">
        <li>MyFit Routine is a fitness logging and timing tool, not medical advice.</li>
        <li>Exact alarm timing can be impacted by Android battery saver modes or OEM background restrictions.</li>
        <li>Always verify APK downloads against the SHA-256 checksum on our official landing page.</li>
        <li>Users must not attempt to access another account&apos;s data or misuse cloud services.</li>
      </ul>
    </main>
  );
}
