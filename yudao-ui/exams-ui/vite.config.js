import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '0.0.0.0',
    port: 5180,
    proxy: {
      '/admin-api': {
        // 默认代理本地 IDEA 后端 48080；联调临时实例时可用 VITE_PROXY_TARGET 覆盖
        target: process.env.VITE_PROXY_TARGET || 'http://localhost:48080',
        changeOrigin: true
      }
    }
  }
})
