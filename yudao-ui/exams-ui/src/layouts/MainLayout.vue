<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  HomeFilled,
  Reading,
  Warning,
  User,
  Star,
  Coin
} from '@element-plus/icons-vue'

import AiAssistant from '@/components/AiAssistant.vue'
import { getLearnerProfile } from '@/api/learner'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const points = ref(0)

const mobileTabs = [
  { name: 'Home', label: '首页', icon: HomeFilled, path: '/' },
  { name: 'Subjects', label: '题库', icon: Reading, path: '/subjects' },
  { name: 'WrongQuestions', label: '错题', icon: Warning, path: '/wrong' },
  { name: 'Profile', label: '我的', icon: User, path: '/profile' }
]

const pcMenus = [
  { label: '首页', path: '/' },
  { label: '题库', path: '/subjects' },
  { label: '错题', path: '/wrong' },
  { label: '收藏', path: '/favorite' },
  { label: '我的', path: '/profile' }
]

const activeName = computed(() => route.name)

function isActive(item) {
  if (item.path === '/') return route.name === 'Home'
  return route.path.startsWith(item.path)
}

function go(path) {
  router.push(path)
}

/** 游客点击头部登录入口：带上当前页面地址，登录后回到原页面 */
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

// 积分胶囊属于个人数据：仅登录后加载；登录/退出时随 Token 变化自动刷新或清零
watch(
  () => userStore.token,
  async (token) => {
    if (!token) {
      points.value = 0
      return
    }
    try {
      const profile = await getLearnerProfile()
      points.value = profile?.totalPoints ?? 0
      if (profile) {
        userStore.setUser({ ...(userStore.userInfo || {}), ...profile })
      }
    } catch {
      // 积分胶囊为辅助信息，失败不打扰
    }
  },
  { immediate: true }
)
</script>

<template>
  <div class="layout">
    <!-- PC 顶部导航 -->
    <header class="pc-header">
      <div class="pc-header__inner lx-container">
        <div class="brand" @click="go('/')">
          <span class="brand-logo">📝</span>
          <span class="brand-name">灵犀刷题</span>
        </div>
        <nav class="pc-nav">
          <a
            v-for="menu in pcMenus"
            :key="menu.path"
            class="pc-nav__item"
            :class="{ 'is-active': isActive(menu) }"
            @click="go(menu.path)"
          >
            {{ menu.label }}
          </a>
        </nav>
        <div class="pc-header__right">
          <template v-if="userStore.isLogin">
            <div class="points-pill" @click="go('/profile')">
              <el-icon><Coin /></el-icon>
              <span>{{ points ?? 0 }} 积分</span>
            </div>
            <el-avatar :size="34" :src="userStore.avatar" @click="go('/profile')" class="pc-avatar">
              {{ userStore.nickname.slice(0, 1) }}
            </el-avatar>
          </template>
          <el-button v-else type="primary" round size="default" class="pc-login-btn" @click="goLogin">
            登录 / 注册
          </el-button>
        </div>
      </div>
    </header>

    <!-- 手机端顶部条 -->
    <header class="m-header">
      <div class="brand" @click="go('/')">
        <span class="brand-logo">📝</span>
        <span class="brand-name">灵犀刷题</span>
      </div>
      <div v-if="userStore.isLogin" class="m-header__right" @click="go('/favorite')">
        <el-icon :size="20"><Star /></el-icon>
      </div>
      <div v-else class="m-header__login" @click="goLogin">登录</div>
    </header>

    <main class="layout__main">
      <router-view />
    </main>

    <!-- 问小灵AI：全站悬浮的 AI 助手入口 -->
    <AiAssistant />

    <!-- 手机底部 TabBar -->
    <nav class="tabbar">
      <a
        v-for="tab in mobileTabs"
        :key="tab.name"
        class="tabbar__item"
        :class="{ 'is-active': activeName === tab.name }"
        @click="go(tab.path)"
      >
        <el-icon :size="23"><component :is="tab.icon" /></el-icon>
        <span class="tabbar__label">{{ tab.label }}</span>
      </a>
    </nav>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
}

/* ---------- 手机顶部 ---------- */
.m-header {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--border-color);
}

.brand {
  display: flex;
  align-items: center;
  gap: 7px;
  cursor: pointer;
}

.brand-logo {
  font-size: 22px;
  line-height: 1;
}

.brand-name {
  font-size: 18px;
  font-weight: 800;
  background: linear-gradient(90deg, var(--brand-blue), var(--brand-pink));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.m-header__right {
  display: flex;
  align-items: center;
  color: var(--text-regular);
  padding: 6px;
}

.m-header__login {
  padding: 6px 16px;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(90deg, var(--brand-blue), #35b6e0);
  border-radius: 999px;
  cursor: pointer;
}

/* ---------- 底部 TabBar ---------- */
.tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 200;
  display: flex;
  height: calc(var(--tabbar-height) + env(safe-area-inset-bottom, 0px));
  padding-bottom: env(safe-area-inset-bottom, 0px);
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid var(--border-color);
  box-shadow: 0 -2px 12px rgba(0, 0, 0, 0.05);
}

.tabbar__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: color 0.15s;
}

.tabbar__item.is-active {
  color: var(--brand-pink);
  font-weight: 600;
}

.tabbar__label {
  font-size: 11px;
  line-height: 1.2;
}

.layout__main {
  padding-bottom: calc(var(--tabbar-height) + env(safe-area-inset-bottom, 0px) + 10px);
  min-height: 100vh;
}

/* ---------- PC 顶部导航 ---------- */
.pc-header {
  display: none;
}

@media (min-width: 900px) {
  .m-header {
    display: none;
  }

  .tabbar {
    display: none;
  }

  .layout__main {
    padding-bottom: 0;
  }

  .pc-header {
    display: block;
    position: sticky;
    top: 0;
    z-index: 100;
    background: rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(10px);
    border-bottom: 1px solid var(--border-color);
  }

  .pc-header__inner {
    display: flex;
    align-items: center;
    height: var(--header-height);
    gap: 28px;
  }

  .pc-nav {
    display: flex;
    align-items: center;
    gap: 6px;
    flex: 1;
  }

  .pc-nav__item {
    position: relative;
    padding: 8px 16px;
    font-size: 15px;
    color: var(--text-regular);
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.15s;
  }

  .pc-nav__item:hover {
    color: var(--brand-blue);
    background: var(--brand-blue-light);
  }

  .pc-nav__item.is-active {
    color: var(--brand-blue);
    font-weight: 700;
  }

  .pc-nav__item.is-active::after {
    content: '';
    position: absolute;
    left: 50%;
    bottom: -14px;
    width: 22px;
    height: 3px;
    border-radius: 2px;
    background: var(--brand-pink);
    transform: translateX(-50%);
  }

  .pc-header__right {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .points-pill {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 7px 14px;
    font-size: 13px;
    font-weight: 600;
    color: #b8741a;
    background: linear-gradient(135deg, #fff4d6, #ffe7a8);
    border-radius: 999px;
    cursor: pointer;
  }

  .pc-avatar {
    cursor: pointer;
    background: var(--brand-blue);
    color: #fff;
    font-weight: 600;
  }
}
</style>
