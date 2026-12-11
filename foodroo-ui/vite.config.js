import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Proxy to the API gateway so the browser never hits CORS
const gw = { target: "http://localhost:8080", changeOrigin: true };
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { "/auth": gw, "/users": gw, "/api": gw } },
});
