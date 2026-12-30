<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  ArrowRight,
  Clock,
  Flag,
  Grid,
  Loading,
  CircleCheckFilled,
  Check,
  Close,
  Document
} from '@element-plus/icons-vue'

import {
  createExamRecord,
  getRecordDetail,
  saveAnswer,
  submitRecord
} from '@/api/record'
import { questionTypeLabel, questionTypeTag, formatSeconds } from '@/utils/exam-dict'

const route = useRoute()
const router = useRouter()

const pageLoading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const detail = ref(null)

const currentId = ref(0)
const formModel = reactive({})
const markedMap = reactive({})
const saveState = reactive({})

const elapsed = ref(0)
const remainSeconds = ref(undefined)
let timer = null
let questionEnterAt = Date.now()
let debounceTimer = null

const paletteVisible = ref(false)

const recordId = computed(() => Number(route.query.recordId || 0))
const paperId = computed(() => Number(route.query.paperId || 0))

const sortedAnswers = computed(() =>
  [...(detail.value?.answers || [])].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))
)

// 排除案例材料容器题（type=5），与 AnswerDialog 一致
const answerableList = computed(() =>
  sortedAnswers.value.filter((item) => item.questionType !== 5)
)

const currentAnswer = computed(() =>
  sortedAnswers.value.find((item) => item.id === currentId.value)
)

const currentIndex = computed(() =>
  answerableList.value.findIndex((item) => item.id === currentId.value)
)

const singleModel = computed({
  get: () => (currentAnswer.value ? formModel[currentAnswer.value.questionId] || '' : ''),
  set: (val) => {
    if (currentAnswer.value) formModel[currentAnswer.value.questionId] = val
  }
})

const multiModel = computed({
  get: () => {
    const v = currentAnswer.value ? formModel[currentAnswer.value.questionId] : []
    return Array.isArray(v) ? v : []
  },
  set: (val) => {
    if (currentAnswer.value) formModel[currentAnswer.value.questionId] = val
  }
})

const fillModel = computed({
  get: () => {
    const v = currentAnswer.value ? formModel[currentAnswer.value.questionId] : []
    return Array.isArray(v) ? v : []
  },
  set: (val) => {
    if (currentAnswer.value) formModel[currentAnswer.value.questionId] = val
  }
})

const parentMaterial = computed(() => {
  const cur = currentAnswer.value
  if (!cur?.parentQuestionId) return undefined
  return sortedAnswers.value.find((item) => item.questionId === cur.parentQuestionId)
})

const answeredCount = computed(() =>
  answerableList.value.filter((item) => isAnswered(item)).length
)

const markedCount = computed(
  () => Object.values(markedMap).filter(Boolean).length
)

const progressPercent = computed(() => {
  if (!answerableList.value.length) return 0
  return Math.round(((currentIndex.value + 1) / answerableList.value.length) * 100)
})

function countBlanks(content) {
  if (!content) return 1
  const matches = content.match(/_{2,}|（\s*）|\(\s*\)|【\s*】/g)
  return matches && matches.length > 0 ? matches.length : 1
}

function parseChoiceArray(userAnswer) {
  if (!userAnswer) return []
  return Array.from(new Set((userAnswer.toUpperCase().match(/[A-Z]/g) || [])))
}

function judgeOptions(answer) {
  if (answer.options && answer.options.length > 0) return answer.options
  return [
    { optionKey: 'T', content: '正确' },
    { optionKey: 'F', content: '错误' }
  ]
}

function initFormModel() {
  Object.keys(formModel).forEach((key) => delete formModel[key])
  Object.keys(markedMap).forEach((key) => delete markedMap[key])
  sortedAnswers.value.forEach((answer) => {
    markedMap[answer.questionId] = !!answer.marked
    if (answer.questionType === 2) {
      formModel[answer.questionId] = parseChoiceArray(answer.userAnswer)
    } else if (answer.questionType === 4) {
      const blanks = countBlanks(answer.questionContent)
      const arr = answer.userAnswer
        ? answer.userAnswer.split('||').map((s) => s.trim())
        : []
      formModel[answer.questionId] = Array.from({ length: blanks }, (_, i) => arr[i] || '')
    } else {
      formModel[answer.questionId] = answer.userAnswer || ''
    }
  })
}

