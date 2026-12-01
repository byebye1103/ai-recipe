import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    // Element Plus 按需导入：模板组件与 ElMessage 等 API 自动引入并带样式，替代全量注册
    AutoImport({ resolvers: [ElementPlusResolver()] }),
    Components({ resolvers: [ElementPlusResolver()] }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    // 第三方库独立分包：业务代码迭代不使 vendor 缓存失效，浏览器长效缓存
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) {
            return
          }
          if (/[\\/]node_modules[\\/](@vue|vue|vue-router|pinia)[\\/]/.test(id)) {
            return 'vue-core'
          }
          if (/[\\/]node_modules[\\/](element-plus|@element-plus)[\\/]/.test(id)) {
            return 'element-plus'
          }
          // @ag-ui / @copilotkit 不做 manualChunks：其内部 mermaid 等重依赖是动态导入，
          // 手动分包会将其转为同步加载（单 chunk 3.5MB+），交给 Rollup 默认分包保持懒加载
          if (/[\\/]node_modules[\\/](axios|dayjs)[\\/]/.test(id)) {
            return 'utils'
          }
        },
      },
    },
    chunkSizeWarningLimit: 1500,
    reportCompressedSize: false,
  },
})
