import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Keep the existing React DevTools setup and provide the browser global
// expected by sockjs-client.
export default defineConfig({
  devtools: {
    apply: 'serve',
  },
  plugins: [react()],
  define: {
    global: 'globalThis',
  },
})
