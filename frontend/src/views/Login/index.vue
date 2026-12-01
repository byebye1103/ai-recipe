<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { captcha, login, register } from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { ensureMenus, firstMenuPath } from '@/router'
import { useToast } from '@/composables/useToast'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const notificationStore = useNotificationStore()
const toast = useToast()

const loading = ref(false)
const isRegister = ref(false)
const needCaptcha = ref(false)
const locked = ref(false)
const captchaCode = ref('')
const captchaData = ref<{ captchaId: string; image: string } | null>(null)
const form = reactive({ username: '', password: '', inviteCode: '' })

async function loadCaptcha() {
  try {
    captchaData.value = await captcha()
    captchaCode.value = ''
  } catch {
    // 请求层已提示
  }
}

async function submit() {
  if (loading.value || locked.value) return
  loading.value = true
  try {
    if (isRegister.value) {
      await register(form.username, form.password, form.inviteCode.trim() || undefined)
    }
    const token = await login(
      form.username,
      form.password,
      needCaptcha.value ? captchaData.value?.captchaId : undefined,
      needCaptcha.value ? captchaCode.value : undefined,
    )
    auth.setToken(token)
    void auth.loadProfile()
    notificationStore.connect(token)
    await ensureMenus(true)
    const home = firstMenuPath()
    if (!home) {
      auth.logout()
      notificationStore.disconnect()
      toast.error('当前账号未分配菜单权限，请联系管理员')
      return
    }
    toast.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : home
    await router.push(redirect)
  } catch (error) {
    const failure = error as Error & { code?: number }
    if (failure.code === 428) {
      needCaptcha.value = true
      await loadCaptcha()
    } else if (failure.code === 429) {
      locked.value = true
    } else if (needCaptcha.value && failure.message.includes('验证码')) {
      await loadCaptcha()
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth">
    <section class="auth__showcase">
      <div class="auth__brand">
        <span class="auth__brandmark">Z</span>
        <span>ZAOTAI / RECIPE STUDIO</span>
      </div>

      <div class="auth__hero">
        <div class="auth__serial"><span class="eyebrow">CONTROL ACCESS / 001</span></div>
        <h1 class="auth__title">RECIPE<span>OPS CONSOLE</span></h1>
      </div>

      <div class="auth__foot mono">
        <span>ZAOTAI SYSTEMS</span>
        <span>SECURE / 2026</span>
      </div>
    </section>

    <section class="auth__panel">
      <el-form class="auth__form" :model="form" label-position="top" @submit.prevent="submit">
        <div class="auth__heading">
          <span class="eyebrow">{{ isRegister ? 'NEW ACCOUNT / 002' : 'SIGN IN / 002' }}</span>
          <h2>{{ isRegister ? '创建账号' : '账号登录' }}</h2>
        </div>

        <div class="auth__fields">
          <el-form-item label="用户名" required>
            <el-input v-model="form.username" v-focus placeholder="至少 4 位" :disabled="locked" />
          </el-form-item>
          <el-form-item label="密码" required>
            <el-input v-model="form.password" type="password" show-password placeholder="至少 4 位" :disabled="locked" />
          </el-form-item>
          <el-form-item v-if="isRegister" label="邀请码">
            <el-input v-model="form.inviteCode" placeholder="选填，企业邀请码加入对应租户" :disabled="locked" />
          </el-form-item>
          <el-form-item v-if="needCaptcha" label="图形验证码" required>
            <div class="auth__captcha">
              <el-input v-model="captchaCode" placeholder="输入右侧字符" :disabled="locked" />
              <el-image v-if="captchaData" :src="captchaData.image" alt="点击刷新验证码" title="点击刷新" @click="loadCaptcha" />
            </div>
          </el-form-item>
          <el-alert v-if="locked" type="error" :closable="false" title="登录失败次数过多，账号已锁定 10 分钟" />
          <el-button type="primary" native-type="submit" size="large" :loading="loading" :disabled="locked" style="width: 100%">
            {{ isRegister ? '注册并登录' : '登录' }}
          </el-button>
        </div>

        <div class="auth__switch">
          <el-button link type="primary" @click="isRegister = !isRegister">
            {{ isRegister ? '已有账号，去登录' : '没有账号，去注册' }}
          </el-button>
        </div>
      </el-form>
    </section>
  </div>
</template>
