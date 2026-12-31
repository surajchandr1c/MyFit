import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "MyFit — Android Fitness & Boxing Timer App",
  description:
    "Download MyFit for Android. Track your 6-day muscle-building split, smart workout alarms, rest timers, boxing rounds, and progress offline.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className="dark">
      <body className="flex min-h-screen flex-col antialiased selection:bg-fitgreen/30 selection:text-white">
        <div className="flex-1">{children}</div>
        <div className="border-t border-white/5 bg-obsidian py-3 text-center text-[11px] font-semibold tracking-[0.2em] text-slate-500">
          chandr1c
        </div>
      </body>
    </html>
  );
}
