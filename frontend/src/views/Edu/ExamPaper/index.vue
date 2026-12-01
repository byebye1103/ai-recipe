<script setup lang="ts">
// 试卷分析：上传试卷 → AI 解析 → 题目结构化入库；解析结果在同一页面内查看
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import {
  examPaperDetail,
  examPaperPage,
  examPaperParse,
  examPaperRemove,
  examPaperRetry,
  type ExamPaperDetail,
  type ExamPaperRow,
} from '@/api/modules'
import { useToast } from '@/composables/useToast'
import { useConfirm } from '@/composables/useConfirm'
import { resolveImageUrl } from '@/utils/image'

defineOptions({ name: 'ExamPaperPage' })

const toast = useToast()
const { confirm } = useConfirm()

const rows = ref<ExamPaperRow[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const keyword = ref('')
const status = ref<number | null>(null)
const uploading = ref(false)
const detail = ref<ExamPaperDetail | null>(null)
const activeNo = ref(1)
const fileInput = ref<HTMLInputElement | null>(null)
let timer: ReturnType<typeof setInterval> | undefined

const hasPending = computed(() => rows.value.some((row) => row.status === 0))
const currentQuestion = computed(() =>
  detail.value?.questions.find((item) => item.questionNo === activeNo.value)
  ?? detail.value?.questions[0]
  ?? null,
)

async function load() {
  loading.value = true
  try {
    const result = await examPaperPage({
      currentPage: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: status.value ?? undefined,
    })
    rows.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function startPolling() {
  stopPolling()
  timer = setInterval(() => {
    if (hasPending.value) void load()
    if (detail.value?.status === 0) void openDetail(detail.value.id)
  }, 2000)
}

function stopPolling() {
  if (timer) clearInterval(timer)
  timer = undefined
}

async function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  uploading.value = true
  try {
    const id = await examPaperParse(file)
    toast.success('试卷已上传，AI 正在解析')
    currentPage.value = 1
    keyword.value = ''
    status.value = null
    await load()
    await openDetail(id)
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

async function openDetail(id: string) {
  const result = await examPaperDetail(id)
  detail.value = result
  const exists = result.questions.some((item) => item.questionNo === activeNo.value)
  if (!exists) activeNo.value = result.questions[0]?.questionNo ?? 1
}

function changePage(value: number) {
  currentPage.value = value
  void load()
}

function changePageSize(value: number) {
  pageSize.value = value
  currentPage.value = 1
  void load()
}

async function remove(row: ExamPaperRow) {
  const ok = await confirm({
    message: `确认删除试卷「${row.title}」？该试卷下所有题目将一并删除。`,
    danger: true,
  })
  if (!ok) return
  await examPaperRemove(row.id)
  toast.success('已删除')
  if (detail.value?.id === row.id) detail.value = null
  await load()
}

async function retry(row: ExamPaperRow) {
  await examPaperRetry(row.id)
  toast.info('已重新提交解析')
  await load()
  if (detail.value?.id === row.id) await openDetail(row.id)
}

function statusType(value: number): 'success' | 'warning' | 'danger' {
  return value === 1 ? 'success' : value === 0 ? 'warning' : 'danger'
}

function statusLabel(value: number): string {
  return value === 1 ? '解析完成' : value === 0 ? '解析中' : '解析失败'
}

function difficultyType(value?: string | null): 'primary' | 'warning' | 'danger' | 'info' {
  return value === '基础' ? 'primary' : value === '中等' ? 'warning' : value === '困难' ? 'danger' : 'info'
}

function openSource(token?: string | null) {
  if (token) window.open(resolveImageUrl(token), '_blank')
}

onMounted(() => {
  void load()
  startPolling()
})

onBeforeUnmount(stopPolling)
</script>

<template>
  <PageShell v-if="!detail" title="试卷分析" description="上传试卷，AI 自动逐题解析并结构化入库" @search="load">
    <template #actions>
      <input
        ref="fileInput"
        type="file"
        accept="image/png,image/jpeg,image/webp,image/bmp,text/plain,.txt,.md,.markdown"
        class="exam-file-input"
        @change="onFileChange"
      />
      <el-button type="primary" :loading="uploading" @click="fileInput?.click()">＋ 上传试卷</el-button>
    </template>

    <template #filters>
      <el-form-item label="关键字">
        <el-input v-model="keyword" placeholder="试卷名称" clearable />
      </el-form-item>
      <el-form-item label="解析状态">
        <el-select v-model="status" clearable placeholder="全部" style="width: 130px">
          <el-option label="解析中" :value="0" />
          <el-option label="解析完成" :value="1" />
          <el-option label="解析失败" :value="2" />
        </el-select>
      </el-form-item>
    </template>

    <template #filter-actions>
      <el-form-item>
        <el-button type="primary" native-type="submit">查询</el-button>
        <el-button @click="keyword = ''; status = null; load()">重置</el-button>
      </el-form-item>
    </template>

    <DataTable
      :data="rows"
      :loading="loading"
      :total="total"
      :current="currentPage"
      :page-size="pageSize"
      @update:current="changePage"
      @update:page-size="changePageSize"
    >
        <el-table-column prop="title" label="试卷名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="questionCount" label="题目数" width="100" />
        <el-table-column prop="totalScore" label="满分" width="100" />
        <el-table-column prop="status" label="解析状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="gmtCreate" label="上传时间" min-width="170">
          <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 1" @click="openDetail(row.id)">查看解析</el-button>
            <el-button link type="primary" v-if="row.status === 2" @click="retry(row)">重新解析</el-button>
            <el-button link type="primary" v-if="row.sourceUrl" @click="openSource(row.sourceUrl)">查看原卷</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
    </DataTable>
  </PageShell>

  <PageShell v-else title="试卷分析" description="AI 解析结果">
    <template #actions>
      <el-button @click="detail = null">返回列表</el-button>
    </template>
    <div v-if="detail" class="exam-detail">
        <div class="exam-detail__head">
          <div>
            <h3>{{ detail.title }}</h3>
            <p class="exam-detail__meta">
              共 {{ detail.questionCount }} 题 · 满分 {{ detail.totalScore ?? 0 }} 分
            </p>
          </div>
          <div class="exam-detail__head-right">
            <el-tag :type="statusType(detail.status)" size="small">{{ statusLabel(detail.status) }}</el-tag>
            <el-button link type="primary" v-if="detail.sourceUrl" @click="openSource(detail.sourceUrl)">查看原卷</el-button>
          </div>
        </div>

        <div v-if="detail.status === 2" class="exam-detail__error">{{ detail.errorMessage || '解析失败' }}</div>
        <div v-else-if="detail.status === 0" class="exam-detail__error">AI 正在解析试卷，请稍候刷新查看。</div>

        <div v-else-if="currentQuestion" class="exam-analysis">
          <aside class="exam-analysis__nav">
            <div class="exam-analysis__nav-title">题目导航</div>
            <div class="exam-analysis__nav-grid">
              <button
                v-for="question in detail.questions"
                :key="question.id"
                class="exam-analysis__nav-item"
                :class="{ 'is-active': question.questionNo === currentQuestion.questionNo }"
                @click="activeNo = question.questionNo"
              >
                {{ question.questionNo }}
              </button>
            </div>
          </aside>

          <section class="exam-analysis__content">
            <div class="exam-analysis__section">
              {{ currentQuestion.section || '题目' }} · 第 {{ currentQuestion.questionNo }} 题
              <span v-if="currentQuestion.score">（{{ currentQuestion.score }} 分）</span>
            </div>
            <p class="exam-analysis__stem">{{ currentQuestion.stem }}</p>
            <div v-if="currentQuestion.options?.length" class="exam-analysis__options">
              <div v-for="option in currentQuestion.options" :key="option.key" class="exam-analysis__option">
                <span class="exam-analysis__option-key">{{ option.key }}</span>
                <span>{{ option.text }}</span>
              </div>
            </div>
            <div class="exam-analysis__pager">
              <el-button
                size="small"
                :disabled="currentQuestion.questionNo <= (detail.questions[0]?.questionNo ?? 1)"
                @click="activeNo = currentQuestion.questionNo - 1"
              >上一题</el-button>
              <el-button
                size="small"
                :disabled="currentQuestion.questionNo >= (detail.questions[detail.questions.length - 1]?.questionNo ?? 0)"
                @click="activeNo = currentQuestion.questionNo + 1"
              >下一题</el-button>
            </div>
          </section>

          <aside class="exam-analysis__side">
            <div class="exam-analysis__side-block">
              <div class="exam-analysis__side-title">正确答案</div>
              <span class="exam-analysis__answer">{{ currentQuestion.answer || '—' }}</span>
            </div>
            <div class="exam-analysis__side-block">
              <div class="exam-analysis__side-title">解题思路</div>
              <p class="exam-analysis__text">{{ currentQuestion.analysis || '暂无解析' }}</p>
            </div>
            <div class="exam-analysis__side-block">
              <div class="exam-analysis__side-title">知识点</div>
              <div class="exam-analysis__tags">
                <el-tag v-for="point in currentQuestion.knowledgePoints ?? []" :key="point" size="small" type="info">
                  {{ point }}
                </el-tag>
                <span v-if="!currentQuestion.knowledgePoints?.length" class="exam-analysis__text">暂无</span>
              </div>
            </div>
            <div class="exam-analysis__side-block">
              <div class="exam-analysis__side-title">难度</div>
              <el-tag :type="difficultyType(currentQuestion.difficulty)" size="small">
                {{ currentQuestion.difficulty || '未标注' }}
              </el-tag>
            </div>
          </aside>
        </div>
    </div>
  </PageShell>
</template>

<style scoped>
.exam-file-input {
  display: none;
}

.exam-detail__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-panel);
}

.exam-detail__head h3 {
  margin: 0 0 6px;
  font-size: var(--fs-lg);
  color: var(--text-primary);
}

.exam-detail__meta,
.exam-analysis__text {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--fs-sm);
  line-height: 1.7;
}

.exam-detail__head-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.exam-detail__error {
  margin-top: 12px;
  padding: 16px 20px;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  color: var(--text-secondary);
  background: var(--bg-panel);
}

.exam-analysis {
  display: grid;
  grid-template-columns: 140px minmax(0, 1fr) 240px;
  gap: 16px;
  margin-top: 14px;
  padding: 18px 20px 24px;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-panel);
}

