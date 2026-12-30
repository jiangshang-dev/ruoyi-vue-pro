<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, StarFilled, View } from '@element-plus/icons-vue'

import { getSimpleSubjectList } from '@/api/subject'
import { deleteFavorite, getFavoritePage } from '@/api/favorite'
import {
  formatDateTime,
  questionTypeLabel,
  questionTypeTag,
  stripHtml
} from '@/utils/exam-dict'

const subjects = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNo = ref(1)
const pageSize = 10

const query = reactive({ subjectId: undefined })

const detailVisible = ref(false)
const detailData = ref(null)

async function loadSubjects() {
  try {
    subjects.value = (await getSimpleSubjectList()) || []
  } catch {
    subjects.value = []
  }
}

async function loadList(reset = false) {
  if (reset) {
    pageNo.value = 1
    list.value = []
  }
  loading.value = true
  try {
    const data = await getFavoritePage({
      pageNo: pageNo.value,
      pageSize,
      subjectId: query.subjectId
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
}

function loadMore() {
  pageNo.value += 1
  loadList(false)
}

function showDetail(row) {
  detailData.value = row
  detailVisible.value = true
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm('确定取消收藏该题目吗？', '取消收藏', {
      confirmButtonText: '取消收藏',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  await deleteFavorite(row.id)
  ElMessage.success('已取消收藏')
  loadList(true)
}

onMounted(() => {
  loadSubjects()
  loadList(true)
})
</script>

<template>
  <div class="fav-page lx-container">
    <div class="page-head">
      <h2 class="page-title">
        <el-icon class="title-icon"><StarFilled /></el-icon>
        我的收藏
      </h2>
      <p class="page-sub">收藏的精品题目，随时回顾复习</p>
    </div>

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
    </div>

    <div v-loading="loading && list.length === 0" class="fav-list">
      <div v-for="row in list" :key="row.id" class="fav-card lx-card">
        <div class="fav-card__top" @click="showDetail(row)">
          <el-tag :type="questionTypeTag(row.questionType)" size="small">
            {{ questionTypeLabel(row.questionType) }}
          </el-tag>
          <span class="fav-card__subject text-ellipsis">{{ row.subjectName || '考试科目' }}</span>
          <span class="fav-card__time">{{ formatDateTime(row.createTime) }}</span>
        </div>
        <div class="fav-card__content text-ellipsis-3" @click="showDetail(row)">
          {{ stripHtml(row.questionContent, 200) || '（题干缺失）' }}
        </div>
        <div class="fav-card__foot">
          <el-button text size="small" type="primary" @click="showDetail(row)">
            <el-icon><View /></el-icon>查看解析
          </el-button>
          <el-button text size="small" type="danger" @click="handleCancel(row)">
            <el-icon><Delete /></el-icon>取消收藏
          </el-button>
        </div>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="还没有收藏题目，去题库看看吧" />
    </div>

    <div v-if="list.length < total" class="load-more">
      <el-button :loading="loading" plain round @click="loadMore">加载更多</el-button>
    </div>

    <!-- 题目解析弹窗（收藏 VO 自带答案与解析快照） -->
    <el-dialog v-model="detailVisible" title="题目解析" width="92%" top="6vh">
      <div v-if="detailData" class="detail-body">
        <div class="detail-tags">
          <el-tag :type="questionTypeTag(detailData.questionType)" size="small">
            {{ questionTypeLabel(detailData.questionType) }}
          </el-tag>
          <el-tag size="small" type="info" effect="plain">{{ detailData.subjectName }}</el-tag>
        </div>
        <div class="detail-content exam-html" v-html="detailData.questionContent" />
        <div v-if="detailData.questionAnswer" class="detail-row">
          <span class="answer-label">正确答案：</span>
          <span class="correct-text">{{ detailData.questionAnswer }}</span>
        </div>
        <div v-if="detailData.analysis" class="analysis-box">
          <div class="analysis-title">答案解析</div>
          <div class="exam-html" v-html="detailData.analysis" />
        </div>
        <el-empty
          v-else
          description="本题暂无解析快照，可在答题记录中查看完整解析"
          :image-size="70"
        />
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="danger" plain @click="detailVisible = false; handleCancel(detailData)">
          取消收藏
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.fav-page {
  padding-top: 18px;
}
.page-head {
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
  color: #f7b500;
}
.page-sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.filter-bar {
  padding: 12px 14px;
  margin-bottom: 14px;
}
.subject-select {
  width: 100%;
  max-width: 260px;
}

.fav-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}
.fav-card {
  padding: 14px 16px;
}
.fav-card__top {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.fav-card__subject {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
}
.fav-card__time {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--text-secondary);
}
.fav-card__content {
  margin-top: 9px;
  font-size: 14.5px;
  line-height: 1.75;
  cursor: pointer;
}
.fav-card__foot {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-color);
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
  gap: 8px;
  margin-bottom: 12px;
}
.detail-row {
  margin-top: 10px;
}
.answer-label {
  font-weight: 700;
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
  .fav-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
