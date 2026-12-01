import request from './request'
import type { ApiResult, DictOption, DictTypeRow, PageParams, PageResult, Row } from '@/types/api'

export async function page(path: string, params: PageParams): Promise<PageResult<Row>> {
  const response = await request.get<ApiResult<PageResult<Row>>>(path, { params })
  return response.data.data
}

export async function detail(path: string, id: string | number): Promise<Row> {
  const response = await request.get<ApiResult<Row>>(`${path}/${id}`)
  return response.data.data
}

export async function create(path: string, body: Row): Promise<unknown> {
  const response = await request.post<ApiResult<unknown>>(path, body)
  return response.data.data
}

export async function update(path: string, id: string | number, body: Row): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`${path}/${id}`, body)
  return response.data.data
}

export async function remove(path: string, id: string | number): Promise<unknown> {
  const response = await request.delete<ApiResult<unknown>>(`${path}/${id}`)
  return response.data.data
}

export interface CaptchaVo {
  captchaId: string
  image: string
}

export async function uploadImage(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  const response = await request.post<ApiResult<string>>('/upload/image', form)
  return response.data.data
}

export async function captcha(): Promise<CaptchaVo> {
  const response = await request.get<ApiResult<CaptchaVo>>('/auth/captcha')
  return response.data.data
}

export async function login(
  username: string,
  password: string,
  captchaId?: string,
  captchaCode?: string,
): Promise<string> {
  const response = await request.post<ApiResult<string>>('/auth/login', {
    username,
    password,
    captchaId,
    captchaCode,
  })
  return response.data.data
}

export async function register(username: string, password: string, inviteCode?: string): Promise<unknown> {
  const response = await request.post<ApiResult<unknown>>('/auth/register', { username, password, inviteCode })
  return response.data.data
}

export interface ChatHistorySession {
  sessionCode: string
  title?: string | null
  lastMessageTime?: string | null
}

export interface ChatHistoryMessage {
  id: string
  role: 'user' | 'assistant' | 'system' | 'tool'
  content: string
  seqNo?: number | null
  gmtCreate?: string | null
}

export interface ChatHistory {
  session: ChatHistorySession | null
  messages: ChatHistoryMessage[]
}

export async function lastConversation(): Promise<ChatHistory> {
  const response = await request.get<ApiResult<ChatHistory | null>>('/ai/history/last')
  return response.data.data ?? { session: null, messages: [] }
}

export async function listConversations(): Promise<ChatHistorySession[]> {
  const response = await request.get<ApiResult<ChatHistorySession[] | null>>('/ai/history/sessions')
  return response.data.data ?? []
}

export async function conversationByCode(sessionCode: string): Promise<ChatHistory> {
  const response = await request.get<ApiResult<ChatHistory | null>>('/ai/history/session', {
    params: { sessionCode },
  })
  return response.data.data ?? { session: null, messages: [] }
}

export async function deleteConversation(sessionCode: string): Promise<boolean> {
  const response = await request.delete<ApiResult<boolean>>('/ai/history/session', {
    params: { sessionCode },
  })
  return response.data.data ?? false
}

/** 按类型批量获取启用字典项；页面每次挂载都会请求，不做全局缓存 */
export async function dictOptions(types: string[]): Promise<Record<string, DictOption[]>> {
  if (!types.length) return {}
  const response = await request.get<ApiResult<Record<string, DictOption[]>>>('/dict/options', {
    params: { types: types.join(',') },
  })
  return response.data.data ?? {}
}

/** 字典类型列表（含名称与标识），供字典管理页左侧列表和表单下拉 */
export async function dictTypeList(): Promise<DictTypeRow[]> {
  const response = await request.get<ApiResult<DictTypeRow[]>>('/dict/type/list')
  return response.data.data ?? []
}

/** 某个字典类型下的全部 key/value 字典项 */
export async function dictTypeItems(id: string): Promise<Row[]> {
  const response = await request.get<ApiResult<Row[]>>(`/dict/type/${id}/items`)
  return response.data.data ?? []
}

/** 租户下拉选项（平台超管创建/编辑用户时选择归属租户） */
export interface TenantOption {
  id: string
  tenantName: string
  tenantCode: string
  status?: number
}

export async function tenantList(): Promise<TenantOption[]> {
  const response = await request.get<ApiResult<TenantOption[]>>('/tenant/list')
  return response.data.data ?? []
}

/** 当前用户可见租户（用户页左侧租户树：超管全部，租户用户仅自身） */
export async function visibleTenants(): Promise<TenantOption[]> {
  const response = await request.get<ApiResult<TenantOption[]>>('/tenant/visible')
  return response.data.data ?? []
}

