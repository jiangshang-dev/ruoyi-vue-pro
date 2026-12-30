<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Loading,
  Trophy,
  CircleClose,
  View,
  RefreshRight,
  Reading,
  WarningFilled,
  Clock,
  Check,
  Close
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

const record = computed(() => detail.value?.record || {})
const answers = computed(() => detail.value?.answers || [])
const showAnswer = computed(() => !!detail.value?.showAnswer)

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

async function load() {
  loading.value = true
  try {
    detail.value = await getRecordDetail(recordId)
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
  <div class="result-page">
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
      <!-- 成绩卡 -->
      <div class="hero" :class="record.passed === false ? 'is-fail' : 'is-pass'">
        <div class="lx-container hero-inner">
          <el-icon class="hero-icon" :size="52">
            <Trophy v-if="record.passed !== false" />
            <CircleClose v-else />
          </el-icon>
          <div class="hero-score">
            <span class="score-num">{{ record.totalScore ?? 0 }}</span>
            <span class="score-full">/ {{ record.fullScore ?? 0 }} 分</span>
          </div>
          <div class="hero-tags">
            <el-tag
              :type="record.passed === false ? 'danger' : 'success'"
              size="large"
              effect="dark"
              round
            >
              {{ record.passed === false ? '未通过' : '恭喜通过' }}
              （及格线 {{ record.passScore ?? 0 }} 分）
            </el-tag>
            <el-tag effect="dark" round type="info">
              正确率 {{ correctRate }}%
            </el-tag>
          </div>
        </div>
      </div>

      <div class="lx-container content">
        <!-- 待阅卷提示 -->
        <el-alert
          v-if="pendingReview"
          class="pending-alert"
          type="warning"
          show-icon
          :closable="false"
          title="试卷包含主观题，已提交阅卷。当前成绩为客观题与关键词自动评分结果，最终成绩以阅卷复核为准。"
        />
        <el-alert
          v-if="!showAnswer"
          class="pending-alert"
          type="info"
          show-icon
          :closable="false"
          title="本试卷设置为交卷后不展示答案，仅显示你的作答与得分。"
        />

        <!-- 数据统计 -->
        <div class="stat-grid lx-card">
          <div class="stat-item">
            <div class="stat-num blue">{{ record.objectiveScore ?? 0 }}</div>
            <div class="stat-label">客观题得分</div>
          </div>
          <div class="stat-item">
            <div class="stat-num orange">{{ record.subjectiveScore ?? 0 }}</div>
            <div class="stat-label">主观题得分</div>
          </div>
          <div class="stat-item">
            <div class="stat-num green">
              <el-icon><Check /></el-icon>{{ record.correctCount ?? 0 }}
            </div>
            <div class="stat-label">答对</div>
          </div>
          <div class="stat-item">
            <div class="stat-num red">
              <el-icon><Close /></el-icon>{{ record.wrongCount ?? 0 }}
            </div>
            <div class="stat-label">答错</div>
          </div>
          <div class="stat-item">
            <div class="stat-num">{{ record.answerCount ?? 0 }}</div>
            <div class="stat-label">作答</div>
          </div>
          <div class="stat-item">
            <div class="stat-num clock">
              <el-icon><Clock /></el-icon>{{ formatSeconds(record.duration) }}
            </div>
            <div class="stat-label">总用时</div>
          </div>
        </div>

        <!-- 操作 -->
        <div class="actions">
          <el-button type="primary" size="large" round @click="practiceAgain">
            <el-icon class="el-icon--left"><RefreshRight /></el-icon>
            再练一次
          </el-button>
          <el-button size="large" round @click="router.push(`/subject/${record.subjectId}`)">
            <el-icon class="el-icon--left"><Reading /></el-icon>
            返回科目
          </el-button>
          <el-button size="large" round type="warning" plain @click="router.push('/wrong')">
            <el-icon class="el-icon--left"><WarningFilled /></el-icon>
            错题本
          </el-button>
        </div>

        <!-- 解析 -->
        <div class="lx-section-title">
          <el-icon><View /></el-icon>
          答案与解析
        </div>
        <QuestionReview :answers="answers" :show-answer="showAnswer" />

        <div class="bottom-actions">
          <el-button @click="router.push('/')">返回首页</el-button>
          <el-button type="primary" @click="router.push('/wrong')">查看错题本</el-button>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.result-page {
  min-height: 100vh;
  padding-bottom: 30px;
}
.state-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 70vh;
  color: var(--brand-blue);
}

.hero {
  padding: 34px 0 30px;
  color: #fff;
}
.hero.is-pass {
  background: linear-gradient(135deg, #00a1d6 0%, #46c3e6 100%);
}
.hero.is-fail {
  background: linear-gradient(135deg, #ff7a9c 0%, #fb7299 100%);
}
.hero-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  text-align: center;
}
.hero-icon {
  filter: drop-shadow(0 4px 10px rgba(0, 0, 0, 0.15));
}
.hero-score {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.score-num {
  font-size: 54px;
  font-weight: 800;
  line-height: 1;
}
.score-full {
  font-size: 16px;
  opacity: 0.9;
}
.hero-tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: center;
}

.content {
  margin-top: -14px;
}
.pending-alert {
  margin-bottom: 12px;
  border-radius: 12px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  padding: 18px 10px;
}
.stat-item {
  text-align: center;
}
.stat-num {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 21px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.stat-num.blue {
  color: var(--brand-blue);
}
.stat-num.orange {
  color: #e6a23c;
}
.stat-num.green {
  color: var(--el-color-success);
}
.stat-num.red {
  color: var(--el-color-danger);
}
.stat-num.clock {
  font-size: 17px;
  color: var(--text-regular);
}
.stat-label {
  margin-top: 5px;
  font-size: 12px;
  color: var(--text-secondary);
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
  margin: 18px 0 4px;
}
.actions .el-button {
  flex: 1;
  min-width: 100px;
}

.bottom-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 20px;
}

@media (min-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(6, 1fr);
    padding: 22px 16px;
  }
  .actions .el-button {
    flex: none;
    padding: 0 30px;
  }
}
</style>