function isAnswered(answer) {
  const value = formModel[answer.questionId]
  if (Array.isArray(value)) {
    return value.some((item) => (item || '').toString().trim() !== '')
  }
  return value !== undefined && value !== null && String(value).trim() !== ''
}

function buildUserAnswer(answer) {
  const value = formModel[answer.questionId]
  if (answer.questionType === 2 && Array.isArray(value)) {
    return [...value].sort().join('')
  }
  if (answer.questionType === 4 && Array.isArray(value)) {
    return value.map((item) => (item || '').trim()).join('||')
  }
  return value === undefined || value === null ? '' : String(value)
}

async function persistAnswer(answer) {
  const target = answer || currentAnswer.value
  if (!target || !detail.value) return
  saveState[target.questionId] = 'saving'
  try {
    const now = Date.now()
    const duration = Math.max(1, Math.round((now - questionEnterAt) / 1000))
    await saveAnswer({
      recordId: detail.value.record.id,
      questionId: target.questionId,
      userAnswer: buildUserAnswer(target),
      marked: !!markedMap[target.questionId],
      duration
    })
    saveState[target.questionId] = 'saved'
    questionEnterAt = now
  } catch {
    saveState[target.questionId] = ''
  }
}

function scheduleAutoSave() {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => {
    persistAnswer()
  }, 800)
}

async function toggleMark() {
  const cur = currentAnswer.value
  if (!cur) return
  markedMap[cur.questionId] = !markedMap[cur.questionId]
  await persistAnswer(cur)
}

async function goQuestion(answer) {
  if (!answer || answer.id === currentId.value) {
    paletteVisible.value = false
    return
  }
  await persistAnswer()
  currentId.value = answer.id
  questionEnterAt = Date.now()
  paletteVisible.value = false
  window.scrollTo({ top: 0 })
}

async function handlePrev() {
  if (currentIndex.value > 0) {
    await goQuestion(answerableList.value[currentIndex.value - 1])
  }
}

async function handleNext() {
  if (currentIndex.value < answerableList.value.length - 1) {
    await goQuestion(answerableList.value[currentIndex.value + 1])
  }
}

function startTimer() {
  stopTimer()
  elapsed.value = detail.value?.record?.duration || 0
  if (detail.value?.record?.deadlineTime) {
    const deadline = new Date(detail.value.record.deadlineTime).getTime()
    remainSeconds.value = Math.max(0, Math.floor((deadline - Date.now()) / 1000))
  } else {
    remainSeconds.value = undefined
  }
  timer = setInterval(() => {
    elapsed.value += 1
    if (remainSeconds.value !== undefined) {
      remainSeconds.value -= 1
      if (remainSeconds.value <= 0) {
        stopTimer()
        ElMessage.warning('考试时间已到，系统自动交卷')
        handleSubmit(true)
      }
    }
  }, 1000)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  if (debounceTimer) {
    clearTimeout(debounceTimer)
    debounceTimer = null
  }
}

async function handleSubmit(auto = false) {
  if (!detail.value || submitting.value) return
  const unanswered = answerableList.value.length - answeredCount.value
  if (!auto) {
    try {
      await ElMessageBox.confirm(
        unanswered > 0
          ? `还有 ${unanswered} 道题未作答，确定交卷吗？交卷后不可修改。`
          : '所有题目均已作答，确定交卷吗？交卷后不可修改。',
        '交卷确认',
        {
          confirmButtonText: '确定交卷',
          cancelButtonText: '再检查一下',
          type: 'warning'
        }
      )
    } catch {
      return
    }
  }
  submitting.value = true
  try {
    await persistAnswer()
    await submitRecord({
      id: detail.value.record.id,
      duration: elapsed.value
    })
    stopTimer()
    router.replace(`/result/${detail.value.record.id}`)
  } catch {
    ElMessage.error('交卷失败，请检查网络后重试')
  } finally {
    submitting.value = false
  }
}

async function handleExit() {
  try {
    await ElMessageBox.confirm(
      '退出后作答记录会保留，已自动保存的答案不会丢失。确定退出吗？',
      '退出答题',
      { confirmButtonText: '退出', cancelButtonText: '继续答题', type: 'warning' }
    )
    await persistAnswer()
    router.push('/')
  } catch {
    /* 取消 */
  }
}