.exam-analysis__nav-title,
.exam-analysis__side-title {
  margin-bottom: 10px;
  color: var(--text-primary);
  font-size: var(--fs-md);
  font-weight: 600;
}

.exam-analysis__nav-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.exam-analysis__nav-item {
  height: 32px;
  border: 1px solid var(--border);
  border-radius: var(--radius-control);
  background: var(--bg-subtle);
  color: var(--text-secondary);
  cursor: pointer;
}

.exam-analysis__nav-item.is-active {
  border-color: var(--primary);
  background: var(--primary-soft);
  color: var(--primary);
  font-weight: 600;
}

.exam-analysis__section {
  color: var(--text-secondary);
  font-size: var(--fs-sm);
  margin-bottom: 12px;
}

.exam-analysis__stem {
  margin: 0 0 16px;
  color: var(--text-primary);
  font-size: var(--fs-md);
  line-height: 1.8;
}

.exam-analysis__options {
  display: grid;
  gap: 10px;
}

.exam-analysis__option {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 40px;
  padding: 8px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-control);
  color: var(--text-primary);
  font-size: var(--fs-sm);
}

.exam-analysis__option-key {
  font-weight: 600;
  color: var(--primary);
}

.exam-analysis__pager {
  display: flex;
  gap: 10px;
  margin-top: 20px;
}

.exam-analysis__side {
  padding-left: 18px;
  border-left: 1px solid var(--line);
}

.exam-analysis__side-block {
  margin-bottom: 20px;
}

.exam-analysis__answer {
  color: var(--success);
  font-size: var(--fs-xl);
  font-weight: 700;
}

.exam-analysis__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 1100px) {
  .exam-analysis {
    grid-template-columns: 120px minmax(0, 1fr);
  }
  .exam-analysis__side {
    grid-column: 1 / -1;
    padding-left: 0;
    border-left: none;
    border-top: 1px solid var(--line);
    padding-top: 16px;
  }
}
</style>
