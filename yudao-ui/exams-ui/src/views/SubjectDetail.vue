<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  Document,
  Clock,
  Coin,
  EditPen,
  VideoPlay,
  Reading
} from '@element-plus/icons-vue'

import { getSubject } from '@/api/subject'
import { getPaperPage } from '@/api/paper'
import { getSimpleKnowledgePointList } from '@/api/knowledgePoint'
import { createExamRecord, createPracticeRecord } from '@/api/record'
import { useAuthGuard } from '@/utils/auth'
import {
  ANSWER_MODE_OPTIONS,
  DIFFICULTY_OPTIONS,
  GRADE_MAP,
  PAPER_TYPE_MAP,
  PRACTICE_MODE_MAP,
  PRACTICE_TYPE_OPTIONS
} from '@/utils/exam-dict'

const route = useRoute()
const router = useRouter()
const { ensureLogin } = useAuthGuard()
const subjectId = Number(route.params.id)

const activeTab = ref(route.query.tab === 'practice' ? 'practice' : 'papers')
const subject = ref(null)
const papers = ref([])
const papersLoading = ref(false)
const points = ref([])
const pointsLoading = ref(false)
const startingPaperId = ref(0)
const startingPractice = ref(false)

const practiceForm = reactive({
  practiceMode: 1,
  // 作答模式：exam 考试 / practice 练习（逐题出答案）/ recite 背题
  answerMode: 'exam',
  knowledgePointIds: [],
  types: [],
  difficulty: null,
  questionCount: 10
})

async function loadSubject() {
  try {
    subject.value = await getSubject(subjectId)
  } catch {
    subject.value = null
  }
}

async function loadPapers() {
  papersLoading.value = true
  try {
    const data = await getPaperPage({
      pageNo: 1,
      pageSize: 50,
      subjectId,
      status: 0
    })
    papers.value = data?.list || []
  } catch {
    papers.value = []
  } finally {
    papersLoading.value = false
  }
}

async function loadPoints() {
  pointsLoading.value = true
  try {
    points.value = (await getSimpleKnowledgePointList(subjectId)) || []
  } catch {
    points.value = []
  } finally {
    pointsLoading.value = false
  }
}

function handleTabChange(name) {
  if (name === 'practice' && points.value.length === 0) {
    loadPoints()
  }
}

async function startExam(paper) {
  // 开始考试属于刷题动作：游客先登录，登录后回到当前科目
  if (!ensureLogin(`/subject/${subjectId}`)) return
  if (startingPaperId.value) return
  startingPaperId.value = paper.id
  try {
    const recordId = await createExamRecord({ paperId: paper.id })
    router.push(`/exam/run?recordId=${recordId}&answerMode=exam`)
  } catch {
    ElMessage.error('开始考试失败，请稍后重试')
  } finally {
    startingPaperId.value = 0
  }
}

async function startPractice() {
  if (!subjectId) {
    ElMessage.warning('缺少科目信息')
    return
  }
  // 游客先登录，回跳时带上 tab=practice，直接回到自定义练习面板
  if (!ensureLogin(`/subject/${subjectId}?tab=practice`)) return
  if (practiceForm.practiceMode === 1 && practiceForm.knowledgePointIds.length === 0) {
    ElMessage.warning('章节练习请至少选择一个知识点')
    return
  }
  if (startingPractice.value) return
  startingPractice.value = true
  try {
    // 字段与 StartPracticeDialog.vue 提交口径完全一致
    const payload = {
      subjectId,
      practiceMode: practiceForm.practiceMode,
      questionCount: practiceForm.questionCount,
      knowledgePointIds:
        practiceForm.practiceMode === 1 ? practiceForm.knowledgePointIds : undefined,
      types: practiceForm.types.length > 0 ? practiceForm.types : undefined,
      difficulty: practiceForm.difficulty ?? undefined
    }
    const recordId = await createPracticeRecord(payload)
    ElMessage.success('练习已开始')
    router.push(
      `/exam/run?recordId=${recordId}&answerMode=${practiceForm.answerMode}`
    )
  } catch {
    ElMessage.error('开始练习失败，请稍后重试')
  } finally {
    startingPractice.value = false
  }
}

