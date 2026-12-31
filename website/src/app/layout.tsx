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
      <body className="min-h-screen antialiased selection:bg-fitgreen/30 selection:text-white">
        {children}
      </body>
    </html>
  );
}
