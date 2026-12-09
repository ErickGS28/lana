import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// VITE_BASE es la ruta pública de la app. En local es '/'; detrás del proxy inverso es '/lana/' (o '/lana-test/').
export default defineConfig({
  base: process.env.VITE_BASE || '/',
  plugins: [react()],
})