async function bootstrap() {
  pageLoading.value = true
  loadError.value = ''
  try {
    let rid = recordId.value
    if (!rid) {
      if (!paperId.value) {
        loadError.value = '缺少试卷或作答记录参数'
        return
      }
      rid = await createExamRecord({ paperId: paperId.value })
    }
    const data = await getRecordDetail(rid)
    detail.value = data
    if (data?.record?.status !== 0) {
      router.replace(`/result/${rid}`)
      return
    }
    initFormModel()
    currentId.value = answerableList.value[0]?.id || 0
    questionEnterAt = Date.now()
    startTimer()
  } catch (e) {
    loadError.value = e?.message || '作答记录加载失败'
  } finally {
    pageLoading.value = false
  }
}

onMounted(bootstrap)
onBeforeUnmount(stopTimer)
</script>

<template>
  <div class="run-page">
    <!-- 加载态 -->
    <div v-if="pageLoading" class="state-wrap">
      <el-icon class="is-loading" :size="36"><Loading /></el-icon>
      <p class="state-text">正在进入答题…</p>
    </div>

    <!-- 错误态 -->
    <div v-else-if="loadError" class="state-wrap">
      <el-empty :description="loadError">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>

    <!-- 无题目 -->
    <div v-else-if="!currentAnswer" class="state-wrap">
      <el-empty description="本次记录没有可作答的题目">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>

    <template v-else>
      <!-- 顶部进度条 -->
      <header class="run-topbar">
        <el-button text :icon="Close" class="exit-btn" @click="handleExit" />
        <div class="topbar-center">
          <div class="topbar-line1">
            <span class="progress-text">
              第 {{ currentIndex + 1 }} / {{ answerableList.length }} 题
            </span>
            <span
              class="timer"
              :class="{ 'is-danger': remainSeconds !== undefined && remainSeconds < 300 }"
            >
              <el-icon><Clock /></el-icon>
              {{ remainSeconds !== undefined ? formatSeconds(remainSeconds) : formatSeconds(elapsed) }}
            </span>
            <el-button text class="palette-btn" @click="paletteVisible = true">
              <el-icon :size="20"><Grid /></el-icon>
            </el-button>
          </div>
          <el-progress
            :percentage="progressPercent"
            :show-text="false"
            :stroke-width="5"
            class="topbar-progress"
          />
        </div>
      </header>

      <div class="run-body lx-container">
        <!-- 题卡主区 -->
        <main class="run-main">
          <!-- 案例材料 -->
          <div v-if="parentMaterial" class="material-card">
            <div class="material-title">
              <el-icon><Document /></el-icon>
              案例材料
            </div>
            <div class="exam-html" v-html="parentMaterial.questionContent" />
          </div>

          <div class="question-card lx-card">
            <div class="question-head">
              <span class="q-index">第 {{ currentIndex + 1 }} 题</span>
              <el-tag :type="questionTypeTag(currentAnswer.questionType)" size="small">
                {{ questionTypeLabel(currentAnswer.questionType) }}
              </el-tag>
              <el-tag size="small" type="info" effect="plain">
                {{ currentAnswer.fullScore ?? 0 }} 分
              </el-tag>
              <span v-if="saveState[currentAnswer.questionId] === 'saving'" class="save-tip saving">
                <el-icon class="is-loading"><Loading /></el-icon>保存中
              </span>
              <span v-else-if="saveState[currentAnswer.questionId] === 'saved'" class="save-tip saved">
                <el-icon><CircleCheckFilled /></el-icon>已保存
              </span>
            </div>

            <div class="question-content exam-html" v-html="currentAnswer.questionContent" />

            <!-- 单选 -->
            <el-radio-group
              v-if="currentAnswer.questionType === 1"
              v-model="singleModel"
              class="option-group"
              @change="scheduleAutoSave"
            >
              <el-radio
                v-for="option in currentAnswer.options || []"
                :key="option.optionKey"
                :value="option.optionKey"
                class="option-item"
              >
                <span class="option-key">{{ option.optionKey }}</span>
                <span class="exam-html option-html" v-html="option.content" />
              </el-radio>
            </el-radio-group>

            <!-- 多选 -->
            <el-checkbox-group
              v-else-if="currentAnswer.questionType === 2"
              v-model="multiModel"
              class="option-group"
              @change="scheduleAutoSave"
            >
              <el-checkbox
                v-for="option in currentAnswer.options || []"
                :key="option.optionKey"
                :value="option.optionKey"
                class="option-item"
              >
                <span class="option-key">{{ option.optionKey }}</span>
                <span class="exam-html option-html" v-html="option.content" />
              </el-checkbox>
            </el-checkbox-group>

            <!-- 判断 -->
            <el-radio-group
              v-else-if="currentAnswer.questionType === 3"
              v-model="singleModel"
              class="option-group judge-group"
              @change="scheduleAutoSave"
            >
              <el-radio
                v-for="option in judgeOptions(currentAnswer)"
                :key="option.optionKey"
                :value="option.optionKey"
                class="option-item judge-item"
              >
                <span class="option-key">{{ option.optionKey }}</span>
                <span class="exam-html option-html" v-html="option.content" />
              </el-radio>
            </el-radio-group>

            <!-- 填空 -->
            <div v-else-if="currentAnswer.questionType === 4" class="fill-list">
              <div v-for="(_, i) in fillModel" :key="i" class="fill-row">
                <span class="fill-no">空 {{ i + 1 }}</span>
                <el-input
                  v-model="fillModel[i]"
                  placeholder="请输入答案"
                  @input="scheduleAutoSave"
                />
              </div>
            </div>

            <!-- 案例小问 / 论文 / 主观题 -->
            <el-input
              v-else
              v-model="singleModel"
              type="textarea"
              :rows="currentAnswer.questionType === 7 ? 12 : 7"
              :placeholder="currentAnswer.questionType === 7 ? '请撰写论文…' : '请输入作答内容…'"
              @input="scheduleAutoSave"
            />
          </div>

          <!-- PC 底部翻页（手机端使用固定操作条） -->
          <div class="pager pager--pc">
            <el-button :disabled="currentIndex === 0" size="large" @click="handlePrev">
              <el-icon class="el-icon--left"><ArrowLeft /></el-icon>上一题
            </el-button>
            <el-button
              v-if="currentIndex < answerableList.length - 1"
              type="primary"
              size="large"
              @click="handleNext"
            >
              下一题<el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
            <el-button v-else type="danger" size="large" :loading="submitting" @click="handleSubmit(false)">
              <el-icon class="el-icon--left"><Check /></el-icon>完成并交卷
            </el-button>
          </div>
        </main>

        <!-- PC 答题卡侧栏 -->
        <aside class="run-aside">
          <div class="palette-card lx-card">
            <div class="palette-title">答题卡</div>
            <div class="palette-stats">
              <div class="stat">
                <span class="stat-num stat-num--blue">{{ answeredCount }}</span>
                <span class="stat-label">已答</span>
              </div>
              <div class="stat">
                <span class="stat-num">{{ answerableList.length - answeredCount }}</span>
                <span class="stat-label">未答</span>
              </div>
              <div class="stat">
                <span class="stat-num stat-num--orange">{{ markedCount }}</span>
                <span class="stat-label">标记</span>
              </div>
            </div>
            <div class="palette-grid">
              <button
                v-for="(answer, idx) in answerableList"
                :key="answer.id"
                type="button"
                class="palette-cell"
                :class="{
                  'is-current': answer.id === currentId,
                  'is-answered': isAnswered(answer),
                  'is-marked': markedMap[answer.questionId]
                }"
                @click="goQuestion(answer)"
              >
                {{ idx + 1 }}
                <span v-if="markedMap[answer.questionId]" class="palette-dot" />
              </button>
            </div>
            <div class="palette-legend">
              <span><i class="legend-box is-answered" />已答</span>
              <span><i class="legend-box" />未答</span>
              <span><i class="legend-box is-current" />当前</span>
              <span><i class="legend-dot" />标记</span>
            </div>
            <el-button
              type="danger"
              class="submit-btn"
              size="large"
              :loading="submitting"
              @click="handleSubmit(false)"
            >
              提交试卷
            </el-button>
          </div>
        </aside>
      </div>

      <!-- 手机底部操作条 -->
      <footer class="action-bar">
        <el-button
          class="action-bar__btn"
          :disabled="currentIndex === 0"
          @click="handlePrev"
        >
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <el-button
          class="action-bar__btn action-bar__mark"
          :type="markedMap[currentAnswer.questionId] ? 'warning' : 'default'"
          @click="toggleMark"
        >
          <el-icon><Flag /></el-icon>
          <span>{{ markedMap[currentAnswer.questionId] ? '已标记' : '标记' }}</span>
        </el-button>
        <el-button
          v-if="currentIndex < answerableList.length - 1"
          type="primary"
          class="action-bar__next"
          @click="handleNext"
        >
          下一题<el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
        <el-button v-else type="danger" class="action-bar__next" :loading="submitting" @click="handleSubmit(false)">
          交卷
        </el-button>
      </footer>

      <!-- 手机题号抽屉 -->
      <el-drawer v-model="paletteVisible" title="答题卡" direction="rtl" size="82%">
        <div class="drawer-palette">
          <div class="palette-stats">
            <div class="stat">
              <span class="stat-num stat-num--blue">{{ answeredCount }}</span>
              <span class="stat-label">已答</span>
            </div>
            <div class="stat">
              <span class="stat-num">{{ answerableList.length - answeredCount }}</span>
              <span class="stat-label">未答</span>
            </div>
            <div class="stat">
              <span class="stat-num stat-num--orange">{{ markedCount }}</span>
              <span class="stat-label">标记</span>
            </div>
          </div>
          <div class="palette-grid palette-grid--drawer">
            <button
              v-for="(answer, idx) in answerableList"
              :key="answer.id"
              type="button"
              class="palette-cell"
              :class="{
                'is-current': answer.id === currentId,
                'is-answered': isAnswered(answer),
                'is-marked': markedMap[answer.questionId]
              }"
              @click="goQuestion(answer)"
            >
              {{ idx + 1 }}
              <span v-if="markedMap[answer.questionId]" class="palette-dot" />
            </button>
          </div>
          <div class="palette-legend">
            <span><i class="legend-box is-answered" />已答</span>
            <span><i class="legend-box" />未答</span>
            <span><i class="legend-box is-current" />当前</span>
            <span><i class="legend-dot" />标记</span>
          </div>
          <el-button
            type="danger"
            class="submit-btn"
            size="large"
            :loading="submitting"
            @click="paletteVisible = false; handleSubmit(false)"
          >
            提交试卷
          </el-button>
        </div>
      </el-drawer>
    </template>
  </div>
