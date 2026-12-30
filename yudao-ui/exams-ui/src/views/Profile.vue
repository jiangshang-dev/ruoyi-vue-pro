<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Coin,
  Edit,
  Picture,
  WarningFilled,
  StarFilled,
  Delete,
  SwitchButton,
  ArrowRight,
  Check
} from '@element-plus/icons-vue'

import FlameIcon from '@/components/FlameIcon.vue'

import {
  getLearnerProfile,
  getPointPage,
  updateLearnerProfile,
  uploadFile
} from '@/api/learner'
import { useUserStore } from '@/store/user'
import { formatDateTime, POINT_TYPE_MAP } from '@/utils/exam-dict'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 我的页面本身对游客开放：未登录展示登录引导，登录后展示完整个人中心
const isLogin = computed(() => userStore.isLogin)

const profile = ref({})
const loading = ref(false)
const savingIntro = ref(false)
const uploadingAvatar = ref(false)

const introDraft = ref('')

const nicknameDialogVisible = ref(false)
const nicknameSaving = ref(false)
const nicknameForm = reactive({ nickname: '' })

const pointList = ref([])
const pointTotal = ref(0)
const pointPageNo = ref(1)
const pointLoading = ref(false)
const pointPageSize = 10

// 游客可见：个人数据入口（点击会被路由守卫带去登录）+ 清缓存；登录后额外展示退出登录
const baseMenus = [
  { key: 'wrong', label: '我的错题', desc: '攻克薄弱知识点', icon: WarningFilled, color: '#fb7299', path: '/wrong' },
  { key: 'favorite', label: '我的收藏', desc: '收藏的精品题目', icon: StarFilled, color: '#f7b500', path: '/favorite' },
  { key: 'cache', label: '清除缓存', desc: '清理本地临时数据', icon: Delete, color: '#9499a0', action: 'cache' }
]
const logoutMenu = {
  key: 'logout', label: '退出登录', desc: '退出当前账号', icon: SwitchButton, color: '#ff4d4f', action: 'logout'
}
const menus = computed(() => (isLogin.value ? [...baseMenus, logoutMenu] : baseMenus))

/** 游客在个人中心点击登录：登录后回到「我的」页面 */
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

/** 退出登录后重置本页数据，停留在个人中心展示游客引导态 */
function resetLocalData() {
  profile.value = {}
  introDraft.value = ''
  pointList.value = []
  pointTotal.value = 0
  pointPageNo.value = 1
}

async function loadProfile() {
  loading.value = true
  try {
    const data = await getLearnerProfile()
    profile.value = data || {}
    introDraft.value = data?.introduction || ''
    userStore.setUser({ ...(userStore.userInfo || {}), ...data })
  } catch {
    // 接口未就绪时回退本地信息
    profile.value = { ...userStore.userInfo }
    introDraft.value = profile.value.introduction || ''
  } finally {
    loading.value = false
  }
}

async function handleAvatarUpload(option) {
  const file = option.file
  if (!file) return
  if (!file.type?.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('头像图片不能超过 5MB')
    return
  }
  uploadingAvatar.value = true
  try {
    const url = await uploadFile(file)
    if (!url) throw new Error('上传返回为空')
    await updateLearnerProfile({ avatar: url })
    profile.value.avatar = url
    userStore.setUser({ ...userStore.userInfo, avatar: url })
    ElMessage.success('头像更新成功')
  } catch {
    ElMessage.error('头像上传失败，请稍后重试')
  } finally {
    uploadingAvatar.value = false
  }
}

function openNicknameDialog() {
  nicknameForm.nickname = profile.value.nickname || userStore.nickname || ''
  nicknameDialogVisible.value = true
}

async function saveNickname() {
  const nickname = nicknameForm.nickname.trim()
  if (!nickname) {
    ElMessage.warning('昵称不能为空')
    return
  }
  nicknameSaving.value = true
  try {
    await updateLearnerProfile({ nickname })
    profile.value.nickname = nickname
    userStore.setUser({ ...userStore.userInfo, nickname })
    nicknameDialogVisible.value = false
    ElMessage.success('昵称已更新')
  } finally {
    nicknameSaving.value = false
  }
}

async function saveIntroduction() {
  const introduction = introDraft.value.trim()
  if (introduction.length > 200) {
    ElMessage.warning('简介最多 200 字')
    return
  }
  savingIntro.value = true
  try {
    await updateLearnerProfile({ introduction })
    profile.value.introduction = introduction
    ElMessage.success('简介已保存')
  } finally {
    savingIntro.value = false
  }
}

