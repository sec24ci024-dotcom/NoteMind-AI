import { defineConfig } from "vite"
import react from "@vitejs/plugin-react"
import tailwindcss from "@tailwindcss/vite"

// Development only. Keep Spring requests on the browser's current origin.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    host: "127.0.0.1",
    port: 5173,
    strictPort: true,
    proxy: {
      "/auth/": "http://127.0.0.1:8081",
      "/api/": "http://127.0.0.1:8081",
    },
  },
})
