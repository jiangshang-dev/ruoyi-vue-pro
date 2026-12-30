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
  getPracticeRecordDetail,
  saveAnswer,
  submitRecord
} from '@/api/record'
import QuestionReview from '@/components/QuestionReview.vue'
import AiAssistant from '@/components/AiAssistant.vue'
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
// 练习模式下已揭示答案的题目（key=questionId）；背题模式全部直接展示
const revealedMap = reactive({})

/**
 * 作答模式（仅对自定义练习生效；试卷模考固定为 exam）：
 * - exam     考试模式：全部做完后统一交卷判分出答案（原有流程）
 * - practice 练习模式：每做完一题立即揭示该题答案与解析
 * - recite   背题模式：题目自带答案解析，无需作答
 */
const answerMode = computed(() => {
  const m = route.query.answerMode
  return m === 'practice' || m === 'recite' ? m : 'exam'
})
const isRecite = computed(() => answerMode.value === 'recite')
const isPractice = computed(() => answerMode.value === 'practice')
const modeLabel = computed(
  () => ({ exam: '考试模式', practice: '练习模式', recite: '背题模式' })[answerMode.value]
)
const modeTagType = computed(
  () => ({ exam: 'danger', practice: 'success', recite: 'warning' })[answerMode.value]
)
/** 当前题是否进入「答案解析视图」：背题模式恒为是；练习模式需该题已揭示 */
const currentReviewView = computed(() => {
  const cur = currentAnswer.value
  if (!cur) return false
  if (isRecite.value) return true
  return isPractice.value && !!revealedMap[cur.questionId]
})
/** 练习模式下哪些题型需要手动点「确认答案」（多选、填空、主观题）；单选/判断选择即判 */
const currentNeedConfirm = computed(() => {
  const t = currentAnswer.value?.questionType
  return t === 2 || t === 4 || t === 5 || t === 6 || t === 7
})
const currentCanConfirm = computed(() =>
  currentAnswer.value ? isAnswered(currentAnswer.value) : false
)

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

/** 当前题目的文本上下文：供问小灵AI「讲讲这道题」使用 */
const aiQuestionContext = computed(() => {
  const cur = currentAnswer.value
  if (!cur) return ''
  const options = (cur.options || [])
    .map((option) => `${option.optionKey}. ${option.content}`)
    .join('\n')
  return `【${questionTypeLabel(cur.questionType)}】${cur.questionContent}${options ? '\n' + options : ''}`
})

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
  Object.keys(revealedMap).forEach((key) => delete revealedMap[key])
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
    // 练习模式恢复进入时，已作答过的题直接保持「已揭示答案」状态
    if (answerMode.value === 'practice' && hasSavedAnswer(answer)) {
      revealedMap[answer.questionId] = true
    }
  })
}

/** 后端明细中是否已有保存过的作答（用于恢复练习模式的揭示态） */
function hasSavedAnswer(answer) {
  const ua = answer?.userAnswer
  if (Array.isArray(ua)) return ua.length > 0
  return ua !== undefined && ua !== null && String(ua).trim() !== ''
}

/**
 * 练习模式客观题前端即时判分（仅用于揭示时的颜色/标签，最终成绩以后端交卷判分为准）。
 * 返回 true 对 / false 错 / null 无法即时判定（填空、主观题等）。
 */
function liveCorrect(answer) {
  if (!answer) return null
  if (answer.questionType !== 1 && answer.questionType !== 2 && answer.questionType !== 3) {
    return null
  }
  const correctKeys = (answer.options || [])
    .filter((o) => o.isCorrect)
    .map((o) => o.optionKey)
    .sort()
    .join('')
  if (!correctKeys) return null
  const userKeys = parseChoiceArray(buildUserAnswer(answer)).sort().join('')
  return userKeys === correctKeys
}

/** 练习模式：保存当前作答并立即揭示答案解析 */
async function revealCurrentAnswer() {
  const cur = currentAnswer.value
  if (!cur || !currentCanConfirm.value) return
  await persistAnswer(cur)
  // 同步明细对象上的 userAnswer，供 QuestionReview 染色与答案对比
  cur.userAnswer = buildUserAnswer(cur)
  revealedMap[cur.questionId] = true
}

/** 单选/判断：选择后自动保存并立即揭示（练习模式） */
async function onObjectiveChange() {
  scheduleAutoSave()
  if (answerMode.value !== 'practice') return
  const cur = currentAnswer.value
  if (!cur) return
  await persistAnswer(cur)
  cur.userAnswer = buildUserAnswer(cur)
  revealedMap[cur.questionId] = true
}

/** 答题卡格子的样式（三种模式共用，保证状态口径一致） */
function paletteCellClass(answer, idx) {
  const base = { 'is-current': answer.id === currentId.value }
  if (answerMode.value === 'recite') {
    // 背题模式：题号仅用于浏览定位，不展示作答对错
    return base
  }
  if (answerMode.value === 'practice' && revealedMap[answer.questionId]) {
    const correct = liveCorrect(answer)
    if (correct === true) return { ...base, 'is-correct': true }
    if (correct === false) return { ...base, 'is-wrong': true }
    return { ...base, 'is-revealed': true }
  }
  return {
    ...base,
    'is-answered': isAnswered(answer),
    'is-marked': !!markedMap[answer.questionId]
  }
}

