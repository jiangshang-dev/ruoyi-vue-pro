<script setup>
import { computed, nextTick, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Close, Promotion, MagicStick, ChatDotRound, RefreshLeft } from '@element-plus/icons-vue'

import { createAiSession, getUsableAgents, sendAiMessageStream } from '@/api/ai'
import { useUserStore } from '@/store/user'

/**
 * 问小灵AI —— 前台 AI 助手
 * 直接复用 yudao 已封装的 AI Agent 平台：可用 Agent、我的会话、流式消息。
 */
const props = defineProps({
  // 当前题目上下文（答题/答案页传入），开启「讲讲这道题」快捷提问
  questionContext: { type: String, default: '' },
  // 移动端底部安全距离，答题页有独立操作条时传更大值避免遮挡
  bottomOffset: { type: String, default: '' },
  // 悬浮入口左右位置：答题页右侧有答题卡，改为左侧避免遮住提交按钮
  align: { type: String, default: 'right' }
})

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const visible = ref(false)
const loadingAgents = ref(false)
const agents = ref([])
const currentAgentId = ref(0)

const messages = ref([])
const input = ref('')
const sending = ref(false)
const listRef = ref(null)
let controller = null
// 每个 Agent 复用同一个会话，切换 Agent 或新对话时重置
const sessionMap = reactive({})

const currentAgent = computed(
  () => agents.value.find((item) => item.id === currentAgentId.value) || null
)
const presetQuestions = computed(() => currentAgent.value?.presetQuestions || [])
const welcomeMessage = computed(
  () => currentAgent.value?.welcomeMessage || '你好，我是问小灵AI，刷题遇到问题随时问我～'
)
const hasMessages = computed(() => messages.value.length > 0)

