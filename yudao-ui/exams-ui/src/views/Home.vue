<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Coin,
  EditPen,
  Document,
  WarningFilled,
  StarFilled,
  ArrowRight,
  Clock,
  Reading
} from '@element-plus/icons-vue'

import FlameIcon from '@/components/FlameIcon.vue'

import { getLearnerProfile } from '@/api/learner'
import { getSimpleCategoryList } from '@/api/category'
import { getSubjectPage } from '@/api/subject'
import { getPaperPage } from '@/api/paper'
import { createExamRecord } from '@/api/record'
import { useUserStore } from '@/store/user'
import { useAuthGuard } from '@/utils/auth'
import { GRADE_MAP, PAPER_TYPE_MAP } from '@/utils/exam-dict'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { ensureLogin } = useAuthGuard()

const isLogin = computed(() => userStore.isLogin)

const profile = ref(null)
const categories = ref([])
const subjects = ref([])
const papers = ref([])

const activeCategory = ref(0)
const loadingSubjects = ref(false)
const loadingPapers = ref(false)
const startingPaperId = ref(0)

const quickEntries = [
  { key: 'daily', label: '每日练习', desc: '每天十题', icon: EditPen, color: '#00a1d6', path: '/subjects' },
  { key: 'exam', label: '模拟考试', desc: '真题模拟', icon: Document, color: '#fb7299', path: '/subjects' },
  { key: 'wrong', label: '错题本', desc: '攻克薄弱', icon: WarningFilled, color: '#ff9f43', path: '/wrong' },
  { key: 'fav', label: '我的收藏', desc: '精品好题', icon: StarFilled, color: '#f7b500', path: '/favorite' }
]

const banners = [
  {
    title: '软考真题集训',
    sub: '历年真题 · 真实模考 · 查漏补缺',
    bg: 'linear-gradient(120deg, #00a1d6 0%, #36c5e8 100%)',
    path: '/subjects'
  },
  {
    title: '每日一练',
    sub: '每天刷一点，上岸稳一点',
    bg: 'linear-gradient(120deg, #fb7299 0%, #ff9eb8 100%)',
    path: '/subjects'
  },
  {
    title: '错题攻克计划',
    sub: '错题重做 · 标记掌握 · 不再丢分',
    bg: 'linear-gradient(120deg, #6c5ce7 0%, #8e7bff 100%)',
    path: '/wrong'
  }
]

const filteredSubjects = computed(() => {
  if (!activeCategory.value) return subjects.value
  return subjects.value.filter((item) => item.categoryId === activeCategory.value)
})

async function loadProfile() {
  try {
    const data = await getLearnerProfile()
    profile.value = data
    userStore.setUser({ ...(userStore.userInfo || {}), ...data })
  } catch {
    /* 未登录或接口未就绪时使用本地用户信息 */
  }
}

async function loadCategories() {
  try {
    categories.value = (await getSimpleCategoryList()) || []
  } catch {
    categories.value = []
  }
}

async function loadSubjects() {
  loadingSubjects.value = true
  try {
    const data = await getSubjectPage({ pageNo: 1, pageSize: 100, status: 0 })
    subjects.value = data?.list || []
  } catch {
    subjects.value = []
  } finally {
    loadingSubjects.value = false
  }
}

async function loadPapers() {
  loadingPapers.value = true
  try {
    const data = await getPaperPage({ pageNo: 1, pageSize: 6, status: 0 })
    papers.value = data?.list || []
  } catch {
    papers.value = []
  } finally {
    loadingPapers.value = false
  }
}

function go(path) {
  router.push(path)
}

/** 游客登录引导（登录后回到首页） */
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function goSubject(id) {
  router.push(`/subject/${id}`)
}

async function startPaper(paper) {
  // 开始考试属于刷题动作：游客先登录，登录后回到首页再点一次即可
  if (!ensureLogin('/')) return
  if (startingPaperId.value) return
  startingPaperId.value = paper.id
  try {
    const recordId = await createExamRecord({ paperId: paper.id })
    router.push(`/exam/run?recordId=${recordId}&mode=exam`)
  } catch {
    ElMessage.error('开始考试失败，请稍后重试')
  } finally {
    startingPaperId.value = 0
  }
}

