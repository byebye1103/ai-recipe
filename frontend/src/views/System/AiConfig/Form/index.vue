<script setup lang="ts">
// AI 模型配置 新增 / 编辑页
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import AiConfigForm from '../components/AiConfigForm.vue'
import type { AiConfigRow } from '../model'

const dict = useDictOptions(['COMMON_STATUS', 'AI_MODEL_TYPE', 'YES_NO'])

const crud = useCrudForm<AiConfigRow>({
  path: '/ai/config',
  defaultForm: () => ({
    modelType: 1,
    temperature: 0.7,
    topP: 1,
    maxTokens: 2048,
    timeoutSeconds: 60,
    isDefault: 0,
    status: 1,
  }),
  createOnly: ['configCode'],
  jsonFields: ['extraConfig'],
  validate: (form, editing) => validateRequired(form, [
    { key: 'configCode', label: '配置编码', createOnly: true },
    { key: 'configName', label: '配置名称' },
    { key: 'providerCode', label: '供应商编码' },
    { key: 'modelType', label: '模型类型' },
    { key: 'modelName', label: '模型名称' },
  ], editing),
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '配置详情' : editing ? '编辑 AI 模型配置' : '新增 AI 模型配置'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <AiConfigForm
      :form="form"
      :errors="errors"
      :editing="editing"
      :readonly="readonly"
      :model-type-options="dict.optionsOf('AI_MODEL_TYPE')"
      :status-options="dict.optionsOf('COMMON_STATUS')"
      :yes-no-options="dict.optionsOf('YES_NO')"
    />

    <template #aside>
      <div class="config-aside">
        <div class="config-aside__head">
          <span class="eyebrow">CURRENT CONFIG</span>
          <h3>{{ form.configName || '未命名配置' }}</h3>
          <p>{{ form.configCode || '尚未填写配置编码' }}</p>
        </div>

        <dl class="config-aside__facts">
          <div><dt>模型</dt><dd>{{ form.modelName || '—' }}</dd></div>
          <div><dt>供应商</dt><dd>{{ form.providerCode || '—' }}</dd></div>
          <div><dt>温度 / Top P</dt><dd>{{ form.temperature }} / {{ form.topP }}</dd></div>
          <div><dt>最大 Token</dt><dd>{{ form.maxTokens }}</dd></div>
          <div><dt>超时</dt><dd>{{ form.timeoutSeconds }} 秒</dd></div>
          <div>
            <dt>状态</dt>
            <dd>
              <el-tag :type="dict.tagOf('COMMON_STATUS', form.status)" size="small">
                {{ dict.labelOf('COMMON_STATUS', form.status) }}
              </el-tag>
            </dd>
          </div>
        </dl>
      </div>
    </template>
  </FormPageShell>
</template>