function openPanel() {
  if (!userStore.isLogin) {
    ElMessage.warning('登录后即可使用问小灵AI')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  visible.value = true
  if (!agents.value.length) {
    loadAgents()
  }
}

function closePanel() {
  stopGenerating()
  visible.value = false
}

async function loadAgents() {
  loadingAgents.value = true
  try {
    const list = await getUsableAgents()
    agents.value = Array.isArray(list) ? list : []
    if (agents.value.length && !currentAgentId.value) {
      currentAgentId.value = agents.value[0].id
    }
  } catch {
    agents.value = []
  } finally {
    loadingAgents.value = false
  }
}

function switchAgent(id) {
  if (id === currentAgentId.value) return
  stopGenerating()
  currentAgentId.value = id
  messages.value = []
}

/** 滚动到最新消息 */
async function scrollToBottom() {
  await nextTick()
  const el = listRef.value
  if (el) el.scrollTop = el.scrollHeight
}

async function ensureSession() {
  if (!currentAgent.value) throw new Error('暂无可用 AI 助手')
  const cached = sessionMap[currentAgentId.value]
  if (cached) return cached
  const sessionId = await createAiSession(currentAgentId.value)
  sessionMap[currentAgentId.value] = sessionId
  return sessionId
}

function stopGenerating() {
  if (controller) {
    controller.abort()
    controller = null
  }
  sending.value = false
}

async function send(text) {
  const content = (text ?? input.value).trim()
  if (!content || sending.value) return
  if (!currentAgent.value) {
    ElMessage.warning('管理员还未配置可用的 AI 助手')
    return
  }
  input.value = ''
  messages.value.push({ role: 'user', content })
  const assistant = { role: 'assistant', content: '', error: '', streaming: true }
  messages.value.push(assistant)
  scrollToBottom()

  sending.value = true
  controller = new AbortController()
  try {
    const sessionId = await ensureSession()
    await sendAiMessageStream({
      sessionId,
      content,
      signal: controller.signal,
      onEvent: (event, data) => {
        if (event === 'delta' && data?.text) {
          assistant.content += data.text
          scrollToBottom()
        } else if (event === 'error') {
          assistant.error = typeof data === 'string' ? data : data?.message || 'AI 生成失败'
        }
      }
    })
  } catch (e) {
    if (e?.name !== 'AbortError') {
      assistant.error = e?.message || 'AI 服务暂时不可用'
      // 会话可能已失效（如过期），下次重新创建
      delete sessionMap[currentAgentId.value]
    }
  } finally {
    assistant.streaming = false
    sending.value = false
    controller = null
    scrollToBottom()
  }
}

function sendPreset(question) {
  send(question)
}

/** 针对当前题目提问（答题/答案页） */
function askAboutQuestion() {
  if (!props.questionContext) return
  send(`请帮我讲讲这道题，说明考点和解题思路：\n${props.questionContext}`)
}

function newChat() {
  stopGenerating()
  delete sessionMap[currentAgentId.value]
  messages.value = []
  input.value = ''
}

// 关闭面板时中断流式请求，避免后台继续消耗
watch(visible, (val) => {
  if (!val) stopGenerating()
})

onBeforeUnmount(stopGenerating)
</script>

<template>
  <!-- 悬浮入口：底部右侧，「问小灵AI」 -->
  <button
    v-if="!visible"
    type="button"
    class="ai-fab"
    :class="{ 'is-left': align === 'left' }"
    :style="bottomOffset ? { '--ai-fab-bottom': bottomOffset } : null"
    aria-label="问小灵AI"
    @click="openPanel"
  >
    <span class="ai-fab__icon"><el-icon :size="18"><MagicStick /></el-icon></span>
    <span class="ai-fab__text">问小灵AI</span>
  </button>

  <!-- 对话面板 -->
  <transition name="ai-panel">
    <div v-if="visible" class="ai-panel" role="dialog" aria-label="问小灵AI">
      <header class="ai-panel__head">
        <div class="ai-avatar"><el-icon :size="18"><MagicStick /></el-icon></div>
        <div class="ai-title">
          <span class="ai-title__name">问小灵AI</span>
          <span class="ai-title__desc">{{ currentAgent?.name || '你的刷题助手' }}</span>
        </div>
        <el-button text circle class="ai-head-btn" title="新对话" @click="newChat">
          <el-icon><RefreshLeft /></el-icon>
        </el-button>
        <el-button text circle class="ai-head-btn" title="关闭" @click="closePanel">
          <el-icon><Close /></el-icon>
        </el-button>
      </header>

      <!-- 多 Agent 时可切换 -->
      <div v-if="agents.length > 1" class="ai-agents">
        <button
          v-for="agent in agents"
          :key="agent.id"
          type="button"
          class="ai-agent-chip"
          :class="{ 'is-active': agent.id === currentAgentId }"
          @click="switchAgent(agent.id)"
        >
          {{ agent.name }}
        </button>
      </div>

      <div ref="listRef" class="ai-body">
        <div v-if="loadingAgents" class="ai-loading">正在连接 AI 助手…</div>

        <template v-else-if="!agents.length">
          <div class="ai-empty">
            <el-icon :size="34"><ChatDotRound /></el-icon>
            <p>管理员还未上架可用的 AI 助手</p>
            <span>请先在后台「AI Agent 平台 → Agent 配置」创建并公开 Agent</span>
          </div>
        </template>

        <template v-else>
          <!-- 欢迎语 + 预设问题 -->
          <div v-if="!hasMessages" class="ai-welcome">
            <div class="ai-bubble is-assistant">{{ welcomeMessage }}</div>
            <div v-if="questionContext" class="ai-quick">
              <button type="button" class="ai-quick__item" @click="askAboutQuestion">
                <el-icon><MagicStick /></el-icon> 讲讲这道题
              </button>
            </div>
            <div v-if="presetQuestions.length" class="ai-quick">
              <button
                v-for="(question, index) in presetQuestions"
                :key="index"
                type="button"
                class="ai-quick__item"
                @click="sendPreset(question)"
              >
                {{ question }}
              </button>
            </div>
          </div>

          <div v-for="(message, index) in messages" :key="index" class="ai-row" :class="`is-${message.role}`">
            <div class="ai-bubble" :class="`is-${message.role}`">
              <template v-if="message.content">{{ message.content }}</template>
              <span v-else-if="message.streaming" class="ai-typing"><i></i><i></i><i></i></span>
              <span v-if="message.error" class="ai-error">{{ message.error }}</span>
            </div>
          </div>
        </template>
      </div>

      <footer class="ai-foot">
        <el-input
          v-model="input"
          type="textarea"
          :rows="1"
          :autosize="{ minRows: 1, maxRows: 4 }"
          resize="none"
          placeholder="问我任何学习问题，Enter 发送"
          :disabled="!agents.length"
          @keydown.enter.exact.prevent="send()"
        />
        <el-button
          v-if="sending"
          class="ai-send"
          round
          @click="stopGenerating"
        >
          停止
        </el-button>
        <el-button
          v-else
          class="ai-send"
          type="primary"
          round
          :disabled="!input.trim() || !agents.length"
          @click="send()"
        >
          <el-icon class="el-icon--left"><Promotion /></el-icon>发送
        </el-button>
      </footer>
    </div>
  </transition>
</template>

<style scoped>
/* ---------- 悬浮入口 ---------- */
.ai-fab {
  position: fixed;
  right: 18px;
  bottom: var(--ai-fab-bottom, calc(var(--tabbar-height, 56px) + env(safe-area-inset-bottom, 0px) + 16px));
  z-index: 900;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 9px 15px 9px 9px;
  border: none;
  border-radius: 999px;
  color: #fff;
  background: linear-gradient(120deg, #00a1d6 0%, #6a7cff 55%, #fb7299 100%);
  box-shadow: 0 8px 22px rgba(0, 161, 214, 0.35);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.ai-fab:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 26px rgba(0, 161, 214, 0.42);
}
.ai-fab.is-left {
  left: 18px;
  right: auto;
}
.ai-fab__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.22);
}
.ai-fab__text {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.3px;
}