</template>

<style scoped>
.run-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: calc(76px + env(safe-area-inset-bottom, 0px));
}

.state-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 70vh;
  gap: 12px;
  color: var(--brand-blue);
}
.state-text {
  color: var(--text-secondary);
}

/* 顶部条 */
.run-topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--border-color);
}
.exit-btn {
  flex-shrink: 0;
}
.topbar-center {
  flex: 1;
  min-width: 0;
}
.topbar-line1 {
  display: flex;
  align-items: center;
  gap: 10px;
}
.progress-text {
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
}
.timer {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-left: auto;
  padding: 3px 10px;
  font-size: 14px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--brand-blue);
  background: var(--brand-blue-light);
  border-radius: 999px;
  white-space: nowrap;
}
.timer.is-danger {
  color: var(--el-color-danger);
  background: var(--el-color-danger-light-9);
  animation: timer-blink 1s infinite;
}
@keyframes timer-blink {
  50% {
    opacity: 0.55;
  }
}
.palette-btn {
  flex-shrink: 0;
  padding: 4px;
}
.topbar-progress {
  margin-top: 5px;
}

/* 主体 */
.run-body {
  display: flex;
  gap: 16px;
  padding-top: 14px;
}
.run-main {
  flex: 1;
  min-width: 0;
}
.run-aside {
  display: none;
  width: 280px;
  flex-shrink: 0;
}

