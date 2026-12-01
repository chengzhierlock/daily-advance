import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 部署在 http://<服务器>:8090/study/daily/
// 改前缀时三处联动：这里 base、router 的 createWebHistory、api 的 baseURL
export default defineConfig({
  base: '/study/daily/',
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/study/daily/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (p) => p.replace('/study/daily/api', '/api'),
      },
    },
  },
})