onMounted(() => {
  // 个人积分/连续天数仅登录后加载；游客仍可浏览大类、科目与试卷
  if (userStore.isLogin) {
    loadProfile()
  }
  loadCategories()
  loadSubjects()
  loadPapers()
})
</script>

<template>
  <div class="home lx-container">
    <!-- 顶部欢迎区：登录态展示学习数据，游客展示登录引导 -->
    <section class="hello lx-card" @click="isLogin ? go('/profile') : goLogin()">
      <el-avatar :size="48" :src="isLogin ? profile?.avatar || userStore.avatar : ''" class="hello__avatar">
        {{ isLogin ? (profile?.nickname || userStore.nickname || '刷').slice(0, 1) : '客' }}
      </el-avatar>
      <div class="hello__info">
        <template v-if="isLogin">
          <div class="hello__name">
            {{ profile?.nickname || userStore.nickname || '刷题同学' }}
          </div>
          <div class="hello__sub">
            <span class="flame">
              <el-icon><FlameIcon /></el-icon>
              连续 {{ profile?.continuousDays ?? 0 }} 天
            </span>
            <span class="hello__points">
              <el-icon><Coin /></el-icon>
              {{ profile?.totalPoints ?? 0 }} 积分
            </span>
          </div>
        </template>
        <template v-else>
          <div class="hello__name">登录 / 注册</div>
          <div class="hello__sub hello__sub--guest">
            登录后同步积分、错题本与我的收藏
          </div>
        </template>
      </div>
      <el-icon class="hello__arrow"><ArrowRight /></el-icon>
    </section>

    <!-- 签到状态卡：登录态展示今日签到；游客展示积分玩法引导 -->
    <section v-if="isLogin" class="sign-card">
      <div class="sign-left">
        <div class="sign-title">
          <span class="sign-badge">✓</span> 今日已签到
        </div>
        <div class="sign-desc">已连续签到 {{ profile?.continuousDays ?? 0 }} 天，坚持就是胜利</div>
      </div>
      <div class="sign-right">
        <div class="sign-reward">明日奖励</div>
        <div class="sign-points">+5 积分</div>
      </div>
    </section>
    <section v-else class="sign-card sign-card--guest">
      <div class="sign-left">
        <div class="sign-title">
          <span class="sign-badge">🎁</span> 登录领每日积分
        </div>
        <div class="sign-desc">每日登录领积分，连续 7 天还有额外奖励，做题也能赚积分</div>
      </div>
      <el-button class="sign-login-btn" round size="default" @click.stop="goLogin">去登录</el-button>
    </section>

    <!-- Banner 轮播 -->
    <el-carousel height="132px" arrow="never" indicator-position="outside" class="banner">
      <el-carousel-item v-for="(banner, idx) in banners" :key="idx">
        <div class="banner__item" :style="{ background: banner.bg }" @click="go(banner.path)">
          <div class="banner__title">{{ banner.title }}</div>
          <div class="banner__sub">{{ banner.sub }}</div>
          <div class="banner__go">立即查看 <el-icon><ArrowRight /></el-icon></div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <!-- 快捷入口 -->
    <section class="quick-grid">
      <div
        v-for="entry in quickEntries"
        :key="entry.key"
        class="quick-item lx-card"
        @click="go(entry.path)"
      >
        <div class="quick-icon" :style="{ background: entry.color + '1a', color: entry.color }">
          <el-icon :size="24"><component :is="entry.icon" /></el-icon>
        </div>
        <div class="quick-label">{{ entry.label }}</div>
        <div class="quick-desc">{{ entry.desc }}</div>
      </div>
    </section>

    <!-- 考试大类 / 科目 -->
    <div class="lx-section-title">
      考试科目
      <span class="more" @click="go('/subjects')">全部题库 ›</span>
    </div>

    <div class="chip-row">
      <span
        class="chip"
        :class="{ 'is-active': activeCategory === 0 }"
        @click="activeCategory = 0"
      >
        全部
      </span>
      <span
        v-for="cat in categories"
        :key="cat.id"
        class="chip"
        :class="{ 'is-active': activeCategory === cat.id }"
        @click="activeCategory = cat.id"
      >
        {{ cat.name }}
      </span>
    </div>

    <div v-loading="loadingSubjects" class="subject-grid">
      <div
        v-for="subject in filteredSubjects"
        :key="subject.id"
        class="subject-card lx-card"
        @click="goSubject(subject.id)"
      >
        <div class="subject-card__head">
          <div class="subject-card__icon">
            <el-icon :size="22"><Reading /></el-icon>
          </div>
          <div class="subject-card__name text-ellipsis">{{ subject.name }}</div>
          <el-tag
            v-if="subject.grade && GRADE_MAP[subject.grade]"
            :type="GRADE_MAP[subject.grade].tag"
            size="small"
            effect="light"
          >
            {{ GRADE_MAP[subject.grade].label }}
          </el-tag>
        </div>
        <div class="subject-card__desc text-ellipsis-2">
          {{ subject.description || '精选真题 · 智能练习 · 助力上岸' }}
        </div>
        <div class="subject-card__meta">
          <span>{{ subject.questionCount ?? 0 }} 题</span>
          <span>{{ subject.paperCount ?? 0 }} 套卷</span>
          <span class="subject-card__enter">进入 <el-icon><ArrowRight /></el-icon></span>
        </div>
      </div>
      <el-empty
        v-if="!loadingSubjects && filteredSubjects.length === 0"
        description="暂无开放科目"
        :image-size="90"
      />
    </div>

    <!-- 推荐试卷 -->
    <div class="lx-section-title">
      推荐试卷
      <span class="more" @click="go('/subjects')">更多试卷 ›</span>
    </div>

    <div v-loading="loadingPapers" class="paper-list">
      <div v-for="paper in papers" :key="paper.id" class="paper-card lx-card">
        <div class="paper-card__main" @click="goSubject(paper.subjectId)">
          <div class="paper-card__name text-ellipsis">{{ paper.name }}</div>
          <div class="paper-card__tags">
            <el-tag size="small" type="primary" effect="light">
              {{ PAPER_TYPE_MAP[paper.type] || '试卷' }}
            </el-tag>
            <el-tag v-if="paper.year" size="small" type="info" effect="light">{{ paper.year }}</el-tag>
          </div>
          <div class="paper-card__meta">
            <span><el-icon><Document /></el-icon> {{ paper.questionCount ?? 0 }} 题</span>
            <span><el-icon><Coin /></el-icon> {{ paper.fullScore ?? 0 }} 分</span>
            <span><el-icon><Clock /></el-icon> {{ paper.duration ? paper.duration + ' 分钟' : '不限时' }}</span>
          </div>
        </div>
        <el-button
          type="primary"
          round
          size="small"
          class="paper-card__btn"
          :loading="startingPaperId === paper.id"
          @click="startPaper(paper)"
        >
          开始考试
        </el-button>
      </div>
      <el-empty
        v-if="!loadingPapers && papers.length === 0"
        description="暂无可参加的试卷"
        :image-size="90"
      />
    </div>
  </div>
