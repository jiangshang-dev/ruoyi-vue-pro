<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Delete,
  RefreshRight,
  CircleCheck,
  View,
  WarningFilled
} from '@element-plus/icons-vue'

import { getSimpleSubjectList } from '@/api/subject'
import {
  deleteWrongQuestion,
  getUnmasteredCount,
  getWrongQuestionPage,
  updateWrongQuestion
} from '@/api/wrongQuestion'
import { createPracticeRecord } from '@/api/record'
import {
  formatDateTime,
  questionTypeLabel,
  questionTypeTag,
  stripHtml
} from '@/utils/exam-dict'

const router = useRouter()

const subjects = ref([])
const list = ref([])
const total = ref(0)
const unmasteredCount = ref(0)
const loading = ref(false)
const starting = ref(false)
const pageNo = ref(1)
const pageSize = 10

const query = reactive({
  subjectId: undefined,
  mastered: undefined
})

const filters = [
  { label: '全部', value: undefined },
  { label: '未掌握', value: false },
  { label: '已掌握', value: true }
]
const activeFilter = ref(undefined)

const detailVisible = ref(false)
const detailData = ref(null)

async function loadSubjects() {
  try {
    subjects.value = (await getSimpleSubjectList()) || []
  } catch {
    subjects.value = []
  }
}

async function loadUnmastered() {
  try {
    unmasteredCount.value = await getUnmasteredCount(query.subjectId)
  } catch {
    unmasteredCount.value = 0
  }
}

async function loadList(reset = false) {
  if (reset) {
    pageNo.value = 1
    list.value = []
  }
  loading.value = true
  try {
    const data = await getWrongQuestionPage({
      pageNo: pageNo.value,
      pageSize,
      subjectId: query.subjectId,
      mastered: query.mastered
    })
    list.value = reset ? data?.list || [] : [...list.value, ...(data?.list || [])]
    total.value = data?.total || 0
  } catch {
    if (reset) list.value = []
  } finally {
    loading.value = false
  }
}

function handleSubjectChange() {
  loadList(true)
  loadUnmastered()
}

function handleFilter(value) {
  activeFilter.value = value
  query.mastered = value
  loadList(true)
}

function loadMore() {
  pageNo.value += 1
  loadList(false)
}

