import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Заявките към /api се препращат към Spring Boot, така че всичко е на един адрес.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': { target: 'http://localhost:8080' } },
  },
})
