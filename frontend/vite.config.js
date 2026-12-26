import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // /api 로 시작하는 요청은 스프링부트(8080)로 전달 → CORS 걱정 없음
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
