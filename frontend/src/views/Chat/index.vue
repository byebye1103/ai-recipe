<script setup lang="ts">
import { computed, onMounted, shallowRef, ref } from 'vue'
import { Close, InfoFilled } from '@element-plus/icons-vue'
import { CopilotKitProvider, CopilotChat } from '@copilotkit/vue/v2'
import { HttpAgent } from '@ag-ui/client'
import type { RunAgentInput, RunAgentParameters } from '@ag-ui/client'
import { lastConversation, listConversations, conversationByCode, deleteConversation } from '@/api/modules'
import type { ChatHistoryMessage, ChatHistorySession } from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import { useConfirm } from '@/composables/useConfirm'
import ToolApproval from './ToolApproval.vue'

const auth = useAuthStore()
const confirm = useConfirm()

/**
 * 业务层决定开启 thinking；CopilotKit v2 会覆盖 threadId，
 * 因此请求前强制回写后端会话码，保证消息落到同一个 ai_chat_session。
 */
class BusinessHttpAgent extends HttpAgent {
  backendThreadId?: string
  onRunRequest?: () => void

  protected override prepareRunAgentInput(parameters?: RunAgentParameters): RunAgentInput {
    const input = super.prepareRunAgentInput(parameters)
    return { ...input, threadId: this.backendThreadId ?? input.threadId }
  }

  protected override requestInit(input: RunAgentInput): RequestInit {
    const init = super.requestInit(input)
    const body = typeof init.body === 'string' ? JSON.parse(init.body) : {}
    body.forwardedProps = { ...(body.forwardedProps ?? {}), thinking: true }
    this.onRunRequest?.()
    return { ...init, body: JSON.stringify(body) }
  }
}

// shallowRef：AG-UI 用 structuredClone 克隆消息，reactive Proxy 会导致 DataCloneError
const agent = shallowRef<BusinessHttpAgent>()
const agentConfig = computed(() => (agent.value ? { default: agent.value } : null))

const sessions = ref<ChatHistorySession[]>([])
const activeCode = ref('')
const agentKey = ref(0)
const switching = ref(false)
const contextOpen = ref(false)

const activeSession = computed(() => sessions.value.find((item) => item.sessionCode === activeCode.value))

function mapMessages(messages: ChatHistoryMessage[]) {
  return messages
    .filter((message) => message.role !== 'tool')
    .map((message) => ({
      id: message.id,
      role: message.role as 'user' | 'assistant' | 'system',
      content: message.content,
    }))
}

function mountAgent(messages: ReturnType<typeof mapMessages>, sessionCode?: string) {
  const instance = new BusinessHttpAgent({
    url: '/api/ai/query',
    headers: { Authorization: `Bearer ${auth.token}` },
    initialMessages: messages,
  })
  instance.backendThreadId = sessionCode
  instance.onRunRequest = () => {
    setTimeout(refreshSessions, 2500)
    setTimeout(refreshSessions, 6000)
  }
  agent.value = instance
  agentKey.value++
  activeCode.value = sessionCode ?? ''
}

async function refreshSessions() {
  try {
    sessions.value = await listConversations()
  } catch {
    // 会话列表失败不阻塞聊天
  }
}

async function switchSession(code: string) {
  if (switching.value || code === activeCode.value) return
  switching.value = true
  try {
    const history = await conversationByCode(code)
    mountAgent(mapMessages(history.messages), history.session?.sessionCode ?? code)
  } catch {
    // 切换失败保持现状
  } finally {
    switching.value = false
  }
}

function newConversation() {
  if (switching.value) return
  mountAgent([])
}

async function removeSession(code: string) {
  if (switching.value) return
  const ok = await confirm.confirm({
    title: '删除会话',
    message: '删除后该会话的全部消息将不可恢复，确定删除？',
    confirmText: '删除',
    danger: true,
  })
  if (!ok) return

  switching.value = true
  try {
    await deleteConversation(code)
    if (code === activeCode.value) mountAgent([])
    await refreshSessions()
  } finally {
    switching.value = false
  }
}

function formatTime(value?: string | null) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

onMounted(async () => {
  refreshSessions()
  try {
    const history = await lastConversation()
    mountAgent(mapMessages(history.messages), history.session?.sessionCode ?? undefined)
  } catch {
    mountAgent([])
  }
})
</script>

<template>
  <div class="chat" :class="{ 'is-busy': switching, 'has-context': contextOpen }">
    <div class="chat__bar">
      <div class="chat__bar-title">
        <span class="eyebrow">AI WORKSPACE</span>
        <strong>{{ activeSession?.title || '新会话' }}</strong>
      </div>
      <div class="chat__bar-actions">
        <span class="chat__bar-status">{{ sessions.length }} 个会话</span>
        <el-button link :type="contextOpen ? 'primary' : undefined" @click="contextOpen = !contextOpen">
          <el-icon><InfoFilled /></el-icon>上下文
        </el-button>
      </div>
    </div>

    <aside class="chat__aside">
      <div class="chat__aside-head">
        <span class="eyebrow">SESSIONS / {{ sessions.length }}</span>
        <el-button size="small" type="primary" :disabled="switching" @click="newConversation">＋ NEW</el-button>
      </div>
      <div class="chat__sessions scroll-thin">
        <div
          v-for="item in sessions"
          :key="item.sessionCode"
          class="session-item"
          :class="{ 'is-active': item.sessionCode === activeCode }"
        >
          <el-button link class="session-item__main" @click="switchSession(item.sessionCode)">
            <span class="session-item__title">{{ item.title || '未命名会话' }}</span>
            <span class="session-item__time">{{ formatTime(item.lastMessageTime) }}</span>
          </el-button>
          <el-button
            link
            type="danger"
            class="session-item__delete"
            title="删除会话"
            aria-label="删除会话"
            @click="removeSession(item.sessionCode)"
          >✕</el-button>
        </div>
        <el-empty v-if="!sessions.length" description="NO SESSIONS" :image-size="60" />
      </div>
    </aside>

    <div class="chat__main">
      <CopilotKitProvider
        v-if="agentConfig"
        :key="agentKey"
        :self-managed-agents="agentConfig"
        :enable-inspector="false"
      >
        <div class="chat__canvas">
          <CopilotChat>
            <template #interrupt="{ event, resolve }">
              <ToolApproval :event="event" :resolve="resolve" />
            </template>
          </CopilotChat>
        </div>
      </CopilotKitProvider>
      <div v-else class="chat__loading">
        <span class="ui-spinner" />
        <span class="eyebrow">LOADING HISTORY</span>
      </div>
    </div>

    <aside v-if="contextOpen" class="chat__context">
      <div class="chat__context-head">
        <span>会话上下文</span>
        <el-button link aria-label="关闭上下文" @click="contextOpen = false">
          <el-icon><Close /></el-icon>
        </el-button>
      </div>
      <div class="chat__context-body">
        <div class="context-row">
          <span>当前会话</span>
          <strong>{{ activeSession?.title || '新会话' }}</strong>
        </div>
        <div class="context-row">
          <span>会话码</span>
          <code v-copy="activeCode">{{ activeCode || '—' }}</code>
        </div>
        <div class="context-row">
          <span>最近更新</span>
          <strong>{{ formatTime(activeSession?.lastMessageTime) || '—' }}</strong>
        </div>
        <div class="context-row">
          <span>会话总数</span>
          <strong>{{ sessions.length }}</strong>
        </div>
      </div>
    </aside>
  </div>
</template>