async function loadPoints(reset = false) {
  if (reset) {
    pointPageNo.value = 1
    pointList.value = []
  }
  pointLoading.value = true
  try {
    const data = await getPointPage({
      pageNo: pointPageNo.value,
      pageSize: pointPageSize
    })
    pointList.value = reset ? data?.list || [] : [...pointList.value, ...(data?.list || [])]
    pointTotal.value = data?.total || 0
  } catch {
    if (reset) pointList.value = []
  } finally {
    pointLoading.value = false
  }
}

function pointTypeInfo(type) {
  return POINT_TYPE_MAP[type] || { label: `类型 ${type ?? '-'}`, color: '#00a1d6' }
}

async function handleMenu(menu) {
  if (menu.path) {
    router.push(menu.path)
    return
  }
  if (menu.action === 'cache') {
    try {
      await ElMessageBox.confirm('将清除本地临时缓存（不影响登录状态），确定吗？', '清除缓存', {
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      })
      Object.keys(localStorage)
        .filter((k) => k.startsWith('LINGXI_EXAM_CACHE_'))
        .forEach((k) => localStorage.removeItem(k))
      sessionStorage.clear()
      ElMessage.success('缓存已清理')
    } catch {
      /* 取消 */
    }
  } else if (menu.action === 'logout') {
    try {
      await ElMessageBox.confirm('确定退出登录吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
      userStore.logout()
      resetLocalData()
      ElMessage.success('已退出登录')
    } catch {
      /* 取消 */
    }
  }
}

// 登录 / 退出导致 Token 变化时，自动加载个人数据或清空页面
watch(
  () => userStore.token,
  (token) => {
    if (token) {
      loadProfile()
      loadPoints(true)
    } else {
      resetLocalData()
    }
  }
)

onMounted(() => {
  // 游客不请求个人资料/积分接口，避免无意义的 401
  if (isLogin.value) {
    loadProfile()
    loadPoints(true)
  }
})
</script>

<template>
  <div class="profile-page lx-container" v-loading="isLogin && loading">
    <!-- ========== 未登录：个人中心游客引导态 ========== -->
    <template v-if="!isLogin">
      <section class="guest-hero lx-card">
        <el-avatar :size="72" class="guest-hero__avatar">客</el-avatar>
        <div class="guest-hero__info">
          <div class="guest-hero__title">未登录</div>
          <div class="guest-hero__desc">登录后查看积分、连续签到、错题本与我的收藏</div>
        </div>
        <el-button type="primary" round size="large" class="guest-hero__btn" @click="goLogin">
          登录 / 注册
        </el-button>
      </section>

      <div class="lx-section-title">登录后可使用</div>
      <section class="guest-perks lx-card">
        <div class="perk-item">
          <div class="perk-icon" style="background: #fff1e6; color: #ff7a00">
            <el-icon :size="20"><FlameIcon /></el-icon>
          </div>
          <div class="perk-text">
            <div class="perk-label">每日登录积分</div>
            <div class="perk-desc">每日首次登录自动发奖，连续满 7 天还有额外奖励</div>
          </div>
        </div>
        <div class="perk-item">
          <div class="perk-icon" style="background: #fff4d6; color: #b8741a">
            <el-icon :size="20"><Coin /></el-icon>
          </div>
          <div class="perk-text">
            <div class="perk-label">做题赚积分</div>
            <div class="perk-desc">练习、交卷、考试通过都能获得积分，规则由后台配置</div>
          </div>
        </div>
        <div class="perk-item">
          <div class="perk-icon" style="background: #ffeef4; color: #fb7299">
            <el-icon :size="20"><WarningFilled /></el-icon>
          </div>
          <div class="perk-text">
            <div class="perk-label">错题本</div>
            <div class="perk-desc">自动收录答错题目，支持按科目、章节反复重做</div>
          </div>
        </div>
        <div class="perk-item perk-item--last">
          <div class="perk-icon" style="background: #fff7e0; color: #f7b500">
            <el-icon :size="20"><StarFilled /></el-icon>
          </div>
          <div class="perk-text">
            <div class="perk-label">我的收藏</div>
            <div class="perk-desc">收藏重点题目，随时回顾题干、答案与解析</div>
          </div>
        </div>
      </section>
    </template>

    <!-- ========== 已登录：完整个人中心 ========== -->
    <template v-else>
    <!-- 用户资料卡 -->
    <section class="profile-card lx-card">
      <el-upload
        class="avatar-upload"
        :show-file-list="false"
        :http-request="handleAvatarUpload"
        accept="image/*"
      >
        <el-avatar :size="72" :src="profile.avatar || userStore.avatar" class="avatar">
          {{ (profile.nickname || userStore.nickname || '刷').slice(0, 1) }}
        </el-avatar>
        <div class="avatar-mask" v-loading="uploadingAvatar">
          <el-icon :size="20"><Picture /></el-icon>
        </div>
      </el-upload>

      <div class="profile-main">
        <div class="nickname-row">
          <span class="nickname text-ellipsis">{{ profile.nickname || '刷题同学' }}</span>
          <el-button text circle size="small" @click="openNicknameDialog">
            <el-icon><Edit /></el-icon>
          </el-button>
        </div>
        <div class="email text-ellipsis">{{ profile.email || userStore.userInfo?.email || '-' }}</div>
        <div class="badges">
          <span class="badge badge--fire">
            <el-icon><FlameIcon /></el-icon>连续 {{ profile.continuousDays ?? 0 }} 天
          </span>
          <span class="badge badge--point">
            <el-icon><Coin /></el-icon>{{ profile.totalPoints ?? 0 }} 积分
          </span>
          <span v-if="profile.signedToday" class="badge badge--sign">
            <el-icon><Check /></el-icon>今日已签到
          </span>
        </div>
      </div>
    </section>

    <!-- 个人简介 -->
    <section class="intro-card lx-card">
      <div class="card-title">个人简介</div>
      <el-input
        v-model="introDraft"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="介绍一下自己吧，例如：软考中级备考中，目标软件设计师！"
      />
      <div class="intro-actions">
        <el-button type="primary" size="small" round :loading="savingIntro" @click="saveIntroduction">
          保存简介
        </el-button>
      </div>
    </section>

    <!-- 积分流水 -->
    <div class="lx-section-title">积分明细</div>
    <section class="point-card lx-card" v-loading="pointLoading && pointList.length === 0">
      <div v-for="item in pointList" :key="item.id" class="point-item">
        <div class="point-item__icon" :style="{ background: pointTypeInfo(item.type).color + '1a', color: pointTypeInfo(item.type).color }">
          <el-icon><Coin /></el-icon>
        </div>
        <div class="point-item__main">
          <div class="point-item__title text-ellipsis">{{ item.title || pointTypeInfo(item.type).label }}</div>
          <div class="point-item__time">{{ formatDateTime(item.createTime) }} · 余额 {{ item.balanceAfter ?? '-' }}</div>
          <div v-if="item.remark" class="point-item__remark text-ellipsis">{{ item.remark }}</div>
        </div>
        <div
          class="point-item__change"
          :class="item.changePoints >= 0 ? 'is-plus' : 'is-minus'"
        >
          {{ item.changePoints >= 0 ? '+' : '' }}{{ item.changePoints }}
        </div>
      </div>
      <el-empty v-if="!pointLoading && pointList.length === 0" description="暂无积分记录" :image-size="80" />
      <div v-if="pointList.length < pointTotal" class="point-more">
        <el-button text type="primary" :loading="pointLoading" @click="pointPageNo += 1; loadPoints(false)">
          加载更多
        </el-button>
      </div>
    </section>
    </template>

    <!-- 菜单（游客与登录态共用，菜单项随登录状态变化） -->
    <div class="lx-section-title">常用功能</div>
    <section class="menu-card lx-card">
      <div
        v-for="(menu, idx) in menus"
        :key="menu.key"
        class="menu-item"
        :class="{ 'no-border': idx === menus.length - 1 }"
        @click="handleMenu(menu)"
      >
        <div class="menu-icon" :style="{ background: menu.color + '1a', color: menu.color }">
          <el-icon :size="18"><component :is="menu.icon" /></el-icon>
        </div>
        <div class="menu-text">
          <div class="menu-label">{{ menu.label }}</div>
          <div class="menu-desc">{{ menu.desc }}</div>
        </div>
        <el-icon class="menu-arrow"><ArrowRight /></el-icon>
      </div>
    </section>

    <p class="version">灵犀刷题 exams-ui v1.0.0 · 每天刷一点，上岸稳一点</p>

    <!-- 编辑昵称 -->
    <el-dialog v-model="nicknameDialogVisible" title="修改昵称" width="86%">
      <el-input
        v-model="nicknameForm.nickname"
        maxlength="20"
        show-word-limit
        placeholder="请输入新的昵称"
        @keyup.enter="saveNickname"
      />
      <template #footer>
        <el-button @click="nicknameDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="nicknameSaving" @click="saveNickname">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-page {
  padding-top: 16px;
  padding-bottom: 24px;
}

