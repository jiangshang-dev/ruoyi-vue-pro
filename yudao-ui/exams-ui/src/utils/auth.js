import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

import { useUserStore } from '@/store/user'

/**
 * 刷题动作登录门禁（用于公开浏览页内的「开始考试 / 开始练习」等按钮）
 *
 * 用法：
 *   const { ensureLogin } = useAuthGuard()
 *   function onStart() {
 *     if (!ensureLogin()) return // 未登录会自动提示并跳转 /login?redirect=当前页
 *     // 已登录继续刷题动作
 *   }
 *
 * 页面级门禁（/wrong、/favorite、/exam/run、/result）在 router 的 meta.requiresAuth 中统一处理。
 */
export function useAuthGuard() {
  const router = useRouter()
  const route = useRoute()
  const userStore = useUserStore()

  /**
   * @param {string} [redirect] 登录成功后的回跳地址，默认当前路由完整路径
   * @param {string} [message] 未登录提示文案
   * @returns {boolean} 当前是否已登录
   */
  function ensureLogin(redirect, message = '请先登录后再开始刷题') {
    if (userStore.isLogin) {
      return true
    }
    ElMessage.warning(message)
    const target = redirect || route.fullPath
    router.push({
      path: '/login',
      query: { redirect: target }
    })
    return false
  }

  return { ensureLogin }
}
