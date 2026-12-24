/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,jsx}"],
  theme: {
    extend: {
      colors: {
        pitch: {
          950: "#071a14",
          900: "#0b291f",
          800: "#113d2e",
          700: "#17543f",
          600: "#1e7356",
          500: "#22996f",
        },
      },
    },
  },
  plugins: [],
};
