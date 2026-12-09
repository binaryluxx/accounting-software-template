// Konfigurasi build CSS. Regenerate setelah mengubah template:
//   npm install && npm run build:css
// Lalu naikkan v= pada link /css/app.css di fragments/head.html.
// Hasil build (static/css/app.css) di-commit agar Docker tidak perlu Node.
/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/main/resources/templates/**/*.html",
    "./src/main/java/**/*.java",
  ],
  // Arbitrary grid tracks (koma di dalam minmax) tidak selalu terambil extractor.
  safelist: [
    "lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto]",
    "sm:grid-cols-[minmax(0,1fr)_auto]",
    "xl:grid-cols-[360px_minmax(0,1fr)]",
    "xl:grid-cols-[minmax(0,1.3fr)_320px]",
    "xl:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)_220px]",
    "xl:grid-cols-[minmax(0,1fr)_320px]",
  ],
  theme: {
    extend: {
      colors: {
        "primary": "#4A2F1B",
        "primary-dim": "#3A2412",
        "primary-container": "#F6E3C4",
        "on-primary": "#FFF9EE",
        "on-primary-container": "#5C3A12",
        "amber-brand": "#E8A33D",
        "amber-ink": "#8A5A0B",
        "surface": "#F7F1E6",
        "surface-container-lowest": "#FFFDF9",
        "surface-container-low": "#FBF6EC",
        "surface-container": "#F3ECDE",
        "surface-container-high": "#EDE4D3",
        "surface-container-highest": "#E6DBC6",
        "on-surface": "#2B1D14",
        "on-surface-variant": "#6B5744",
        "outline": "#8A7663",
        "outline-variant": "#D9CBB4",
        "secondary-container": "#EFE6D6",
        "on-secondary-container": "#4A3A22",
        "tertiary-container": "#E9E7DC",
        "on-tertiary-container": "#4A4634",
        "error": "#9B2C1F",
        "error-container": "#F6D9D2",
        "on-error-container": "#7A2418",
        slate: {
          50: "#FBF8F2", 100: "#F5EFE4", 200: "#EAE0D0", 300: "#D9CBB4", 400: "#7E6A56",
          500: "#6B5744", 600: "#5A4936", 700: "#4A3A2A", 800: "#3A2C1E", 900: "#2B1D14"
        },
        teal: {
          50: "#EAF4EC", 100: "#D8EBDD", 200: "#B6D8C0", 300: "#8FC1A0", 400: "#5FA377",
          500: "#3E8757", 600: "#1F6B3A", 700: "#185A31", 800: "#134A29", 900: "#0F3A20"
        }
      },
      fontFamily: { sans: ["Inter", "sans-serif"] },
      borderRadius: { "brand": "0.85rem" },
    }
  },
  plugins: [require("@tailwindcss/forms")],
};