async function handleMaster(row) {
  const mastered = !row.mastered
  try {
    await ElMessageBox.confirm(
      mastered ? '确定将该错题标记为已掌握吗？' : '确定重新标记为未掌握吗？',
      '提示',
      { confirmButtonText: '确定', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await updateWrongQuestion({ id: row.id, mastered })
  ElMessage.success('更新成功')
  loadList(true)
  loadUnmastered()
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定将该题从错题本移除吗？', '移除错题', {
      confirmButtonText: '移除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  await deleteWrongQuestion(row.id)
  ElMessage.success('已移除')
  loadList(true)
  loadUnmastered()
}

function showDetail(row) {
  detailData.value = row
  detailVisible.value = true
}

/**
 * 错题重做：契约层面通过 create-practice 的 practiceMode=4 实现
 * （从错题本抽取未掌握题目，支持按科目过滤），不支持指定单题 id。
 */
async function practiceWrong(row) {
  if (starting.value) return
  starting.value = true
  try {
    const recordId = await createPracticeRecord({
      subjectId: row?.subjectId || query.subjectId || subjects.value[0]?.id,
      practiceMode: 4,
      questionCount: 10
    })
    router.push(`/exam/run?recordId=${recordId}&mode=practice`)
  } catch {
    ElMessage.error('开启错题练习失败，请稍后重试')
  } finally {
    starting.value = false
  }
}

onMounted(() => {
  loadSubjects()
  loadList(true)
  loadUnmastered()
})
</script>

<template>
  <div class="wrong-page lx-container">
    <div class="page-head">
      <div>
        <h2 class="page-title">
          <el-icon class="title-icon"><WarningFilled /></el-icon>
          错题本
        </h2>
        <p class="page-sub">还有 <b class="count">{{ unmasteredCount }}</b> 道未掌握错题，攻克它们吧</p>
      </div>
      <el-button
        type="warning"
        round
        :loading="starting"
        @click="practiceWrong(null)"
      >
        <el-icon class="el-icon--left"><RefreshRight /></el-icon>
        错题重做
      </el-button>
    </div>

    <!-- 筛选 -->
    <div class="filter-bar lx-card">
      <el-select
        v-model="query.subjectId"
        placeholder="全部科目"
        clearable
        filterable
        class="subject-select"
        @change="handleSubjectChange"
      >
        <el-option v-for="s in subjects" :key="s.id" :label="s.name" :value="s.id" />
      </el-select>
      <div class="filter-chips">
        <span
          v-for="f in filters"
          :key="String(f.value)"
          class="filter-chip"
          :class="{ 'is-active': activeFilter === f.value }"
          @click="handleFilter(f.value)"
        >
          {{ f.label }}
        </span>
      </div>
    </div>

    <!-- 列表 -->
    <div v-loading="loading && list.length === 0" class="wrong-list">
      <div v-for="row in list" :key="row.id" class="wrong-card lx-card">
        <div class="wrong-card__top" @click="showDetail(row)">
          <el-tag :type="questionTypeTag(row.questionType)" size="small">
            {{ questionTypeLabel(row.questionType) }}
          </el-tag>
          <el-tag v-if="row.mastered" type="success" size="small" effect="light">已掌握</el-tag>
          <el-tag v-else type="danger" size="small" effect="light">未掌握</el-tag>
          <span class="wrong-card__subject text-ellipsis">{{ row.subjectName || '考试科目' }}</span>
          <span class="wrong-card__times">错 {{ row.wrongCount || 1 }} 次</span>
        </div>

        <div class="wrong-card__content text-ellipsis-2" @click="showDetail(row)">
          {{ stripHtml(row.questionContent, 160) || '（题干缺失）' }}
        </div>

        <div class="wrong-card__foot">
          <span class="wrong-card__time">最近错误：{{ formatDateTime(row.lastWrongTime || row.createTime) }}</span>
          <div class="wrong-card__actions">
            <el-button text size="small" @click="showDetail(row)">
              <el-icon><View /></el-icon>解析
            </el-button>
            <el-button
              text
              size="small"
              :type="row.mastered ? 'info' : 'success'"
              @click="handleMaster(row)"
            >
              <el-icon><CircleCheck /></el-icon>{{ row.mastered ? '取消掌握' : '已掌握' }}
            </el-button>
            <el-button text size="small" type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>移除
            </el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="暂无错题，继续保持！" />
    </div>

    <div v-if="list.length < total" class="load-more">
      <el-button :loading="loading" plain round @click="loadMore">加载更多</el-button>
    </div>

    <!-- 解析弹窗 -->
    <el-dialog v-model="detailVisible" title="错题详情" width="92%" top="6vh" class="detail-dialog">
      <div v-if="detailData" class="detail-body">
        <div class="detail-tags">
          <el-tag :type="questionTypeTag(detailData.questionType)" size="small">
            {{ questionTypeLabel(detailData.questionType) }}
          </el-tag>
          <el-tag size="small" type="info" effect="plain">{{ detailData.subjectName }}</el-tag>
          <span class="muted">错误 {{ detailData.wrongCount || 1 }} 次</span>
        </div>
        <div class="detail-content exam-html" v-html="detailData.questionContent" />
        <div v-if="detailData.lastAnswer" class="detail-row">
          <span class="answer-label">我的答案：</span>
          <span class="wrong-text">{{ detailData.lastAnswer }}</span>
        </div>
        <div v-if="detailData.questionAnswer" class="detail-row">
          <span class="answer-label">正确答案：</span>
          <span class="correct-text">{{ detailData.questionAnswer }}</span>
        </div>
        <div v-if="detailData.analysis" class="analysis-box">
          <div class="analysis-title">答案解析</div>
          <div class="exam-html" v-html="detailData.analysis" />
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="warning" :loading="starting" @click="detailVisible = false; practiceWrong(detailData)">
          错题重做
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.wrong-page {
  padding-top: 18px;
}
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.page-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 22px;
  font-weight: 800;
}
.title-icon {
  color: #fb7299;
}
.page-sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}
.page-sub .count {
  color: var(--brand-pink);
  font-size: 15px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  margin-bottom: 14px;
}
.subject-select {
  width: 150px;
  flex-shrink: 0;
}
.filter-chips {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  scrollbar-width: none;
}
.filter-chips::-webkit-scrollbar {
  display: none;
}
.filter-chip {
  flex-shrink: 0;
  padding: 6px 14px;
  font-size: 13px;
  color: var(--text-regular);
  background: #f4f5f7;
  border-radius: 999px;
  cursor: pointer;
}
.filter-chip.is-active {
  color: #fff;
  background: var(--brand-pink);
  font-weight: 600;
}

.wrong-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}
.wrong-card {
  padding: 14px 16px;
}
.wrong-card__top {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.wrong-card__subject {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
}
.wrong-card__times {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--brand-pink);
  font-weight: 600;
}
.wrong-card__content {
  margin-top: 9px;
  font-size: 14.5px;
  line-height: 1.75;
  color: var(--text-main);
  cursor: pointer;
}
.wrong-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-color);
  flex-wrap: wrap;
}
.wrong-card__time {
  font-size: 12px;
  color: var(--text-secondary);
}
.wrong-card__actions {
  display: flex;
  gap: 2px;
}

.load-more {
  display: flex;
  justify-content: center;
  padding: 18px 0 8px;
}

.detail-body {
  font-size: 14.5px;
  line-height: 1.85;
}
.detail-tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.muted {
  color: var(--text-secondary);
  font-size: 13px;
}
.detail-content {
  margin-bottom: 10px;
}
.detail-row {
  margin-top: 8px;
}
.answer-label {
  font-weight: 700;
}
.wrong-text {
  color: var(--el-color-danger);
  font-weight: 600;
}
.correct-text {
  color: var(--el-color-success);
  font-weight: 600;
}
.analysis-box {
  padding: 12px 16px;
  margin-top: 14px;
  background: #fff8e6;
  border-radius: 12px;
}
.analysis-title {
  font-weight: 800;
  color: #b88230;
  margin-bottom: 6px;
}

@media (min-width: 900px) {
  .wrong-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
