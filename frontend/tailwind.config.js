/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        ink: "oklch(0.220 0.020 13.5)",
        muted: "oklch(0.470 0.015 13.5)",
        surface: "oklch(0.970 0.006 13.5)",
        primary: "oklch(0.500 0.185 13.5)",
        accent: "oklch(0.400 0.080 245)",
        sidebar: "oklch(0.180 0.018 13.5)",
      },
      fontFamily: {
        sans: ['"IBM Plex Sans"', "system-ui", "sans-serif"],
        mono: ['"IBM Plex Mono"', "ui-monospace", "monospace"],
      },
    },
  },
  plugins: [],
};