.material-card {
  padding: 14px 16px;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #fff8e8, #fdf3d8);
  border: 1px solid #f5d99a;
  border-left: 4px solid #e6a23c;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.85;
}
.material-title {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 6px;
  font-weight: 800;
  color: #b88230;
}

.question-card {
  padding: 18px 16px;
}
.question-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.q-index {
  font-size: 16px;
  font-weight: 800;
  color: var(--brand-blue);
}
.save-tip {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-left: auto;
  font-size: 12px;
  color: var(--text-secondary);
}
.save-tip.saved {
  color: var(--el-color-success);
}
.question-content {
  font-size: 15.5px;
  line-height: 1.95;
}

.option-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
  margin-top: 16px;
}
.option-item {
  display: flex;
  align-items: flex-start;
  width: 100%;
  height: auto;
  margin: 0;
  padding: 12px 14px;
  white-space: normal;
  background: #f7f8fa;
  border: 1.5px solid transparent;
  border-radius: 12px;
  transition: all 0.18s;
}
.option-item:hover {
  background: var(--brand-blue-light);
  border-color: #9fdcf0;
}
.option-item :deep(.el-radio__label),
.option-item :deep(.el-checkbox__label) {
  display: flex;
  align-items: flex-start;
  flex: 1;
  padding-left: 10px;
  line-height: 1.7;
  white-space: normal;
}
.option-item :deep(.el-radio__input),
.option-item :deep(.el-checkbox__input) {
  margin-top: 3px;
}
.option-key {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 800;
  color: var(--brand-blue);
  background: #fff;
  border-radius: 50%;
}
.option-html {
  flex: 1;
}
.judge-group {
  flex-direction: row;
}
.judge-item {
  flex: 1;
  justify-content: center;
}

