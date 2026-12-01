<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'
import { listConversations, page, type ChatHistorySession } from '@/api/modules'
import { flattenMenuNodes } from '@/utils/menu-path'
import { useMenuStore } from '@/stores/menu'
import { useAuthStore } from '@/stores/auth'
import type { Row } from '@/types/api'

type Tone = 'primary' | 'info' | 'warning' | 'success' | 'danger'

interface Stat {
  title: string
  apiPath: string
  menuName: string
  code: string
  value: number
  tone: Tone
}

interface Task {
  title: string
  menuName: string
}

const router = useRouter()
const auth = useAuthStore()
const menuStore = useMenuStore()

const stats = ref<Stat[]>([
  { title: '用户', apiPath: '/user', menuName: '用户管理', code: 'USR', value: 0, tone: 'primary' },
  { title: '菜谱', apiPath: '/receipt', menuName: '菜谱管理', code: 'RCP', value: 0, tone: 'info' },
  { title: '菜谱步骤', apiPath: '/setup', menuName: '菜谱步骤', code: 'STP', value: 0, tone: 'warning' },
  { title: 'AI 配置', apiPath: '/ai/config', menuName: 'AI 模型配置', code: 'AIC', value: 0, tone: 'success' },
  { title: '字典', apiPath: '/dict', menuName: '字典管理', code: 'DIC', value: 0, tone: 'danger' },
])

/** 菜单是树形结构，路由路径要按层级拼，不能直接用菜单表里的相对 path */
const pathsByMenuName = computed(() => {
  const map: Record<string, string> = {}
  for (const item of flattenMenuNodes(menuStore.visibleTree)) map[item.node.name] = item.path
  return map
})

function pathForMenu(name: string): string {
  return pathsByMenuName.value[name] || '/'
}

function statPath(stat: Stat): string {
  return pathForMenu(stat.menuName)
}

const chatPath = computed(() => pathForMenu('AG-UI 对话'))
const recentSessions = ref<ChatHistorySession[]>([])
const failedRequests = ref(0)
const clock = ref('')
const todayLabel = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long',
}).format(new Date())

function tick() {
  clock.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
}

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const totalRecords = computed(() => stats.value.reduce((sum, stat) => sum + stat.value, 0))
const maxValue = computed(() => Math.max(1, ...stats.value.map((stat) => stat.value)))
const health = computed(() => (failedRequests.value ? `${failedRequests.value} 项请求异常` : '正常'))

/** 图表只使用统计接口返回的真实数量，不伪造时间序列 */
function barWidth(stat: Stat): number {
  return stat.value ? Math.max(3, Math.round((stat.value / maxValue.value) * 100)) : 0
}

function share(stat: Stat): number {
  if (!totalRecords.value) return 0
  return Math.round((stat.value / totalRecords.value) * 100)
}

/** 图表配色由主题令牌提供，例如薰衣草主题使用紫/蓝/青组合 */
const palette: Record<Tone, string> = {
  primary: 'var(--chart-1)',
  info: 'var(--chart-2)',
  warning: 'var(--chart-3)',
  success: 'var(--chart-4)',
  danger: 'var(--chart-5)',
}

const donutStyle = computed(() => {
  if (!totalRecords.value) return { background: 'var(--surface-hover)' }
  let start = 0
  const stops = stats.value.map((stat) => {
    const end = start + (stat.value / totalRecords.value) * 100
    const segment = `${palette[stat.tone]} ${start.toFixed(2)}% ${end.toFixed(2)}%`
    start = end
    return segment
  })
  return { background: `conic-gradient(${stops.join(', ')})` }
})

/** 待办由真实配置状态推导，没有配置时才提示，不固定塞满列表 */
const tasks = computed<Task[]>(() => {
  const countOf = (apiPath: string) => stats.value.find((stat) => stat.apiPath === apiPath)?.value ?? 0
  const list: Task[] = []
  if (!countOf('/ai/config')) {
    list.push({ title: '配置 AI 模型', menuName: 'AI 模型配置' })
  }
  if (!countOf('/dict')) {
    list.push({ title: '初始化数据字典', menuName: '字典管理' })
  }
  list.push({ title: '检查用户状态', menuName: '用户管理' })
  list.push({ title: '维护导航入口', menuName: '菜单管理' })
  return list.slice(0, 4)
})

function formatTime(value?: string | null): string {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date)
}

let timer: number | undefined