/* ===== 未登录引导态 ===== */
.guest-hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 34px 22px 28px;
  text-align: center;
  background: linear-gradient(150deg, #ffffff 0%, #eef9ff 55%, #fff0f6 100%);
}
.guest-hero__avatar {
  background: linear-gradient(135deg, var(--brand-blue), #6fd3ef);
  color: #fff;
  font-size: 28px;
  font-weight: 800;
}
.guest-hero__info {
  margin-top: 14px;
}
.guest-hero__title {
  font-size: 20px;
  font-weight: 800;
  color: var(--text-primary);
}
.guest-hero__desc {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-secondary);
}
.guest-hero__btn {
  margin-top: 18px;
  width: 200px;
  height: 42px;
  font-size: 15px;
  font-weight: 700;
  background: linear-gradient(90deg, var(--brand-blue), #35b6e0);
  border: none;
}
.guest-perks {
  margin-top: 4px;
  padding: 4px 16px;
}
.perk-item {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 15px 0;
  border-bottom: 1px solid #f0f1f3;
}
.perk-item--last {
  border-bottom: none;
}
.perk-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 12px;
}
.perk-text {
  flex: 1;
  min-width: 0;
}
.perk-label {
  font-size: 15px;
  font-weight: 700;
}
.perk-desc {
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-secondary);
}