/** 本租户设置（读取邀请码等） */
export interface TenantSetting {
  id: string
  tenantName: string
  tenantCode: string
  inviteCode?: string | null
}

export async function tenantSetting(): Promise<TenantSetting> {
  const response = await request.get<ApiResult<TenantSetting>>('/tenant/setting')
  return response.data.data
}

export async function updateInviteCode(inviteCode: string): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>('/tenant/setting/invite-code', { inviteCode })
  return response.data.data
}

/** 注册页校验邀请码有效性 */
export async function checkInviteCode(code: string): Promise<TenantSetting> {
  const response = await request.get<ApiResult<TenantSetting>>(`/tenant/invite/${encodeURIComponent(code)}`)
  return response.data.data
}

/** 启用中的角色列表（用户表单绑定角色） */
export interface RoleOption {
  id: string
  roleName: string
  roleCode: string
  tenantId?: string | null
}

export async function roleList(): Promise<RoleOption[]> {
  const response = await request.get<ApiResult<RoleOption[]>>('/role/list')
  return response.data.data ?? []
}

/** 全部菜单（扁平），角色授权树与角色分配用户使用 */
export async function menuList(): Promise<Row[]> {
  const response = await request.get<ApiResult<Row[]>>('/menu/list')
  return response.data.data ?? []
}

/** 当前用户可分配的菜单（角色授权弹窗候选；租户用户为自身已授权范围） */
export async function assignableMenus(): Promise<Row[]> {
  const response = await request.get<ApiResult<Row[]>>('/role/assignable-menus')
  return response.data.data ?? []
}

/** 平台超管按租户查询角色（租户维度角色管理，含已授权菜单ID） */
export async function rolesByTenant(tenantId: string): Promise<Row[]> {
  const response = await request.get<ApiResult<Row[]>>(`/role/by-tenant/${encodeURIComponent(tenantId)}`)
  return response.data.data ?? []
}

/** 分配用户穿梭框左侧候选人员（平台身份可按租户过滤；租户用户后端自动限本租户） */
export interface CandidateUser {
  id: string
  username: string
  nickname?: string | null
}

export async function candidateUsers(tenantId?: string): Promise<CandidateUser[]> {
  const response = await request.get<ApiResult<CandidateUser[]>>('/role/candidate-users', {
    params: tenantId ? { tenantId } : {},
  })
  return response.data.data ?? []
}

/** 某角色绑定的用户ID列表 */
export async function roleUserIds(roleId: string): Promise<string[]> {
  const response = await request.get<ApiResult<string[]>>(`/role/${roleId}/users`)
  return response.data.data ?? []
}

/** 全量替换角色的菜单授权 */
export async function assignRoleMenus(roleId: string, menuIds: string[]): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`/role/${roleId}/menus`, menuIds)
  return response.data.data
}

/** 全量替换角色的绑定用户 */
export async function assignRoleUsers(roleId: string, userIds: string[]): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`/role/${roleId}/users`, userIds)
  return response.data.data
}

// ===== 通知中心 =====

export interface NotificationItem {
  id: string
  title: string
  content?: string | null
  notifyType: 'INFO' | 'SUCCESS' | 'WARNING' | string
  bizType?: string | null
  bizId?: string | null
  readFlag: number
  gmtCreate?: string | null
}

/** 我的通知分页：readFlag 0 未读 / 1 已读 / 空 全部 */
export async function notificationPage(
  params: PageParams & { readFlag?: number },
): Promise<PageResult<NotificationItem>> {
  const response = await request.get<ApiResult<PageResult<NotificationItem>>>('/notification/page', { params })
  return response.data.data
}

export async function notificationUnreadCount(): Promise<number> {
  const response = await request.get<ApiResult<number>>('/notification/unread-count')
  return Number(response.data.data ?? 0)
}

export async function notificationMarkRead(id: string): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`/notification/${id}/read`)
  return response.data.data
}

export async function notificationMarkAllRead(): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>('/notification/read-all')
  return response.data.data
}

// ============ Token 额度管理 ============
export interface QuotaRow {
  id?: string | null
  userId: string
  username: string
  nickname?: string | null
  tenantId?: string | null
  tenantName?: string | null
  totalQuota: number
  availableQuota: number
  usedQuota: number
  gmtModified?: string | null
}

export interface QuotaLogRow {
  id: string
  userId: string
  username?: string | null
  changeType: number
  changeAmount: number
  beforeTotal: number
  afterTotal: number
  beforeAvailable: number
  afterAvailable: number
  operatorName?: string | null
  remark?: string | null
  gmtCreate: string
}

