import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Vite = dev server + production bundler (think: Jetty for development + an Ant/Maven build for the browser).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    // During development the browser calls /api/... on port 5173 and Vite forwards it to Java on 8080.
    // Same-origin for the browser, so no CORS issues while developing.
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
  },
});