function pointLabel(point) {
  const depth = point.depth || 0
  return `${'　'.repeat(Math.max(0, depth - 1))}${point.name}`
}

onMounted(() => {
  loadSubject()
  loadPapers()
  if (activeTab.value === 'practice') loadPoints()
})
</script>

<template>
  <div class="subject-detail">
    <!-- 顶部信息 -->
    <div class="hero">
      <div class="lx-container hero__inner">
        <el-button class="back-btn" text :icon="ArrowLeft" @click="router.back()">返回</el-button>
        <div class="hero__main">
          <div class="hero__icon">
            <el-icon :size="30"><Reading /></el-icon>
          </div>
          <div class="hero__info">
            <div class="hero__title-row">
              <h1 class="hero__name">{{ subject?.name || '科目加载中…' }}</h1>
              <el-tag
                v-if="subject?.grade && GRADE_MAP[subject.grade]"
                :type="GRADE_MAP[subject.grade].tag"
                effect="dark"
              >
                {{ GRADE_MAP[subject.grade].label }}
              </el-tag>
            </div>
            <p class="hero__desc">{{ subject?.description || '精选真题 · 智能练习 · 助力上岸' }}</p>
            <div class="hero__meta">
              <span>{{ subject?.categoryName || '考试科目' }}</span>
              <span>{{ subject?.questionCount ?? 0 }} 题目</span>
              <span>{{ subject?.paperCount ?? 0 }} 试卷</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="lx-container content">
      <el-tabs v-model="activeTab" class="detail-tabs" @tab-change="handleTabChange">
        <!-- 试卷列表 -->
        <el-tab-pane name="papers">
          <template #label>
            <span class="tab-label"><el-icon><Document /></el-icon> 试卷模考</span>
          </template>

          <div v-loading="papersLoading" class="paper-list">
            <div v-for="paper in papers" :key="paper.id" class="paper-card lx-card">
              <div class="paper-card__info">
                <div class="paper-card__name text-ellipsis">{{ paper.name }}</div>
                <div class="paper-card__tags">
                  <el-tag size="small" type="primary" effect="light">
                    {{ PAPER_TYPE_MAP[paper.type] || '试卷' }}
                  </el-tag>
                  <el-tag v-if="paper.year" size="small" type="info" effect="light">{{ paper.year }}</el-tag>
                  <el-tag v-if="paper.difficulty" size="small" :type="paper.difficulty === 3 ? 'danger' : paper.difficulty === 1 ? 'success' : 'warning'" effect="light">
                    {{ DIFFICULTY_OPTIONS.find((d) => d.value === paper.difficulty)?.label }}
                  </el-tag>
                </div>
                <div class="paper-card__meta">
                  <span><el-icon><Document /></el-icon> {{ paper.questionCount ?? 0 }} 题</span>
                  <span><el-icon><Coin /></el-icon> 满分 {{ paper.fullScore ?? '-' }} / 及格 {{ paper.passScore ?? '-' }}</span>
                  <span><el-icon><Clock /></el-icon> {{ paper.duration ? paper.duration + ' 分钟' : '不限时' }}</span>
                </div>
                <div v-if="paper.description" class="paper-card__desc text-ellipsis-2">
                  {{ paper.description }}
                </div>
              </div>
              <el-button
                type="primary"
                round
                :loading="startingPaperId === paper.id"
                @click="startExam(paper)"
              >
                <el-icon class="el-icon--left"><VideoPlay /></el-icon>
                开始考试
              </el-button>
            </div>
            <el-empty v-if="!papersLoading && papers.length === 0" description="该科目暂未发布试卷" />
          </div>
        </el-tab-pane>

        <!-- 练习配置 -->
        <el-tab-pane name="practice">
          <template #label>
            <span class="tab-label"><el-icon><EditPen /></el-icon> 自定义练习</span>
          </template>

          <div class="practice-card lx-card" v-loading="pointsLoading">
            <el-form label-position="top" class="practice-form">
              <!-- 作答模式：考试 / 练习 / 背题 -->
              <el-form-item label="作答模式">
                <div class="answer-mode-grid">
                  <button
                    v-for="m in ANSWER_MODE_OPTIONS"
                    :key="m.value"
                    type="button"
                    class="answer-mode-card"
                    :class="{ 'is-active': practiceForm.answerMode === m.value }"
                    @click="practiceForm.answerMode = m.value"
                  >
                    <span class="answer-mode-card__label">
                      <i class="answer-mode-card__radio" />
                      {{ m.label }}
                    </span>
                    <span class="answer-mode-card__desc">{{ m.desc }}</span>
                  </button>
                </div>
              </el-form-item>

              <el-form-item label="练习模式">
                <el-radio-group v-model="practiceForm.practiceMode">
                  <el-radio-button :value="1">{{ PRACTICE_MODE_MAP[1] }}</el-radio-button>
                  <el-radio-button :value="2">{{ PRACTICE_MODE_MAP[2] }}</el-radio-button>
                  <el-radio-button :value="3">{{ PRACTICE_MODE_MAP[3] }}</el-radio-button>
                </el-radio-group>
                <div class="form-tip">
                  {{
                    practiceForm.practiceMode === 1
                      ? '章节练习：选择一个或多个知识点，服务端会自动包含其子知识点。'
                      : practiceForm.practiceMode === 2
                        ? '随机练习：按科目、题型与难度随机抽题。'
                        : '真题练习：按科目抽取历年真题题目。'
                  }}
                </div>
              </el-form-item>

              <el-form-item v-if="practiceForm.practiceMode === 1" label="知识点（可多选）">
                <el-select
                  v-model="practiceForm.knowledgePointIds"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  filterable
                  placeholder="请选择一个或多个知识点"
                  class="full-width"
                >
                  <el-option
                    v-for="point in points"
                    :key="point.id"
                    :label="pointLabel(point)"
                    :value="point.id"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="题型范围（留空为不限）">
                <el-checkbox-group v-model="practiceForm.types" class="type-group">
                  <el-checkbox
                    v-for="item in PRACTICE_TYPE_OPTIONS"
                    :key="item.value"
                    :value="item.value"
                    border
                  >
                    {{ item.label }}
                  </el-checkbox>
                </el-checkbox-group>
              </el-form-item>

              <el-form-item label="题目难度（留空为不限）">
                <el-radio-group v-model="practiceForm.difficulty">
                  <el-radio-button :value="null">不限</el-radio-button>
                  <el-radio-button v-for="d in DIFFICULTY_OPTIONS" :key="d.value" :value="d.value">
                    {{ d.label }}
                  </el-radio-button>
                </el-radio-group>
              </el-form-item>

              <el-form-item :label="`抽题数量：${practiceForm.questionCount} 题（单次最多 50 题）`">
                <el-slider
                  v-model="practiceForm.questionCount"
                  :min="1"
                  :max="50"
                  :step="1"
                  show-stops
                  class="count-slider"
                />
              </el-form-item>

              <el-button
                type="primary"
                size="large"
                round
                class="start-btn"
                :loading="startingPractice"
                @click="startPractice"
              >
                <el-icon class="el-icon--left"><VideoPlay /></el-icon>
                {{
                  practiceForm.answerMode === 'recite'
                    ? '开始背题'
                    : practiceForm.answerMode === 'practice'
                      ? '开始练习 · 逐题出答案'
                      : '开始考试模式练习'
                }}
              </el-button>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<style scoped>