/** 人员额度分页：超管按 tenantId 过滤，租户用户由后端上下文隔离 */
export async function quotaPage(
  params: PageParams & { tenantId?: string; keyword?: string },
): Promise<PageResult<QuotaRow>> {
  const response = await request.get<ApiResult<PageResult<QuotaRow>>>('/quota', { params })
  return response.data.data
}

/** 调整额度：delta 正数增加，负数扣减 */
export async function quotaAdjust(userId: string, delta: number, remark?: string): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>('/quota/adjust', { userId, delta, remark })
  return response.data.data
}

/** 额度调整流水分页 */
export async function quotaLogs(
  params: PageParams & { userId?: string },
): Promise<PageResult<QuotaLogRow>> {
  const response = await request.get<ApiResult<PageResult<QuotaLogRow>>>('/quota/logs', { params })
  return response.data.data
}

// ===== AI 工具 =====

export interface ToolRow {
  id: string
  code: string
  name: string
  description?: string | null
  toolType: string
  endpoint?: string | null
  configJson?: string | null
  sortNo: number
  status: number
  requireConfirm: number
  gmtCreate: string
  gmtModified: string
}

/** 全部工具（工具管理页，按关键字/状态过滤） */
export async function toolList(params?: { keyword?: string; status?: number }): Promise<ToolRow[]> {
  const response = await request.get<ApiResult<ToolRow[]>>('/tool/list', { params })
  return response.data.data ?? []
}

/** 角色授权弹窗候选：平台身份全部启用工具，租户用户为本租户已分配工具 */
export async function assignableTools(): Promise<ToolRow[]> {
  const response = await request.get<ApiResult<ToolRow[]>>('/tool/assignable')
  return response.data.data ?? []
}

/** 某角色已授权的工具ID列表 */
export async function roleToolIds(roleId: string): Promise<string[]> {
  const response = await request.get<ApiResult<string[]>>(`/role/${roleId}/tools`)
  return response.data.data ?? []
}

/** 全量替换角色的工具授权 */
export async function assignRoleTools(roleId: string, toolIds: string[]): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`/role/${roleId}/tools`, toolIds)
  return response.data.data
}

/** 租户已分配的工具ID列表 */
export async function tenantToolIds(tenantId: string): Promise<string[]> {
  const response = await request.get<ApiResult<string[]>>(`/tool/tenant/${encodeURIComponent(tenantId)}`)
  return response.data.data ?? []
}

/** 超管全量替换租户的工具分配 */
export async function assignTenantTools(tenantId: string, toolIds: string[]): Promise<unknown> {
  const response = await request.put<ApiResult<unknown>>(`/tool/tenant/${encodeURIComponent(tenantId)}`, toolIds)
  return response.data.data
}

// ============ 试卷分析 ============

export interface ExamOption {
  key: string
  text: string
}

export interface ExamQuestion {
  id: string
  questionNo: number
  section?: string | null
  questionType?: string | null
  score?: number | string | null
  stem: string
  options?: ExamOption[] | null
  answer?: string | null
  analysis?: string | null
  knowledgePoints?: string[] | null
  difficulty?: string | null
}

export interface ExamPaperRow {
  id: string
  title: string
  fileName?: string | null
  sourceUrl?: string | null
  questionCount: number
  totalScore?: number | string | null
  status: number
  errorMessage?: string | null
  gmtCreate?: string | null
}

export interface ExamPaperDetail extends ExamPaperRow {
  sourceText?: string | null
  questions: ExamQuestion[]
}

export async function examPaperPage(
  params: PageParams & { keyword?: string; status?: number | null },
): Promise<PageResult<ExamPaperRow>> {
  const response = await request.get<ApiResult<PageResult<ExamPaperRow>>>('/edu/paper', { params })
  return response.data.data
}

export async function examPaperDetail(id: string): Promise<ExamPaperDetail> {
  const response = await request.get<ApiResult<ExamPaperDetail>>(`/edu/paper/${encodeURIComponent(id)}`)
  return response.data.data
}

export async function examPaperParse(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  const response = await request.post<ApiResult<string>>('/edu/paper/parse', form)
  return response.data.data
}

export async function examPaperRetry(id: string): Promise<boolean> {
  const response = await request.post<ApiResult<boolean>>(`/edu/paper/${encodeURIComponent(id)}/retry`)
  return response.data.data
}

export async function examPaperRemove(id: string): Promise<boolean> {
  const response = await request.delete<ApiResult<boolean>>(`/edu/paper/${encodeURIComponent(id)}`)
  return response.data.data
}

