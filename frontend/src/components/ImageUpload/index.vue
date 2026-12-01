<script setup lang="ts">
import { ElMessage, type UploadRequestOptions } from 'element-plus'
import { uploadImage } from '@/api/modules'
import { resolveImageUrl } from '@/utils/image'

defineOptions({ name: 'ImageUpload' })

withDefaults(defineProps<{
  modelValue?: string | null
  accept?: string
  disabled?: boolean
}>(), {
  modelValue: null,
  accept: 'image/jpeg,image/png,image/gif,image/webp,image/bmp',
  disabled: false,
})

const emit = defineEmits<{ 'update:modelValue': [value: string | null] }>()

const MAX_SIZE_MB = 5

async function httpRequest(options: UploadRequestOptions) {
  const file = options.file as File
  if (file.size / 1024 / 1024 > MAX_SIZE_MB) {
    ElMessage.error(`图片不能超过 ${MAX_SIZE_MB}MB`)
    return
  }
  try {
    const token = await uploadImage(file)
    emit('update:modelValue', token)
    ElMessage.success('图片已上传')
  } catch {
    // 请求层已提示
  }
}
</script>

<template>
  <div class="image-upload">
    <el-upload
      :show-file-list="false"
      :accept="accept"
      :http-request="httpRequest"
      :disabled="disabled"
    >
      <el-button size="small" :disabled="disabled">{{ modelValue ? 'REPLACE' : 'UPLOAD' }}</el-button>
    </el-upload>
    <el-image
      v-if="modelValue"
      :src="resolveImageUrl(modelValue)"
      fit="cover"
      class="image-upload__thumb"
    />
    <el-button
      v-if="modelValue && !disabled"
      type="danger"
      link
      size="small"
      @click="emit('update:modelValue', null)"
    >移除</el-button>
  </div>
</template>