onMounted(async () => {
  tick()
  timer = window.setInterval(tick, 1000)
  const results = await Promise.allSettled([
    ...stats.value.map((stat) => page(stat.apiPath, { currentPage: 1, pageSize: 1 })),
    listConversations(),
  ])
  results.forEach((result, index) => {
    if (result.status === 'fulfilled') {
      if (index < stats.value.length) {
        stats.value[index].value = (result.value as Row).total ?? 0
      } else {
        recentSessions.value = ((result.value as ChatHistorySession[]) ?? []).slice(0, 4)
      }
    } else {
      failedRequests.value += 1
    }
  })
})

onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <div class="dash">
    <header class="dash__head">
      <div class="dash__welcome">
        <span class="eyebrow">WORKSPACE / {{ todayLabel }}</span>
        <h2>{{ greeting }}，{{ auth.userName }}</h2>
      </div>
      <div class="dash__head-actions">
        <el-button @click="router.push(statPath(stats[0]))">用户管理</el-button>
        <el-button type="primary" @click="router.push(chatPath)">进入 AI 工作台</el-button>
      </div>
    </header>

    <section class="dash__stats" aria-label="核心指标">
      <router-link v-for="stat in stats" :key="stat.apiPath" :to="statPath(stat)" class="stat-tile">
        <span class="stat-tile__label">{{ stat.title }}</span>
        <span class="stat-tile__value">{{ stat.value }}</span>
        <span class="stat-tile__foot">
          <span class="stat-tile__code">{{ stat.code }}</span>
          <el-icon class="stat-tile__arrow"><ArrowRight /></el-icon>
        </span>
      </router-link>
    </section>

    <div class="dash__grid dash__grid--charts">
      <section class="panel">
        <header class="panel__head">
          <span class="panel__title">模块记录分布</span>
          <span class="eyebrow">TOTAL {{ totalRecords }}</span>
        </header>
        <div class="panel__body">
          <div class="bar-chart">
            <div v-for="stat in stats" :key="stat.apiPath" class="bar-chart__row">
              <span class="bar-chart__label">{{ stat.title }}</span>
              <div class="bar-chart__track">
                <div
                  class="bar-chart__fill"
                  :class="`bar-chart__fill--${stat.tone}`"
                  :style="{ width: `${barWidth(stat)}%` }"
                />
              </div>
              <span class="bar-chart__value">{{ stat.value }}</span>
            </div>
          </div>
        </div>
      </section>

      <section class="panel">
        <header class="panel__head">
          <span class="panel__title">记录占比</span>
          <span class="eyebrow">DISTRIBUTION</span>
        </header>
        <div class="panel__body dash__donut-body">
          <div class="donut" :style="donutStyle">
            <div class="donut__center">
              <strong>{{ totalRecords }}</strong>
              <span>条记录</span>
            </div>
          </div>
          <ul class="chart-legend">
            <li v-for="stat in stats" :key="stat.apiPath">
              <span class="chart-legend__dot" :class="`chart-legend__dot--${stat.tone}`" />
              <span>{{ stat.title }}</span>
              <strong>{{ share(stat) }}%</strong>
            </li>
          </ul>
        </div>
      </section>
    </div>

    <div class="dash__grid dash__grid--bottom">
      <section class="panel">
        <header class="panel__head"><span class="panel__title">近期活动</span></header>
        <div class="panel__body">
          <div v-if="recentSessions.length" class="activity-list">
            <button v-for="session in recentSessions" :key="session.sessionCode" class="activity-item" @click="router.push(chatPath)">
              <span class="activity-item__title">{{ session.title || '未命名会话' }}</span>
              <span class="activity-item__time">{{ formatTime(session.lastMessageTime) }}</span>
            </button>
          </div>
          <p v-else class="panel__empty">暂无近期会话</p>
        </div>
      </section>

      <section class="panel">
        <header class="panel__head"><span class="panel__title">待办任务</span></header>
        <div class="panel__body">
          <div class="task-list">
            <button v-for="task in tasks" :key="task.title" class="task-item" @click="router.push(pathForMenu(task.menuName))">
              <strong>{{ task.title }}</strong>
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
        </div>
      </section>

      <section class="panel">
        <header class="panel__head"><span class="panel__title">系统状态</span></header>
        <div class="panel__body">
          <div class="pulse-row"><span>服务状态</span><span :class="failedRequests ? 'is-warning' : 'is-healthy'">{{ health }}</span></div>
          <div class="pulse-row"><span>模块记录合计</span><span>{{ totalRecords }}</span></div>
          <div class="pulse-row"><span>菜单入口</span><span>{{ menuStore.visibleItems.length }}</span></div>
          <div class="pulse-row"><span>本地时间</span><span>{{ clock }}</span></div>
        </div>
      </section>
    </div>
  </div>
</template>
