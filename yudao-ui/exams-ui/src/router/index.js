import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

import { TOKEN_KEY } from '@/utils/request'

const MainLayout = () => import('@/layouts/MainLayout.vue')

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        // 首页允许游客免登录浏览
        meta: { title: '灵犀刷题', tab: 'home', public: true }
      },
      {
        path: 'subjects',
        name: 'Subjects',
        component: () => import('@/views/Subjects.vue'),
        // 题库列表允许游客浏览，具体开始刷题时再由按钮门禁拦截
        meta: { title: '题库', tab: 'subjects', public: true }
      },
      {
        path: 'subject/:id',
        name: 'SubjectDetail',
        component: () => import('@/views/SubjectDetail.vue'),
        meta: { title: '科目详情', public: true }
      },
      {
        path: 'wrong',
        name: 'WrongQuestions',
        component: () => import('@/views/WrongQuestions.vue'),
        // 错题本属于个人学习数据，必须登录
        meta: { title: '错题本', tab: 'wrong', requiresAuth: true }
      },
      {
        path: 'favorite',
        name: 'Favorites',
        component: () => import('@/views/Favorites.vue'),
        // 我的收藏属于个人数据，必须登录
        meta: { title: '我的收藏', requiresAuth: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        // 「我的」页面对游客展示未登录引导态，因此路由本身公开
        meta: { title: '我的', tab: 'profile', public: true }
      },
      {
        // 答案/解析作为主框架内的子页面，保留顶部导航与底部 Tab，方便快速切回其他页面
        path: 'result/:id',
        name: 'ExamResult',
        component: () => import('@/views/Result.vue'),
        // 成绩/解析属于个人作答记录，必须登录
        meta: { title: '答案解析', requiresAuth: true }
      }
    ]
  },
  {
    path: '/exam/run',
    name: 'ExamRun',
    component: () => import('@/views/ExamRun.vue'),
    // 答题页是真正的刷题动作，必须登录；答题过程保持全屏沉浸
    meta: { title: '在线答题', requiresAuth: true }
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition || { top: 0 }
  }
})

router.beforeEach((to) => {
  const token = localStorage.getItem(TOKEN_KEY)
  // 页面级登录门禁：仅 meta.requiresAuth 的个人/刷题页面拦截，首页与题库浏览保持公开
  if (to.meta?.requiresAuth && !token) {
    ElMessage.warning('请先登录后再开始刷题')
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (token && to.path === '/login') {
    return { path: '/' }
  }
  document.title = to.meta?.title ? `${to.meta.title} · 灵犀刷题` : '灵犀刷题'
  return true
})

export default router
