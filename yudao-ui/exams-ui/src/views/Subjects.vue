<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Reading, Search } from '@element-plus/icons-vue'

import { getSimpleCategoryList } from '@/api/category'
import { getSubjectPage } from '@/api/subject'
import { GRADE_MAP } from '@/utils/exam-dict'

const router = useRouter()

const categories = ref([])
const activeCategory = ref(0)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNo = ref(1)
const pageSize = 20

async function loadCategories() {
  try {
    categories.value = (await getSimpleCategoryList()) || []
  } catch {
    categories.value = []
  }
}

async function loadList(reset = false) {
  if (reset) {
    pageNo.value = 1
    list.value = []
  }
  loading.value = true
  try {
    const data = await getSubjectPage({
      pageNo: pageNo.value,
      pageSize,
      categoryId: activeCategory.value || undefined,
      name: keyword.value?.trim() || undefined,
      status: 0
    })
    list.value = reset ? data?.list || [] : [...list.value, ...(data?.list || [])]
    total.value = data?.total || 0
  } catch {
    if (reset) list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadList(true)
}

function handleCategoryChange(id) {
  activeCategory.value = id
  loadList(true)
}

function loadMore() {
  pageNo.value += 1
  loadList(false)
}

onMounted(() => {
  loadCategories()
  loadList(true)
})
</script>

<template>
  <div class="subjects-page lx-container">
    <div class="page-head">
      <h2 class="page-title">题库</h2>
      <p class="page-sub">选择考试科目，开始你的刷题之旅</p>
    </div>

    <!-- 搜索 -->
    <el-input
      v-model="keyword"
      placeholder="搜索科目名称，如：软件设计师"
      size="large"
      clearable
      class="search-input"
      :prefix-icon="Search"
      @keyup.enter="handleSearch"
      @clear="handleSearch"
    >
      <template #append>
        <el-button @click="handleSearch">搜索</el-button>
      </template>
    </el-input>

    <!-- 大类筛选 -->
    <div class="chip-row">
      <span
        class="chip"
        :class="{ 'is-active': activeCategory === 0 }"
        @click="handleCategoryChange(0)"
      >
        全部
      </span>
      <span
        v-for="cat in categories"
        :key="cat.id"
        class="chip"
        :class="{ 'is-active': activeCategory === cat.id }"
        @click="handleCategoryChange(cat.id)"
      >
        {{ cat.name }}
      </span>
    </div>

    <!-- 科目列表 -->
    <div v-loading="loading && list.length === 0" class="subject-list">
      <div
        v-for="subject in list"
        :key="subject.id"
        class="subject-card lx-card"
        @click="router.push(`/subject/${subject.id}`)"
      >
        <div class="subject-card__icon">
          <el-icon :size="26"><Reading /></el-icon>
        </div>
        <div class="subject-card__body">
          <div class="subject-card__title-row">
            <span class="subject-card__name text-ellipsis">{{ subject.name }}</span>
            <el-tag
              v-if="subject.grade && GRADE_MAP[subject.grade]"
              :type="GRADE_MAP[subject.grade].tag"
              size="small"
            >
              {{ GRADE_MAP[subject.grade].label }}
            </el-tag>
          </div>
          <div class="subject-card__desc text-ellipsis-2">
            {{ subject.description || '精选真题 · 智能练习 · 助力上岸' }}
          </div>
          <div class="subject-card__meta">
            <span>{{ subject.categoryName || '考试科目' }}</span>
            <span>{{ subject.questionCount ?? 0 }} 题</span>
            <span>{{ subject.paperCount ?? 0 }} 套卷</span>
          </div>
        </div>
        <el-button type="primary" round class="subject-card__btn">
          进入
          <el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="没有符合条件的科目" />
    </div>

    <div v-if="list.length < total" class="load-more">
      <el-button :loading="loading" plain round @click="loadMore">加载更多</el-button>
    </div>
  </div>
</template>

<style scoped>
.subjects-page {
  padding-top: 18px;
}

.page-head {
  margin-bottom: 14px;
}
.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
}
.page-sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.search-input {
  margin-bottom: 14px;
}

.chip-row {
  display: flex;
  gap: 9px;
  overflow-x: auto;
  padding-bottom: 12px;
  scrollbar-width: none;
}
.chip-row::-webkit-scrollbar {
  display: none;
}
.chip {
  flex-shrink: 0;
  padding: 7px 16px;
  font-size: 13.5px;
  color: var(--text-regular);
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.15s;
}
.chip.is-active {
  color: #fff;
  background: var(--brand-blue);
  border-color: var(--brand-blue);
  font-weight: 600;
}

.subject-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  min-height: 120px;
}

.subject-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  cursor: pointer;
  transition: transform 0.15s;
}
.subject-card:active {
  transform: scale(0.99);
}
.subject-card__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54px;
  height: 54px;
  flex-shrink: 0;
  color: #fff;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--brand-blue), #54c7e8);
}
.subject-card__body {
  flex: 1;
  min-width: 0;
}
.subject-card__title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.subject-card__name {
  font-size: 16.5px;
  font-weight: 700;
}
.subject-card__desc {
  margin-top: 5px;
  font-size: 13px;
  color: var(--text-secondary);
}
.subject-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}
.subject-card__btn {
  flex-shrink: 0;
}

.load-more {
  display: flex;
  justify-content: center;
  padding: 18px 0 8px;
}

@media (min-width: 900px) {
  .subject-list {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
