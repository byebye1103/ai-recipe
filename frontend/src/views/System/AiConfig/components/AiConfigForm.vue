<script setup lang="ts">
// AI 模型配置表单内容：按分区描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import type { DictOption } from '@/types/api'
import { dictValue } from '@/utils/dict'
import type { AiConfigRow } from '../model'

defineOptions({ name: 'AiConfigForm' })

defineProps<{
  form: AiConfigRow
  errors: Record<string, string>
  editing: boolean
  modelTypeOptions: DictOption[]
  statusOptions: DictOption[]
  yesNoOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="112px" :disabled="readonly" class="ai-config-form">
    <section class="form-section">
      <div class="form-section__title">基础信息</div>
      <el-row :gutter="16">
        <el-col v-if="!editing" :span="12">
          <el-form-item label="配置编码" required :error="errors.configCode">
            <el-input v-model="form.configCode" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="配置名称" required :error="errors.configName">
            <el-input v-model="form.configName" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="供应商编码" required :error="errors.providerCode">
            <el-input v-model="form.providerCode" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="模型类型" required :error="errors.modelType">
            <el-select v-model="form.modelType" style="width: 100%">
              <el-option v-for="option in modelTypeOptions" :key="option.value" :label="option.label" :value="dictValue(option)" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="模型名称" required :error="errors.modelName">
            <el-input v-model="form.modelName" />
          </el-form-item>
        </el-col>
      </el-row>
    </section>

    <el-divider />

    <section class="form-section">
      <div class="form-section__title">接口与凭据</div>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item label="API 地址"><el-input v-model="form.baseUrl" /></el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="API Key"><el-input v-model="form.apiKeyCiphertext" type="password" show-password /></el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="密钥末四位"><el-input v-model="form.apiKeyLast4" /></el-form-item>
        </el-col>
      </el-row>
    </section>

    <el-divider />

    <section class="form-section">
      <div class="form-section__title">生成参数</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="温度"><el-input v-model="form.temperature" type="number" /></el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="Top P"><el-input v-model="form.topP" type="number" /></el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="最大 Token"><el-input v-model="form.maxTokens" type="number" :min="0" /></el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="超时(秒)"><el-input v-model="form.timeoutSeconds" type="number" :min="0" /></el-form-item>
        </el-col>
      </el-row>
    </section>

    <el-divider />

    <section class="form-section">
      <div class="form-section__title">输出与状态</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="默认配置">
            <el-select v-model="form.isDefault" style="width: 100%">
              <el-option v-for="option in yesNoOptions" :key="option.value" :label="option.label" :value="dictValue(option)" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="option in statusOptions" :key="option.value" :label="option.label" :value="dictValue(option)" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="扩展配置 JSON">
            <el-input v-model="form.extraConfig" type="textarea" :rows="3" placeholder="{}" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
        </el-col>
      </el-row>
    </section>
  </el-form>
</template>
