<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Message, Iphone } from '@element-plus/icons-vue'

import { emailLogin, sendEmailCode } from '@/api/auth'
import { getLearnerProfile } from '@/api/learner'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const codeLoading = ref(false)
const countdown = ref(0)
let timer = null

const form = reactive({
  email: '',
  code: ''
})

const rules = {
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入 6 位验证码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' }
  ]
}

function startCountdown() {
  countdown.value = 60
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearInterval(timer)
      timer = null
    }
  }, 1000)
}

async function handleSendCode() {
  if (!form.email || !/^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(form.email)) {
    ElMessage.warning('请先填写正确的邮箱地址')
    return
  }
  codeLoading.value = true
  try {
    await sendEmailCode(form.email)
    ElMessage.success('验证码已发送，若未配置 SMTP 可在后端控制台查看')
    startCountdown()
  } finally {
    codeLoading.value = false
  }
}

async function handleLogin() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const data = await emailLogin(form.email.trim(), form.code.trim())
    if (!data?.accessToken) {
      ElMessage.error('登录返回异常，请稍后重试')
      return
    }
    userStore.setLogin({
      accessToken: data.accessToken,
      user: { userId: data.userId, email: form.email.trim() }
    })
    // 拉取完整档案补全昵称/头像/积分（失败不阻塞进入）
    try {
      const profile = await getLearnerProfile()
      userStore.setUser({ ...userStore.userInfo, ...profile })
    } catch {
      /* 忽略档案加载失败 */
    }
    ElMessage.success('登录成功，开始刷题吧！')
    const redirect = route.query.redirect
    router.replace(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : '/')
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <div class="login-page">
    <!-- 装饰气泡 -->
    <div class="bubble bubble--1" />
    <div class="bubble bubble--2" />
    <div class="bubble bubble--3" />

    <div class="login-card lx-card">
      <div class="login-brand">
        <div class="login-logo">📝</div>
        <h1 class="login-title">灵犀刷题</h1>
        <p class="login-slogan">每天刷一点，上岸稳一点</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        size="large"
        label-position="top"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="email">
          <el-input
            v-model="form.email"
            placeholder="请输入邮箱"
            type="email"
            maxlength="80"
            :prefix-icon="Message"
            clearable
          />
        </el-form-item>

        <el-form-item prop="code">
          <div class="code-row">
            <el-input
              v-model="form.code"
              placeholder="6 位邮箱验证码"
              maxlength="6"
              :prefix-icon="Iphone"
              inputmode="numeric"
            />
            <el-button
              class="code-btn"
              :loading="codeLoading"
              :disabled="countdown > 0"
              @click="handleSendCode"
            >
              {{ countdown > 0 ? `${countdown}s 后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="login-btn"
          :loading="loading"
          @click="handleLogin"
        >
          登 录 / 自动注册
        </el-button>
      </el-form>

      <p class="login-tip">
        未注册的邮箱验证通过后将自动创建账号，无需单独注册
      </p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px 18px;
  overflow: hidden;
  background: linear-gradient(160deg, #00a1d6 0%, #4fc3e8 38%, #fb7299 100%);
}

.bubble {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  pointer-events: none;
}
.bubble--1 {
  width: 260px;
  height: 260px;
  top: -80px;
  left: -70px;
}
.bubble--2 {
  width: 180px;
  height: 180px;
  right: -50px;
  top: 18%;
}
.bubble--3 {
  width: 220px;
  height: 220px;
  bottom: -90px;
  left: 12%;
}

.login-card {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 400px;
  padding: 34px 26px 28px;
  border-radius: 22px;
  box-shadow: 0 18px 60px rgba(0, 60, 90, 0.22);
}

.login-brand {
  text-align: center;
  margin-bottom: 24px;
}

.login-logo {
  font-size: 52px;
  line-height: 1;
  margin-bottom: 10px;
}

.login-title {
  margin: 0;
  font-size: 28px;
  font-weight: 800;
  letter-spacing: 2px;
  background: linear-gradient(90deg, var(--brand-blue), var(--brand-pink));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.login-slogan {
  margin: 8px 0 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.code-row {
  display: flex;
  gap: 10px;
  width: 100%;
}

.code-btn {
  flex-shrink: 0;
  width: 128px;
  font-weight: 600;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
  height: 46px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 4px;
  border-radius: 12px;
  background: linear-gradient(90deg, var(--brand-blue), #35b6e0);
  border: none;
}

.login-tip {
  margin: 16px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-secondary);
  text-align: center;
}

@media (min-width: 900px) {
  .login-card {
    padding: 42px 40px 34px;
  }
}
</style>