.subject-detail {
  padding-bottom: 20px;
}

.hero {
  background: linear-gradient(135deg, #00a1d6 0%, #39b9e2 55%, #7ed6f0 100%);
  color: #fff;
  padding-bottom: 26px;
}
.hero__inner {
  padding-top: 10px;
}
.back-btn {
  color: #fff;
  font-size: 14px;
  margin-left: -8px;
}
.back-btn :deep(.el-icon) {
  color: #fff;
}
.hero__main {
  display: flex;
  gap: 16px;
  margin-top: 6px;
}
.hero__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 62px;
  height: 62px;
  flex-shrink: 0;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.35);
}
.hero__info {
  flex: 1;
  min-width: 0;
}
.hero__title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.hero__name {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
}
.hero__desc {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.7;
  opacity: 0.92;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.hero__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 10px;
  font-size: 12.5px;
  opacity: 0.95;
}

/* Tab 行以白色分段卡片形式悬浮在蓝色 Hero 与内容区交界处（红框区域样式调整） */
.content {
  position: relative;
  z-index: 2;
  margin-top: -20px;
}
.detail-tabs {
  background: transparent;
}
.detail-tabs :deep(.el-tabs__header) {
  margin: 0 0 16px;
  padding: 6px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(31, 35, 41, 0.1);
}
.detail-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}
.detail-tabs :deep(.el-tabs__nav) {
  display: flex;
  width: 100%;
  border: none;
}
.detail-tabs :deep(.el-tabs__active-bar) {
  display: none;
}
.detail-tabs :deep(.el-tabs__item) {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1;
  height: 42px;
  line-height: 1;
  padding: 0 !important;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-regular);
  border-radius: 12px;
  transition: color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}
