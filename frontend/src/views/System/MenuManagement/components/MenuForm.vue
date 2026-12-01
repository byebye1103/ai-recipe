<script setup lang="ts">
// 菜单表单内容：只描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import type { DictOption } from '@/types/api'
import { iconLabel, iconOf } from '@/config/icons'
import { dictValue } from '@/utils/dict'
import type { MenuItemDto } from '@/stores/menu'
import type { SelectOption } from '../model'

defineOptions({ name: 'MenuForm' })

defineProps<{
  form: Omit<MenuItemDto, 'id'>
  editing: boolean
  parentOptions: SelectOption[]
  componentOptions: SelectOption[]
  iconNames: string[]
  visibleOptions: DictOption[]
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
    <el-form-item label="上级菜单">
      <el-select v-model="form.parentId" placeholder="顶级菜单" clearable style="width: 100%">
        <el-option v-for="option in parentOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
    </el-form-item>
    <el-form-item label="菜单名称" required><el-input v-model="form.name" /></el-form-item>
    <el-form-item label="菜单类型">
      <el-radio-group v-model="form.menuType">
        <el-radio value="M">目录</el-radio>
        <el-radio value="C">页面</el-radio>
        <el-radio value="F">按钮</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item label="权限标识">
      <el-input v-model="form.perms" placeholder="如 system:user:remove，按钮型菜单使用" />
    </el-form-item>
    <el-form-item label="路由地址" required><el-input v-model="form.path" /></el-form-item>
    <el-form-item v-if="form.menuType !== 'F'" label="图标">
      <el-select v-model="form.icon" style="width: 100%">
        <el-option v-for="name in iconNames" :key="name" :label="iconLabel(name)" :value="name">
          <div class="menu-icon-option">
            <el-icon><component :is="iconOf(name)" /></el-icon>
            <span>{{ iconLabel(name) }}</span>
          </div>
        </el-option>
      </el-select>
    </el-form-item>
    <el-form-item v-if="form.menuType !== 'F'" label="页面组件">
      <el-select v-model="form.component" style="width: 100%">
        <el-option v-for="option in componentOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
    </el-form-item>
    <el-form-item label="路由元信息">
      <el-input v-model="form.routeMeta" placeholder='如 {"readonly":true}，详情页使用' />
    </el-form-item>
    <el-form-item label="显示排序"><el-input v-model="form.sortNo" type="number" :min="0" /></el-form-item>
    <el-form-item label="显示状态">
      <el-select v-model="form.visible" style="width: 100%">
        <el-option v-for="option in visibleOptions" :key="option.value" :label="option.label"
                   :value="dictValue(option)" />
      </el-select>
    </el-form-item>
    <el-form-item label="菜单状态">
      <el-select v-model="form.status" style="width: 100%">
        <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                   :value="dictValue(option)" />
      </el-select>
    </el-form-item>
  </el-form>
</template>

<style scoped>
.menu-icon-option {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
</style>
