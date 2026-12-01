import { ref } from 'vue'
import { defineStore } from 'pinia'
import {
  notificationMarkAllRead,
  notificationPage,
  notificationUnreadCount,
  type NotificationItem,
} from '@/api/modules'
import { useToast } from '@/composables/useToast'

/**
 * 通知中心状态：SSE 实时连接 + 未读数 + 最近通知。
 * EventSource 无法携带请求头，token 经查询参数传给 /notification/stream。
 * 断线由 EventSource 自动重连，无需手动处理。
 */
export const useNotificationStore = defineStore('notification', () => {
  const toast = useToast()
  const unread = ref(0)
  const recent = ref<NotificationItem[]>([])
  const connected = ref(false)

  let source: EventSource | null = null

  async function refresh() {
    try {
      const [count, page] = await Promise.all([
        notificationUnreadCount(),
        notificationPage({ currentPage: 1, pageSize: 5 }),
      ])
      unread.value = count
      recent.value = (page.records ?? []) as NotificationItem[]
    } catch {
      // 请求层已提示
    }
  }

  function connect(token: string) {
    disconnect()
    if (!token) return
    source = new EventSource(`/api/notification/stream?token=${encodeURIComponent(token)}`)
    source.addEventListener('connected', () => {
      connected.value = true
      void refresh()
    })
    source.addEventListener('notification', (event) => {
      try {
        const data = JSON.parse((event as MessageEvent).data) as NotificationItem
        unread.value += 1
        recent.value = [data, ...recent.value].slice(0, 10)
        toast.info(`新通知：${data.title}`)
      } catch {
        // 忽略无法解析的推送
      }
    })
    source.onerror = () => {
      connected.value = false
      // EventSource 会在超时后自动重连
    }
    void refresh()
  }

  function disconnect() {
    source?.close()
    source = null
    connected.value = false
    unread.value = 0
    recent.value = []
  }

  async function markAll() {
    await notificationMarkAllRead()
    unread.value = 0
    recent.value = recent.value.map((item) => ({ ...item, readFlag: 1 }))
    toast.success('已全部标记为已读')
  }

  return { unread, recent, connected, connect, disconnect, refresh, markAll }
})
