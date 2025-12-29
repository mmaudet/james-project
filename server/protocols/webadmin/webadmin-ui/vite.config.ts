import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

export default defineConfig({
  plugins: [react()],
  base: '/admin/',
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/domains': 'http://localhost:8000',
      '/healthcheck': 'http://localhost:8000',
      '/acme': 'http://localhost:8000',
      '/oauth': 'http://localhost:8000',
      '/mailQueues': 'http://localhost:8000',
      '/admin/api': 'http://localhost:8000',
      '/admin/auth': 'http://localhost:8000',
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    rollupOptions: {
      output: {
        manualChunks: {
          vendor: ['react', 'react-dom', 'react-router-dom'],
          query: ['@tanstack/react-query'],
        },
      },
    },
  },
});