</template>

<style scoped>
.home {
  padding-top: 14px;
}

/* 欢迎区 */
.hello {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  cursor: pointer;
}
.hello__avatar {
  background: linear-gradient(135deg, var(--brand-blue), #6fd3ef);
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  flex-shrink: 0;
}
.hello__info {
  flex: 1;
  min-width: 0;
}
.hello__name {
  font-size: 18px;
  font-weight: 800;
}
.hello__sub {
  display: flex;
  gap: 14px;
  margin-top: 5px;
  font-size: 12.5px;
  color: var(--text-regular);
}
.flame {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: #ff7a00;
  font-weight: 600;
}
.hello__points {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: #b8741a;
  font-weight: 600;
}
.hello__sub--guest {
  color: var(--text-secondary);
}
.hello__arrow {
  color: var(--text-secondary);
}

/* 签到卡 */
.sign-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding: 14px 18px;
  border-radius: var(--card-radius);
  color: #fff;
  background: linear-gradient(110deg, #ff8a5c 0%, #fb7299 100%);
  box-shadow: 0 6px 18px rgba(251, 114, 153, 0.28);
}
.sign-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 16px;
  font-weight: 800;
}
.sign-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  font-size: 12px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
}
.sign-desc {
  margin-top: 4px;
  font-size: 12px;
  opacity: 0.92;
}
.sign-right {
  text-align: center;
  padding-left: 14px;
  border-left: 1px solid rgba(255, 255, 255, 0.35);
}
.sign-reward {
  font-size: 11px;
  opacity: 0.9;
}
.sign-points {
  font-size: 18px;
  font-weight: 800;
}
/* 游客积分引导卡：改用 B 站蓝渐变，与登录态粉色签到卡区分 */
.sign-card--guest {
  background: linear-gradient(110deg, #00a1d6 0%, #36c5e8 100%);
  box-shadow: 0 6px 18px rgba(0, 161, 214, 0.28);
}
.sign-login-btn {
  flex-shrink: 0;
  padding: 9px 22px;
  font-weight: 700;
  color: var(--brand-blue);
  background: #fff;
  border: none;
}
.sign-login-btn:hover {
  color: var(--brand-pink);
  background: #fff;
}

/* Banner */
.banner {
  margin-top: 14px;
  border-radius: var(--card-radius);
  overflow: hidden;
}
.banner :deep(.el-carousel__container) {
  border-radius: var(--card-radius);
}
.banner__item {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  height: 100%;
  padding: 0 24px;
  color: #fff;
  cursor: pointer;
}
.banner__title {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 1px;
}
.banner__sub {
  margin-top: 6px;
  font-size: 13px;
  opacity: 0.92;
}
.banner__go {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  margin-top: 12px;
  padding: 5px 14px;
  font-size: 12px;
  font-weight: 600;
  width: fit-content;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.22);
}