.profile-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 18px;
  background: linear-gradient(120deg, #ffffff 0%, #f0faff 100%);
}
.avatar-upload {
  position: relative;
  flex-shrink: 0;
  width: 72px;
  height: 72px;
}
.avatar {
  background: linear-gradient(135deg, var(--brand-blue), #6fd3ef);
  color: #fff;
  font-size: 28px;
  font-weight: 800;
  cursor: pointer;
}
.avatar-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: rgba(0, 0, 0, 0.35);
  border-radius: 50%;
  opacity: 0;
  transition: opacity 0.18s;
  cursor: pointer;
}
.avatar-upload:hover .avatar-mask {
  opacity: 1;
}
.profile-main {
  flex: 1;
  min-width: 0;
}
.nickname-row {
  display: flex;
  align-items: center;
  gap: 4px;
}
.nickname {
  font-size: 20px;
  font-weight: 800;
  max-width: 200px;
}
.email {
  margin-top: 2px;
  font-size: 13px;
  color: var(--text-secondary);
}
.badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}
.badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 600;
  border-radius: 999px;
}
.badge--fire {
  color: #ff7a00;
  background: #fff1e6;
}
.badge--point {
  color: #b8741a;
  background: #fff4d6;
}
.badge--sign {
  color: var(--el-color-success);
  background: var(--el-color-success-light-9);
}

.intro-card {
  margin-top: 14px;
  padding: 16px;
}
.card-title {
  margin-bottom: 10px;
  font-size: 15px;
  font-weight: 800;
}
.intro-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.point-card {
  padding: 4px 16px;
}
.point-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid #f0f1f3;
}
.point-item:last-of-type {
  border-bottom: none;
}
.point-item__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 12px;
}
.point-item__main {
  flex: 1;
  min-width: 0;
}
.point-item__title {
  font-size: 14.5px;
  font-weight: 700;
}
.point-item__time {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-secondary);
}
.point-item__remark {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-secondary);
}
.point-item__change {
  flex-shrink: 0;
  font-size: 17px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.point-item__change.is-plus {
  color: var(--el-color-success);
}
.point-item__change.is-minus {
  color: var(--el-color-danger);
}
.point-more {
  display: flex;
  justify-content: center;
  padding: 6px 0 10px;
}

.menu-card {
  padding: 4px 16px;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 15px 0;
  border-bottom: 1px solid #f0f1f3;
  cursor: pointer;
}
.menu-item.no-border {
  border-bottom: none;
}
.menu-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 12px;
}
.menu-text {
  flex: 1;
  min-width: 0;
}
.menu-label {
  font-size: 15px;
  font-weight: 700;
}
.menu-desc {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-secondary);
}
.menu-arrow {
  color: var(--text-secondary);
}

.version {
  margin: 26px 0 8px;
  text-align: center;
  font-size: 12px;
  color: var(--text-secondary);
}

@media (min-width: 900px) {
  .profile-page {
    max-width: 820px;
  }
}
</style>
