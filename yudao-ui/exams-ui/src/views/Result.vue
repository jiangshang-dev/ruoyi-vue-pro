<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Loading,
  Trophy,
  CircleClose,
  RefreshRight,
  Reading,
  WarningFilled,
  Clock,
  Check,
  Close,
  Grid
} from '@element-plus/icons-vue'

import { getRecordDetail } from '@/api/record'
import QuestionReview from '@/components/QuestionReview.vue'
import { formatSeconds } from '@/utils/exam-dict'

const route = useRoute()
const router = useRouter()
const recordId = Number(route.params.id)

const loading = ref(true)
const detail = ref(null)
const errorMsg = ref('')

// 一页一题：当前题下标 + 移动端答题卡抽屉
const currentIndex = ref(0)
const sheetDrawer = ref(false)

const record = computed(() => detail.value?.record || {})
const answers = computed(() => detail.value?.answers || [])
const showAnswer = computed(() => !!detail.value?.showAnswer)
const currentAnswer = computed(() => answers.value[currentIndex.value] || null)
// 传给 QuestionReview 单题渲染（保持原始题号口径不变，仅截取当前题）
const currentAnswers = computed(() => (currentAnswer.value ? [currentAnswer.value] : []))

// 正确率：优先用记录字段计算，否则用答对/作答题数
const correctRate = computed(() => {
  const r = record.value
  if (r.questionCount) {
    return Math.round(((r.correctCount || 0) / r.questionCount) * 100)
  }
  if (r.answerCount) {
    return Math.round(((r.correctCount || 0) / r.answerCount) * 100)
  }
  return 0
})

const pendingReview = computed(() => record.value.reviewStatus === 10)
const isLast = computed(() => currentIndex.value >= answers.value.length - 1)

/**
 * 答题卡状态（纯函数，避免渲染期修改响应式数据）：
 * correct 答对 / wrong 答错 / pending 已作答待阅卷或未判分 / empty 未作答
 */
function cellState(answer) {
  if (answer?.isCorrect === true) return 'correct'
  if (answer?.isCorrect === false) return 'wrong'
  const ua = answer?.userAnswer
  const answered = Array.isArray(ua) ? ua.length > 0 : ua !== null && ua !== undefined && ua !== ''
  return answered ? 'pending' : 'empty'
}

function cellClass(answer, index) {
  return [`is-${cellState(answer)}`, { 'is-current': index === currentIndex.value }]
}