/* ---------- 面板 ---------- */
.ai-panel {
  position: fixed;
  z-index: 950;
  display: flex;
  flex-direction: column;
  left: 0;
  right: 0;
  bottom: 0;
  height: 86vh;
  background: #fff;
  border-radius: 20px 20px 0 0;
  box-shadow: 0 -8px 32px rgba(0, 0, 0, 0.18);
  overflow: hidden;
}

.ai-panel__head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  background: linear-gradient(120deg, #eaf8ff 0%, #f3f0ff 100%);
  border-bottom: 1px solid var(--border-color);
}
.ai-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  color: #fff;
  background: linear-gradient(135deg, #00a1d6, #fb7299);
}
.ai-title {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.ai-title__name {
  font-size: 15px;
  font-weight: 800;
  color: var(--text-primary);
}
.ai-title__desc {
  font-size: 11.5px;
  color: var(--text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ai-head-btn {
  color: var(--text-regular);
}

.ai-agents {
  display: flex;
  gap: 8px;
  padding: 10px 14px 0;
  overflow-x: auto;
}
.ai-agent-chip {
  flex-shrink: 0;
  padding: 5px 12px;
  font-size: 12.5px;
  color: var(--text-regular);
  background: #f4f5f7;
  border: 1px solid transparent;
  border-radius: 999px;
  cursor: pointer;
}
.ai-agent-chip.is-active {
  color: var(--brand-blue);
  font-weight: 700;
  background: var(--brand-blue-light);
  border-color: var(--brand-blue);
}

.ai-body {
  flex: 1;
  padding: 14px;
  overflow-y: auto;
  background: #f7f8fa;
}

.ai-loading {
  padding: 30px 0;
  text-align: center;
  font-size: 13px;
  color: var(--text-secondary);
}

.ai-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 48px 24px;
  text-align: center;
  color: var(--text-secondary);
}
.ai-empty p {
  margin: 6px 0 0;
  font-size: 14px;
  font-weight: 700;
  color: var(--text-regular);
}
.ai-empty span {
  font-size: 12px;
  line-height: 1.6;
}

.ai-welcome {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.ai-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.ai-quick__item {
  padding: 7px 12px;
  font-size: 12.5px;
  color: var(--brand-blue);
  background: #fff;
  border: 1px solid #d6ecf8;
  border-radius: 12px;
  cursor: pointer;
  text-align: left;
}
.ai-quick__item:hover {
  background: var(--brand-blue-light);
}

.ai-row {
  display: flex;
  margin-bottom: 10px;
}
.ai-row.is-user {
  justify-content: flex-end;
}

.ai-bubble {
  max-width: 86%;
  padding: 10px 13px;
  font-size: 13.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  border-radius: 14px;
}
.ai-bubble.is-assistant {
  background: #fff;
  color: var(--text-primary);
  border-top-left-radius: 4px;
  box-shadow: 0 2px 8px rgba(31, 35, 41, 0.06);
}
.ai-bubble.is-user {
  background: linear-gradient(120deg, #00a1d6, #35b6e0);
  color: #fff;
  border-top-right-radius: 4px;
}
.ai-error {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-color-danger);
}

/* 等待首字时的打字动画 */
.ai-typing {
  display: inline-flex;
  gap: 4px;
  align-items: center;
  height: 16px;
}
.ai-typing i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c0c4cc;
  animation: ai-blink 1.1s infinite ease-in-out;
}
.ai-typing i:nth-child(2) {
  animation-delay: 0.18s;
}
.ai-typing i:nth-child(3) {
  animation-delay: 0.36s;
}
@keyframes ai-blink {
  0%, 80%, 100% { opacity: 0.3; }
  40% { opacity: 1; }
}

.ai-foot {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom, 0px));
  background: #fff;
  border-top: 1px solid var(--border-color);
}
.ai-foot :deep(.el-textarea__inner) {
  border-radius: 14px;
  background: #f7f8fa;
  box-shadow: none;
}
.ai-send {
  flex-shrink: 0;
  margin-bottom: 1px;
}

/* 面板弹出动画 */
.ai-panel-enter-active,
.ai-panel-leave-active {
  transition: transform 0.22s ease, opacity 0.22s ease;
}
.ai-panel-enter-from,
.ai-panel-leave-to {
  transform: translateY(24px);
  opacity: 0;
}

/* ---------- PC ---------- */
@media (min-width: 900px) {
  .ai-fab {
    right: 26px;
    bottom: 26px;
  }
  .ai-panel {
    left: auto;
    right: 26px;
    bottom: 26px;
    width: 400px;
    height: min(640px, calc(100vh - 120px));
    border-radius: 20px;
  }
  .ai-panel-enter-from,
  .ai-panel-leave-to {
    transform: translateY(16px) scale(0.98);
  }
}
</style>
