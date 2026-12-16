import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    host: process.env.WAREHOUSE_VITE_HOST || '127.0.0.1',
    cors: false,
    allowedHosts: (process.env.WAREHOUSE_VITE_ALLOWED_HOSTS ?? '').split(',').map(host => host.trim()).filter(Boolean),
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: false,
      },
    },
  },
})