.fill-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
}
.fill-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.fill-no {
  width: 48px;
  flex-shrink: 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.pager {
  display: none;
}

/* 手机底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px calc(10px + env(safe-area-inset-bottom, 0px));
  background: rgba(255, 255, 255, 0.97);
  border-top: 1px solid var(--border-color);
  box-shadow: 0 -2px 14px rgba(0, 0, 0, 0.06);
}
.action-bar__btn {
  flex-shrink: 0;
}
.action-bar__mark {
  display: inline-flex;
  flex-direction: column;
  gap: 0;
  height: 40px;
  padding: 0 14px;
  font-size: 12px;
}
.action-bar__next {
  flex: 1;
  height: 42px;
  font-size: 15px;
  font-weight: 700;
}

/* 答题卡 */
.palette-card {
  padding: 16px;
}
.palette-title {
  padding-bottom: 12px;
  font-size: 15px;
  font-weight: 800;
  border-bottom: 1px solid var(--border-color);
}
.palette-stats {
  display: flex;
  justify-content: space-around;
  padding: 14px 0;
}
.stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.stat-num {
  font-size: 20px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.stat-num--blue {
  color: var(--brand-blue);
}
.stat-num--orange {
  color: #e6a23c;
}
.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
}
.palette-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
}
.palette-grid--drawer {
  grid-template-columns: repeat(6, 1fr);
}
.palette-cell {
  position: relative;
  height: 38px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--text-regular);
  cursor: pointer;
  background: #f2f3f5;
  border: 1.5px solid transparent;
  border-radius: 9px;
  transition: all 0.15s;
}
.palette-cell.is-answered {
  color: #fff;
  background: var(--brand-blue);
}
.palette-cell.is-current {
  border-color: #e6a23c;
  box-shadow: 0 0 0 2px rgba(230, 162, 60, 0.25);
}
.palette-cell.is-marked:not(.is-answered) {
  border-color: #e6a23c;
}
.palette-dot {
  position: absolute;
  top: 3px;
  right: 3px;
  width: 7px;
  height: 7px;
  background: #e6a23c;
  border-radius: 50%;
}
.palette-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-top: 12px;
  margin-top: 12px;
  font-size: 12px;
  color: var(--text-secondary);
  border-top: 1px solid var(--border-color);
}
.palette-legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.legend-box {
  display: inline-block;
  width: 14px;
  height: 14px;
  background: #f2f3f5;
  border: 1.5px solid transparent;
  border-radius: 4px;
}
.legend-box.is-answered {
  background: var(--brand-blue);
}
.legend-box.is-current {
  border-color: #e6a23c;
}
.legend-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  background: #e6a23c;
  border-radius: 50%;
}
.submit-btn {
  width: 100%;
  margin-top: 14px;
}
.drawer-palette {
  padding: 0 16px 24px;
}

@media (min-width: 900px) {
  .run-page {
    padding-bottom: 40px;
  }
  .run-topbar {
    padding: 12px 24px;
  }
  .topbar-center {
    max-width: 1080px;
    margin: 0 auto;
  }
  .palette-btn {
    display: none;
  }
  .run-aside {
    display: block;
  }
  .action-bar {
    display: none;
  }
  .pager--pc {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 18px;
    padding: 20px 0 4px;
  }
  .question-card {
    padding: 24px 28px;
  }
}
</style>