.detail-tabs :deep(.el-tabs__item:hover:not(.is-active)) {
  color: var(--brand-blue);
  background: var(--brand-blue-light);
}
.detail-tabs :deep(.el-tabs__item.is-active) {
  color: #fff;
  background: linear-gradient(90deg, #00a1d6 0%, #35b6e0 100%);
  box-shadow: 0 4px 12px rgba(0, 161, 214, 0.32);
}
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

/* 作答模式选择卡片（考试 / 练习 / 背题） */
.answer-mode-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
  width: 100%;
}
.answer-mode-card {
  width: 100%;
  padding: 12px 14px;
  text-align: left;
  background: #f7f8fa;
  border: 1.5px solid var(--border-color);
  border-radius: 14px;
  cursor: pointer;
  transition: border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease,
    transform 0.18s ease;
}
.answer-mode-card:hover {
  border-color: #9fdcf0;
  background: var(--brand-blue-light);
}
.answer-mode-card.is-active {
  background: linear-gradient(135deg, #eaf8ff 0%, #f5fbff 100%);
  border-color: var(--brand-blue);
  box-shadow: 0 4px 14px rgba(0, 161, 214, 0.16);
}
.answer-mode-card__label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 800;
  color: var(--text-primary);
}
.answer-mode-card__radio {
  position: relative;
  flex-shrink: 0;
  width: 16px;
  height: 16px;
  border: 2px solid #c0c4cc;
  border-radius: 50%;
  transition: border-color 0.18s ease;
}
.answer-mode-card.is-active .answer-mode-card__radio {
  border-color: var(--brand-blue);
}
.answer-mode-card.is-active .answer-mode-card__radio::after {
  content: '';
  position: absolute;
  inset: 3px;
  background: var(--brand-blue);
  border-radius: 50%;
}
.answer-mode-card__desc {
  display: block;
  margin-top: 6px;
  padding-left: 24px;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--text-secondary);
}
@media (min-width: 640px) {
  .answer-mode-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .answer-mode-card__desc {
    padding-left: 0;
  }
}
@media (min-width: 900px) {
  .detail-tabs :deep(.el-tabs__header) {
    max-width: 480px;
  }
}

.paper-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  min-height: 100px;
}
.paper-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px;
}
.paper-card__name {
  font-size: 16.5px;
  font-weight: 700;
}
.paper-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 9px;
}
.paper-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--text-secondary);
}
.paper-card__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.paper-card__desc {
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--text-secondary);
}
.paper-card .el-button {
  align-self: stretch;
}

.practice-card {
  padding: 20px 18px;
}
.full-width {
  width: 100%;
}
.form-tip {
  margin-top: 8px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-secondary);
}
.type-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.type-group :deep(.el-checkbox) {
  margin-right: 0;
  border-radius: 10px;
}
.count-slider {
  padding: 6px 8px 0;
}
.start-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  font-weight: 700;
  margin-top: 6px;
}

@media (min-width: 900px) {
  .hero {
    padding-bottom: 34px;
  }
  .hero__name {
    font-size: 28px;
  }
  .paper-card {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }
  .paper-card .el-button {
    align-self: center;
    flex-shrink: 0;
    padding: 0 26px;
  }
  .practice-card {
    padding: 28px 32px;
    max-width: 760px;
  }
}
</style>