/* 快捷入口 */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-top: 14px;
}
.quick-item {
  padding: 14px 6px 12px;
  text-align: center;
  cursor: pointer;
  transition: transform 0.15s;
}
.quick-item:active {
  transform: scale(0.95);
}
.quick-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 14px;
}
.quick-label {
  margin-top: 8px;
  font-size: 13.5px;
  font-weight: 700;
}
.quick-desc {
  margin-top: 2px;
  font-size: 11px;
  color: var(--text-secondary);
}

/* 大类 chips */
.chip-row {
  display: flex;
  gap: 9px;
  overflow-x: auto;
  padding: 2px 2px 8px;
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

/* 科目卡片 */
.subject-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  min-height: 60px;
}
.subject-card {
  padding: 16px;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
}
.subject-card:active {
  transform: scale(0.99);
}
.subject-card__head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.subject-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  color: #fff;
  border-radius: 12px;
  background: linear-gradient(135deg, var(--brand-blue), #54c7e8);
}
.subject-card__name {
  flex: 1;
  min-width: 0;
  font-size: 16px;
  font-weight: 700;
}
.subject-card__desc {
  margin-top: 10px;
  font-size: 13px;
  color: var(--text-secondary);
  min-height: 20px;
}
.subject-card__meta {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--text-secondary);
}
.subject-card__enter {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: var(--brand-blue);
  font-weight: 600;
}

/* 试卷卡片 */
.paper-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}
.paper-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 16px;
}
.paper-card__main {
  flex: 1;
  min-width: 0;
  cursor: pointer;
}
.paper-card__name {
  font-size: 15.5px;
  font-weight: 700;
}
.paper-card__tags {
  display: flex;
  gap: 6px;
  margin-top: 7px;
}
.paper-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--text-secondary);
}
.paper-card__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.paper-card__btn {
  flex-shrink: 0;
}

@media (min-width: 700px) {
  .subject-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .paper-list {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 900px) {
  .home {
    padding-top: 22px;
  }
  .quick-grid {
    gap: 16px;
  }
  .quick-item {
    padding: 22px 10px 18px;
  }
  .subject-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .banner {
    height: 170px;
  }
  .banner__title {
    font-size: 28px;
  }
}
</style>
