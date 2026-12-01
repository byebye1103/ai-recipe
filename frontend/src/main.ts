import { createApp } from 'vue'
import { createPinia } from 'pinia'
// CopilotKit 官方样式（含聊天组件布局），先加载以便项目自定义样式覆盖
import '@copilotkit/vue/styles.css'
// Element Plus 模板组件由 unplugin 按需引入；API 式组件（无模板标签）需手动带样式
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import './styles/index.css'
import App from './App.vue'
import router, { ensureMenus } from './router'
import { setupDirectives } from './directives'
import { useTheme } from './composables/useTheme'
import BaseDialog from './components/BaseDialog/index.vue'
import FormPageShell from './components/FormPageShell/index.vue'

// 在任何组件挂载前确定主题，避免浅色主题出现深色闪烁
useTheme().init()

const app = createApp(App)
app.use(createPinia())
app.component('BaseDialog', BaseDialog)
app.component('FormPageShell', FormPageShell)

// 菜单决定动态路由；登录态下先拉取，深链刷新可直接命中
if (localStorage.getItem('saas_token')) {
  await ensureMenus()
}

app.use(router)
setupDirectives(app)
app.mount('#app')
