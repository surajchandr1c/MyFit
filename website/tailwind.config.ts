import type { Config } from "tailwindcss";

const config: Config = {
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        obsidian: "#0A0C0E",
        charcoal: "#121518",
        surface: "#181C20",
        fitgreen: "#22C55E",
        fitorange: "#F97316",
      },
    },
  },
  plugins: [],
};

export default config;