function goQuestion(index) {
  if (index < 0 || index >= answers.value.length) return
  currentIndex.value = index
  sheetDrawer.value = false
  // 切题后回到题目区顶部
  if (typeof window !== 'undefined') {
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

function prevQuestion() {
  goQuestion(currentIndex.value - 1)
}

function nextQuestion() {
  goQuestion(currentIndex.value + 1)
}

async function load() {
  loading.value = true
  try {
    detail.value = await getRecordDetail(recordId)
    currentIndex.value = 0
  } catch (e) {
    errorMsg.value = e?.message || '结果加载失败'
  } finally {
    loading.value = false
  }
}

function practiceAgain() {
  if (record.value.subjectId) {
    router.push(`/subject/${record.value.subjectId}?tab=practice`)
  } else {
    router.push('/subjects')
  }
}

onMounted(load)
</script>

<template>
  <div class="result-page lx-container">
    <div v-if="loading" class="state-wrap">
      <el-icon class="is-loading" :size="36"><Loading /></el-icon>
      <p>正在加载成绩与解析…</p>
    </div>

    <div v-else-if="errorMsg" class="state-wrap">
      <el-empty :description="errorMsg">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>

    <template v-else>
      <!-- 紧凑成绩总览卡（已在主框架内，不再使用整屏头图） -->
      <section class="score-card lx-card" :class="record.passed === false ? 'is-fail' : 'is-pass'">
        <div class="score-main">
          <el-icon class="score-icon" :size="40">
            <Trophy v-if="record.passed !== false" />
            <CircleClose v-else />
          </el-icon>
          <div class="score-num-box">
            <div class="score-num">
              {{ record.totalScore ?? 0 }}<span class="score-full"> / {{ record.fullScore ?? 0 }} 分</span>
            </div>
            <div class="score-tags">
              <el-tag :type="record.passed === false ? 'danger' : 'success'" size="small" effect="dark" round>
                {{ record.passed === false ? '未通过' : '恭喜通过' }} · 及格 {{ record.passScore ?? 0 }}
              </el-tag>
              <el-tag size="small" effect="plain" round>正确率 {{ correctRate }}%</el-tag>
              <el-tag v-if="record.type === 2" size="small" type="info" effect="plain" round>练习记录</el-tag>
            </div>
          </div>
        </div>
        <div class="score-stats">
          <div class="stat-item">
            <span class="stat-num green"><el-icon><Check /></el-icon>{{ record.correctCount ?? 0 }}</span>
            <span class="stat-label">答对</span>
          </div>
          <div class="stat-item">
            <span class="stat-num red"><el-icon><Close /></el-icon>{{ record.wrongCount ?? 0 }}</span>
            <span class="stat-label">答错</span>
          </div>
          <div class="stat-item">
            <span class="stat-num">{{ record.answerCount ?? 0 }}</span>
            <span class="stat-label">作答</span>
          </div>
          <div class="stat-item">
            <span class="stat-num blue">{{ record.objectiveScore ?? 0 }}</span>
            <span class="stat-label">客观分</span>
          </div>
          <div class="stat-item">
            <span class="stat-num orange">{{ record.subjectiveScore ?? 0 }}</span>
            <span class="stat-label">主观分</span>
          </div>
          <div class="stat-item">
            <span class="stat-num clock"><el-icon><Clock /></el-icon>{{ formatSeconds(record.duration) }}</span>
            <span class="stat-label">用时</span>
          </div>
        </div>
      </section>

      <!-- 提示条 -->
      <el-alert
        v-if="pendingReview"
        class="tip-alert"
        type="warning"
        show-icon
        :closable="false"
        title="包含主观题，当前为自动评分结果，最终成绩以阅卷复核为准。"
      />
      <el-alert
        v-if="!showAnswer"
        class="tip-alert"
        type="info"
        show-icon
        :closable="false"
        title="本试卷设置为交卷后不展示答案，仅显示你的作答与得分。"
      />

      <!-- 快捷切换：答案页是主框架子页面，可快速跳回其他板块 -->
      <div class="quick-nav">
        <el-button size="small" round @click="router.push('/')">返回首页</el-button>
        <el-button size="small" round @click="router.push('/subjects')">题库</el-button>
        <el-button size="small" round @click="router.push('/wrong')">错题本</el-button>
        <el-button size="small" round @click="router.push('/favorite')">我的收藏</el-button>
        <el-button size="small" round @click="router.push('/profile')">个人中心</el-button>
        <el-button size="small" type="primary" plain round @click="practiceAgain">
          <el-icon class="el-icon--left"><RefreshRight /></el-icon>再练一次
        </el-button>
        <el-button
          v-if="record.subjectId"
          size="small"
          type="primary"
          plain
          round
          @click="router.push(`/subject/${record.subjectId}`)"
        >
          <el-icon class="el-icon--left"><Reading /></el-icon>返回科目
        </el-button>
        <el-button size="small" type="warning" plain round @click="router.push('/wrong')">
          <el-icon class="el-icon--left"><WarningFilled /></el-icon>攻克错题
        </el-button>
      </div>

      <!-- 主体：左侧单题，右侧答题卡 -->
      <div class="result-body">
        <div class="question-pane">
          <div class="pane-toolbar lx-card">
            <span class="pane-title">答案与解析</span>
            <span class="pane-index">第 {{ currentIndex + 1 }} / {{ answers.length }} 题</span>
          </div>

          <QuestionReview :answers="currentAnswers" :start-index="currentIndex" :show-answer="showAnswer" />

          <div class="pager lx-card">
            <el-button round :disabled="currentIndex === 0" @click="prevQuestion">上一题</el-button>
            <span class="pager-text">{{ currentIndex + 1 }} / {{ answers.length }}</span>
            <el-button type="primary" round :disabled="isLast" @click="nextQuestion">下一题</el-button>
          </div>
        </div>

        <!-- PC 右侧固定答题卡 -->
        <aside class="answer-sheet lx-card">
          <div class="sheet-title">答题卡</div>
          <div class="sheet-legend">
            <span><i class="dot dot-correct"></i>答对</span>
            <span><i class="dot dot-wrong"></i>答错</span>
            <span><i class="dot dot-pending"></i>待阅</span>
            <span><i class="dot dot-empty"></i>未答</span>
          </div>
          <div class="sheet-grid">
            <button
              v-for="(answer, index) in answers"
              :key="answer.id || index"
              type="button"
              :class="cellClass(answer, index)"
              @click="goQuestion(index)"
            >
              {{ index + 1 }}
            </button>
          </div>
          <div class="sheet-summary">
            答对 {{ record.correctCount ?? 0 }} · 答错 {{ record.wrongCount ?? 0 }} · 共 {{ answers.length }} 题
          </div>
          <el-button class="sheet-wrong-btn" type="warning" plain round @click="router.push('/wrong')">
            <el-icon class="el-icon--left"><WarningFilled /></el-icon>查看错题本
          </el-button>
        </aside>
      </div>

      <!-- 移动端底部悬浮切题条（位于底部 TabBar 之上） -->
      <div class="m-pager-bar">
        <el-button round :disabled="currentIndex === 0" @click="prevQuestion">上一题</el-button>
        <el-button round @click="sheetDrawer = true">
          <el-icon class="el-icon--left"><Grid /></el-icon>题号
        </el-button>
        <el-button type="primary" round :disabled="isLast" @click="nextQuestion">下一题</el-button>
      </div>

      <!-- 移动端答题卡抽屉 -->
      <el-drawer v-model="sheetDrawer" title="答题卡" direction="btt" size="62%" class="sheet-drawer">
        <div class="sheet-legend sheet-legend--drawer">
          <span><i class="dot dot-correct"></i>答对</span>
          <span><i class="dot dot-wrong"></i>答错</span>
          <span><i class="dot dot-pending"></i>待阅</span>
          <span><i class="dot dot-empty"></i>未答</span>
        </div>
        <div class="sheet-grid sheet-grid--drawer">
          <button
            v-for="(answer, index) in answers"
            :key="answer.id || index"
            type="button"
            :class="cellClass(answer, index)"
            @click="goQuestion(index)"
          >
            {{ index + 1 }}
          </button>
        </div>
      </el-drawer>
    </template>
  </div>
</template>

<style scoped>
.result-page {
  padding-top: 14px;
  padding-bottom: 90px;
}

.state-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 60vh;
  color: var(--brand-blue);
}

/* ---------- 成绩总览卡 ---------- */
.score-card {
  padding: 18px 20px;
  color: #fff;
  background: linear-gradient(120deg, #00a1d6 0%, #46c3e6 100%);
}
.score-card.is-fail {
  background: linear-gradient(120deg, #ff7a9c 0%, #fb7299 100%);
}
.score-main {
  display: flex;
  align-items: center;
  gap: 16px;
}
.score-icon {
  flex-shrink: 0;
  filter: drop-shadow(0 3px 8px rgba(0, 0, 0, 0.15));
}
.score-num {
  font-size: 34px;
  font-weight: 800;
  line-height: 1.1;
}
.score-full {
  font-size: 14px;
  font-weight: 500;
  opacity: 0.9;
}
.score-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.score-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px 8px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.25);
}
.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
}
.stat-num {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 17px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.stat-num.green { color: #e8fff0; }
.stat-num.red { color: #fff0f3; }
.stat-num.blue { color: #eaf8ff; }
.stat-num.orange { color: #fff3e0; }
.stat-num.clock { font-size: 14px; }
.stat-label {
  font-size: 11px;
  opacity: 0.85;
}

.tip-alert {
  margin-top: 12px;
  border-radius: 12px;
}

/* ---------- 快捷导航 ---------- */
.quick-nav {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px 0 4px;
}

/* ---------- 主体布局 ---------- */
.result-body {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
  margin-top: 12px;
}

.pane-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  margin-bottom: 12px;
}
.pane-title {
  font-size: 16px;
  font-weight: 800;
  color: var(--text-primary);
}
.pane-index {
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-blue);
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  margin-top: 14px;
}
.pager-text {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-regular);
  font-variant-numeric: tabular-nums;
}

/* ---------- 右侧答题卡 ---------- */
.answer-sheet {
  display: none;
  padding: 18px 16px;
  position: sticky;
  top: calc(var(--header-height, 60px) + 16px);
  align-self: start;
}
.sheet-title {
  font-size: 16px;
  font-weight: 800;
  margin-bottom: 12px;
}
.sheet-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
  font-size: 12px;
  color: var(--text-secondary);
}
.sheet-legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
  display: inline-block;
}
.dot-correct { background: #52c41a; }
.dot-wrong { background: #ff4d4f; }
.dot-pending { background: #faad14; }
.dot-empty { background: #d9dce3; }

.sheet-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 9px;
}
.sheet-grid button {
  height: 36px;
  border: 1px solid var(--border-color);
  border-radius: 9px;
  background: #f7f8fa;
  color: var(--text-regular);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: transform 0.12s ease, box-shadow 0.12s ease;
}
.sheet-grid button:hover {
  transform: translateY(-1px);
  box-shadow: 0 3px 8px rgba(0, 0, 0, 0.1);
}
.sheet-grid button.is-correct {
  background: #f0fbe8;
  border-color: #b7eb8f;
  color: #389e0d;
}
.sheet-grid button.is-wrong {
  background: #fff1f0;
  border-color: #ffa39e;
  color: #cf1322;
}
.sheet-grid button.is-pending {
  background: #fff7e6;
  border-color: #ffd591;
  color: #d46b08;
}
.sheet-grid button.is-current {
  outline: 2px solid var(--brand-blue);
  outline-offset: 1px;
}
.sheet-summary {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--border-color);
  font-size: 12px;
  color: var(--text-secondary);
  text-align: center;
}
.sheet-wrong-btn {
  width: 100%;
  margin-top: 12px;
}

/* ---------- 移动端底部切题条 ---------- */
.m-pager-bar {
  position: fixed;
  left: 12px;
  right: 12px;
  bottom: calc(var(--tabbar-height) + env(safe-area-inset-bottom, 0px) + 10px);
  z-index: 150;
  display: flex;
  gap: 10px;
  padding: 10px 12px;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 999px;
  box-shadow: 0 6px 22px rgba(0, 0, 0, 0.14);
  backdrop-filter: blur(10px);
}
.m-pager-bar .el-button {
  flex: 1;
  margin: 0;
}

.sheet-drawer :deep(.el-drawer__body) {
  padding: 16px 18px 24px;
}
.sheet-grid--drawer {
  grid-template-columns: repeat(6, 1fr);
}

/* ---------- PC 适配：左题右卡 ---------- */
@media (min-width: 960px) {
  .result-page {
    padding-top: 20px;
    padding-bottom: 40px;
  }
  .score-stats {
    grid-template-columns: repeat(6, 1fr);
  }
  .result-body {
    grid-template-columns: minmax(0, 1fr) 280px;
    align-items: start;
  }
  .answer-sheet {
    display: block;
  }
  .m-pager-bar {
    display: none;
  }
}
</style>
