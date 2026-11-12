import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig, loadEnv } from 'vite'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig(({ mode }) => {
  // Mặc định gọi api-gateway local. Muốn dùng backend khác (ví dụ server EC2) mà không bật backend trên máy:
  // tạo frontend/.env.<mode> với PROXY_TARGET=http://<ip> rồi chạy: npm run dev -- --mode <mode>
  const target = loadEnv(mode, process.cwd(), '').PROXY_TARGET || 'http://localhost:8072'
  // Qua proxy thì trình duyệt coi frontend và API là cùng origin, nên bỏ header Origin:
  // gateway chỉ cho phép một số origin (CORS), chạy dev ở cổng khác 5173 sẽ bị 403.
  const stripOrigin = (proxyServer) => proxyServer.on('proxyReq', (proxyReq) => proxyReq.removeHeader('origin'))
  const proxy = { '/api': { target, changeOrigin: true, configure: stripOrigin } }
  if (target !== 'http://localhost:8072') {
    proxy['/media'] = { target, changeOrigin: true } // ảnh do nginx của server phục vụ
  }

  return {
    plugins: [react(), tailwindcss()],
    server: {
      port: 5173,
      proxy,
    },
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
  }
})
