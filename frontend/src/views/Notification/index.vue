<script setup lang="ts">
// 通知中心页：我的通知列表，支持按已读状态过滤与单条标记已读
import { computed, onMounted, ref, watch } from 'vue'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import {
  notificationMarkRead,
  notificationPage,
  notificationUnreadCount,
  type NotificationItem,
} from '@/api/modules'
import { useToast } from '@/composables/useToast'
import { useNotificationStore } from '@/stores/notification'

const toast = useToast()
const notificationStore = useNotificationStore()

const rows = ref<NotificationItem[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const readFilter = ref<number | undefined>(undefined)

const readTab = ref<'all' | 'unread' | 'read'>('all')

watch(readTab, (tab) => {
  readFilter.value = tab === 'unread' ? 0 : tab === 'read' ? 1 : undefined
  currentPage.value = 1
  void load()
})

watch([currentPage, pageSize], () => {
  void load()
})

async function load() {
  loading.value = true
  try {
    const result = await notificationPage({
      currentPage: currentPage.value,
      pageSize: pageSize.value,
      readFlag: readFilter.value,
    })
    rows.value = (result.records ?? []) as NotificationItem[]
    total.value = result.total ?? 0
  } finally {
    loading.value = false
  }
}

async function markRead(row: NotificationItem) {
  await notificationMarkRead(row.id)
  row.readFlag = 1
  notificationStore.unread = Math.max(0, notificationStore.unread - 1)
  toast.success('已标记为已读')
}

const typeTag = computed(() => (type: string) =>
  type === 'SUCCESS' ? 'success' : type === 'WARNING' ? 'warning' : 'info',
)

onMounted(() => {
  void load()
  void notificationUnreadCount().then((count) => {
    notificationStore.unread = count
  })
})
</script>

<template>
  <PageShell title="通知中心">
    <template #filters>
      <el-radio-group v-model="readTab">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="unread">未读</el-radio-button>
        <el-radio-button value="read">已读</el-radio-button>
      </el-radio-group>
    </template>
    <template #filter-actions>
      <el-form-item>
        <el-button :disabled="!notificationStore.unread" @click="notificationStore.markAll().then(load)">
          全部已读
        </el-button>
      </el-form-item>
    </template>

    <DataTable
      :data="rows"
      :loading="loading"
      :total="total"
      v-model:current="currentPage"
      v-model:page-size="pageSize"
    >
      <el-table-column width="60">
        <template #default="{ row }">
          <el-badge is-dot :hidden="row.readFlag === 1" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200">
        <template #default="{ row }">
          <span :class="{ 'is-unread': row.readFlag === 0 }">{{ row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
      <el-table-column prop="notifyType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.notifyType)" size="small">
            {{ row.notifyType === 'SUCCESS' ? '成功' : row.notifyType === 'WARNING' ? '警告' : '通知' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="readFlag" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.readFlag === 1 ? 'info' : 'danger'" size="small">
            {{ row.readFlag === 1 ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="gmtCreate" label="通知时间" width="170">
        <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.readFlag === 0" link type="primary" @click="markRead(row)">标记已读</el-button>
        </template>
      </el-table-column>
    </DataTable>
  </PageShell>
</template>

<style scoped>
.is-unread {
  font-weight: 600;
}
</style>