/** 底部主按钮文案与行为（按模式区分） */
const finalButtonText = computed(() => {
  if (isRecite.value) return '完成背题'
  if (isPractice.value) return '完成并查看解析'
  return '完成并交卷'
})

async function handleFinalAction() {
  if (isRecite.value) {
    handleFinishRecite()
  } else {
    await handleSubmit(false)
  }
}

function handleFinishRecite() {
  const sid = detail.value?.record?.subjectId
  router.push(sid ? `/subject/${sid}` : '/subjects')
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
  // 背题模式没有作答内容，无需触发保存
  if (answerMode.value !== 'recite') {
    await persistAnswer()
  }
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
  const isPracticeMode = answerMode.value === 'practice'
  if (!auto) {
    try {
      await ElMessageBox.confirm(
        unanswered > 0
          ? `还有 ${unanswered} 道题未作答，确定${isPracticeMode ? '结束练习并查看成绩' : '交卷'}吗？提交后不可修改。`
          : `所有题目均已作答，确定${isPracticeMode ? '结束练习' : '交卷'}吗？提交后不可修改。`,
        isPracticeMode ? '结束练习' : '交卷确认',
        {
          confirmButtonText: isPracticeMode ? '结束练习' : '确定交卷',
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
      isRecite.value
        ? '确定退出背题吗？'
        : '退出后作答记录会保留，已自动保存的答案不会丢失。确定退出吗？',
      isRecite.value ? '退出背题' : '退出答题',
      { confirmButtonText: '退出', cancelButtonText: '继续', type: 'warning' }
    )
    if (!isRecite.value) {
      await persistAnswer()
    }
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
    // 练习/背题模式需要在答题过程中拿到答案解析，走练习专用详情接口；
    // 考试模式仍走普通详情（答题中答案被后端屏蔽）
    const data =
      answerMode.value === 'exam'
        ? await getRecordDetail(rid)
        : await getPracticeRecordDetail(rid)
    detail.value = data
    if (data?.record?.status !== 0) {
      router.replace(`/result/${rid}`)
      return
    }
    initFormModel()
    currentId.value = answerableList.value[0]?.id || 0
    questionEnterAt = Date.now()
    // 背题模式不计时、不自动交卷；考试/练习模式保留计时（练习记录一般无截止时间，仅累计用时）
    if (answerMode.value !== 'recite') {
      startTimer()
    }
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
            <el-tag :type="modeTagType" size="small" effect="dark" round class="mode-tag">
              {{ modeLabel }}
            </el-tag>
            <span class="progress-text">
              第 {{ currentIndex + 1 }} / {{ answerableList.length }} 题
            </span>
            <span
              v-if="!isRecite"
              class="timer"
              :class="{ 'is-danger': remainSeconds !== undefined && remainSeconds < 300 }"
            >
              <el-icon><Clock /></el-icon>
              {{ remainSeconds !== undefined ? formatSeconds(remainSeconds) : formatSeconds(elapsed) }}
            </span>
            <span v-else class="timer timer--recite">答案直接展示</span>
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

          <!-- 背题模式 / 练习模式已揭示：当前题直接渲染答案与解析（一页一题） -->
          <QuestionReview
            v-if="currentReviewView"
            :answers="[currentAnswer]"
            :start-index="currentIndex"
            :show-answer="true"
            class="inline-review"
          />

          <div v-else class="question-card lx-card">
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
              @change="onObjectiveChange"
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
              @change="onObjectiveChange"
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

            <!-- 练习模式：多选 / 填空 / 主观题需手动确认后揭示答案 -->
            <div v-if="isPractice" class="practice-reveal">
              <el-button
                v-if="currentNeedConfirm"
                type="primary"
                size="large"
                round
                :disabled="!currentCanConfirm"
                @click="revealCurrentAnswer"
              >
                确认答案 · 立即查看解析
              </el-button>
              <span v-else class="reveal-hint">
                <el-icon><CircleCheckFilled /></el-icon>
                选择答案后将立即显示解析
              </span>
            </div>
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
            <el-button
              v-else
              :type="isRecite ? 'primary' : 'danger'"
              size="large"
              :loading="submitting"
              @click="handleFinalAction"
            >
              <el-icon class="el-icon--left"><Check /></el-icon>{{ finalButtonText }}
            </el-button>
          </div>
        </main>

        <!-- PC 答题卡侧栏 -->
        <aside class="run-aside">
          <div class="palette-card lx-card">
            <div class="palette-title">答题卡</div>
            <div v-if="isRecite" class="palette-stats palette-stats--single">
              <div class="stat">
                <span class="stat-num stat-num--blue">{{ answerableList.length }}</span>
                <span class="stat-label">题目总数</span>
              </div>
            </div>
            <div v-else class="palette-stats">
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
                :class="paletteCellClass(answer, idx)"
                @click="goQuestion(answer)"
              >
                {{ idx + 1 }}
                <span v-if="markedMap[answer.questionId] && answerMode === 'exam'" class="palette-dot" />
              </button>
            </div>
            <!-- 考试模式图例 -->
            <div v-if="answerMode === 'exam'" class="palette-legend">
              <span><i class="legend-box is-answered" />已答</span>
              <span><i class="legend-box" />未答</span>
              <span><i class="legend-box is-current" />当前</span>
              <span><i class="legend-dot" />标记</span>
            </div>
            <!-- 练习模式图例 -->
            <div v-else-if="answerMode === 'practice'" class="palette-legend">
              <span><i class="legend-box is-correct" />答对</span>
              <span><i class="legend-box is-wrong" />答错</span>
              <span><i class="legend-box is-answered" />已答</span>
              <span><i class="legend-box is-current" />当前</span>
            </div>
            <!-- 背题模式图例 -->
            <div v-else class="palette-legend">
              <span><i class="legend-box is-current" />当前题</span>
              <span class="legend-tip">点击题号直接查看答案</span>
            </div>
            <el-button
              :type="isRecite ? 'primary' : 'danger'"
              class="submit-btn"
              size="large"
              :loading="submitting"
              @click="handleFinalAction"
            >
              {{ finalButtonText }}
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
        <!-- 背题模式中间为题号入口；考试/练习模式保留标记 -->
        <el-button
          v-if="isRecite"
          class="action-bar__btn action-bar__mark"
          @click="paletteVisible = true"
        >
          <el-icon><Grid /></el-icon>
          <span>题号</span>
        </el-button>
        <el-button
          v-else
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
        <el-button
          v-else
          :type="isRecite ? 'primary' : 'danger'"
          class="action-bar__next"
          :loading="submitting"
          @click="handleFinalAction"
        >
          {{ finalButtonText }}
        </el-button>
      </footer>

      <!-- 手机题号抽屉 -->
      <el-drawer v-model="paletteVisible" title="答题卡" direction="rtl" size="82%">
        <div class="drawer-palette">
          <div v-if="isRecite" class="palette-stats palette-stats--single">
            <div class="stat">
              <span class="stat-num stat-num--blue">{{ answerableList.length }}</span>
              <span class="stat-label">题目总数</span>
            </div>
          </div>
          <div v-else class="palette-stats">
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
              :class="paletteCellClass(answer, idx)"
              @click="goQuestion(answer)"
            >
              {{ idx + 1 }}
              <span v-if="markedMap[answer.questionId] && answerMode === 'exam'" class="palette-dot" />
            </button>
          </div>
          <div v-if="answerMode === 'exam'" class="palette-legend">
            <span><i class="legend-box is-answered" />已答</span>
            <span><i class="legend-box" />未答</span>
            <span><i class="legend-box is-current" />当前</span>
            <span><i class="legend-dot" />标记</span>
          </div>
          <div v-else-if="answerMode === 'practice'" class="palette-legend">
            <span><i class="legend-box is-correct" />答对</span>
            <span><i class="legend-box is-wrong" />答错</span>
            <span><i class="legend-box is-answered" />已答</span>
            <span><i class="legend-box is-current" />当前</span>
          </div>
          <div v-else class="palette-legend">
            <span><i class="legend-box is-current" />当前题</span>
            <span class="legend-tip">点击题号直接查看答案</span>
          </div>
          <el-button
            :type="isRecite ? 'primary' : 'danger'"
            class="submit-btn"
            size="large"
            :loading="submitting"
            @click="paletteVisible = false; handleFinalAction()"
          >
            {{ finalButtonText }}
          </el-button>
        </div>
      </el-drawer>
    </template>

    <!-- 问小灵AI：可针对当前题目直接向 AI 提问 -->
    <AiAssistant
      :question-context="aiQuestionContext"
      align="left"
      bottom-offset="calc(78px + env(safe-area-inset-bottom, 0px))"
    />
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

/* ---------- 三种作答模式新增样式 ---------- */
.mode-tag {
  flex-shrink: 0;
}
.timer--recite {
  color: #b88230;
  background: #fdf3d8;
}

/* 练习模式确认条 */
.practice-reveal {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px dashed var(--border-color);
}
.reveal-hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  color: var(--el-color-success);
}

/* 单题答案解析组件在答题页中的间距对齐题卡 */
.inline-review {
  margin-bottom: 0;
}
.inline-review :deep(.review-card) {
  margin-bottom: 0;
}

/* 答题卡：练习模式即时对错色 */
.palette-cell.is-correct {
  color: #fff;
  background: #52c41a;
}
.palette-cell.is-wrong {
  color: #fff;
  background: #ff4d4f;
}
.palette-cell.is-revealed {
  color: #fff;
  background: #13c2c2;
}
.palette-cell.is-current {
  border-color: #e6a23c;
  box-shadow: 0 0 0 2px rgba(230, 162, 60, 0.25);
}
.legend-box.is-correct {
  background: #52c41a;
}
.legend-box.is-wrong {
  background: #ff4d4f;
}
.legend-tip {
  color: var(--text-secondary);
}
.palette-stats--single {
  justify-content: center;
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
