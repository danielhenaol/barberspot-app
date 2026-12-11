import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// En desarrollo, las llamadas a /api y /actuator se reenvian al backend local (puerto 8080).
// Asi el navegador habla con un solo origen y no hay problemas de CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/actuator': 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/pruebas/setup.ts'],
  },
})
