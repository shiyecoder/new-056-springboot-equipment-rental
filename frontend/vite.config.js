import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 通道 2：前端 5171，后端 8081（代理 /api 与 /uploads，避免跨域与图片 404）
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5171,
    host: '0.0.0.0',
    proxy: {
      '/api': { target: 'http://127.0.0.1:8081', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8081', changeOrigin: true }
    }
  },
  build: { outDir: 'dist', chunkSizeWarningLimit: 1600 }
})
