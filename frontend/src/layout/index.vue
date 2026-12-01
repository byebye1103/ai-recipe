<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Expand, Fold, Menu as MenuIcon, SwitchButton } from '@element-plus/icons-vue'
import AppHeader from '@/components/AppHeader/index.vue'
import SidebarNav from '@/components/SidebarNav/index.vue'
import { useMenuStore } from '@/stores/menu'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { useConfirm } from '@/composables/useConfirm'

const router = useRouter()
const auth = useAuthStore()
const menuStore = useMenuStore()
const notificationStore = useNotificationStore()
const confirm = useConfirm()

/** 中等屏默认折叠，仍允许手动展开；小屏由抽屉导航接管 */
const mediumQuery = window.matchMedia('(max-width: 1200px) and (min-width: 901px)')
const collapsed = ref(mediumQuery.matches)
const navOpen = ref(false)

function onMediumChange(event: MediaQueryListEvent) {
  collapsed.value = event.matches
}
onMounted(() => mediumQuery.addEventListener('change', onMediumChange))
onBeforeUnmount(() => mediumQuery.removeEventListener('change', onMediumChange))
// 刷新页面后补拉登录上下文（租户归属、平台身份）并建立通知 SSE 连接
void auth.loadProfile().then(() => notificationStore.connect(auth.token))

const initial = computed(() => (auth.userName === '未登录' ? '?' : auth.userName.slice(0, 1).toUpperCase()))
const roleLabel = computed(() =>
  auth.isPlatformAdmin ? '平台管理员' : auth.tenantName || '系统用户')

async function logout() {
  const ok = await confirm.confirm({
    title: '退出登录',
    message: '确认退出当前账号？未保存的内容将丢失。',
    confirmText: '退出',
    danger: true,
  })
  if (!ok) return
  auth.logout()
  menuStore.reset()
  notificationStore.disconnect()
  navOpen.value = false
  await router.push('/login')
}
</script>

<template>
  <div class="shell" :class="{ 'is-collapsed': collapsed, 'is-nav-open': navOpen }">
    <div class="shell__mobileveil" @click="navOpen = false" />

    <aside class="shell__nav" aria-label="主导航">
      <div class="shell__brand">
        <el-button class="shell__mobilebar" link aria-label="关闭导航" @click="navOpen = false">
          <el-icon><MenuIcon /></el-icon>
        </el-button>
        <span class="shell__brandmark" aria-hidden="true">A</span>
        <div class="shell__brand-text">
          <strong>管理控制台</strong>
          <span>AURORA CONSOLE</span>
        </div>
        <el-button
          class="shell__collapse-btn"
          link
          :title="collapsed ? '展开菜单' : '收缩菜单'"
          @click="collapsed = !collapsed"
        >
          <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
        </el-button>
      </div>

      <nav class="shell__navscroll scroll-thin" aria-label="菜单列表">
        <template v-if="collapsed">
          <div class="shell__navlabel">功能</div>
          <SidebarNav :nodes="menuStore.visibleTree" :collapsed="true" />
        </template>
        <template v-else>
          <SidebarNav :nodes="menuStore.visibleTree" :collapsed="false" />
        </template>
      </nav>

      <div class="shell__navfoot">
        <div class="shell__navuser">
          <span class="shell__avatar">{{ initial }}</span>
          <div class="shell__navuser-meta">
            <strong>{{ auth.userName }}</strong>
            <span>{{ roleLabel }}</span>
          </div>
          <el-button
            link
            class="shell__navlogout"
            title="退出登录"
            aria-label="退出登录"
            @click="logout"
          >
            <el-icon><SwitchButton /></el-icon>
          </el-button>
        </div>
      </div>
    </aside>

    <div class="shell__body">
      <AppHeader @toggle-nav="navOpen = true" @logout="logout" />
      <main class="shell__content scroll-thin">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </main>
    </div>
  </div>
</template>
