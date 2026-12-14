import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
  ],
  server: {
    // Requests to /api go to the Javalin server, so no CORS setup is needed.
    proxy: {
      '/api': 'http://127.0.0.1:7070',
    },
  },
})
