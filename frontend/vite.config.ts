import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const route = (prefix: string, port: number) => ({
  [`/api/${prefix}`]: {
    target: `http://localhost:${port}`,
    changeOrigin: true,
    rewrite: (path: string) => path.replace(`/api/${prefix}`, ''),
  },
});

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      ...route('user', 8001),
      ...route('group', 8002),
      ...route('expense', 8083),
      ...route('balance', 8084),
      ...route('list', 8005),
    },
  },
});