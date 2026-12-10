import react from '@vitejs/plugin-react';
import { msw } from 'msw/vite';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

export default defineConfig(({ command, mode }) => {
  // 워커 스크립트(mockServiceWorker.js)는 목 모드 개발 서버에서만 제공한다. 빌드 결과에는 넣지 않는다.
  const apiMock = command === 'serve' && loadEnv(mode, process.cwd()).VITE_API_MOCK === 'true';

  return {
    plugins: [react(), apiMock && msw({ mode: 'worker-only' })],
    server: {
      // 같은 출처로 프록시하므로 세션·CSRF 쿠키가 그대로 전달된다(ARCHITECTURE 1절).
      proxy: {
        '/api': 'http://localhost:8080',
      },
    },
    build: {
      outDir: 'dist',
      target: 'es2022',
    },
    test: {
      environment: 'jsdom',
      setupFiles: ['./src/test/setup.ts'],
    },
  };
});
