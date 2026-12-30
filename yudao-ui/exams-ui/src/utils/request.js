import axios from 'axios'
import { ElMessage } from 'element-plus'

export const TOKEN_KEY = 'LINGXI_EXAM_TOKEN'
export const USER_KEY = 'LINGXI_EXAM_USER'
export const TENANT_ID = 1

/**
 * 统一 axios 实例
 * - baseURL: /admin-api（vite dev 代理到 http://localhost:48080）
 * - 每个请求携带 tenant-id: 1，登录后携带 Authorization: Bearer <token>
 * - 统一返回 { code: 0, data, msg }，code !== 0 提示并 reject
 * - 401：携带过 Token 的请求视为登录过期，清理登录态并跳 /login；
 *        游客请求受保护接口返回 401 时静默拒绝，由页面走登录引导/空态，避免游客被强制跳登录
 */
const service = axios.create({
  baseURL: '/admin-api',
  timeout: 20000
})

service.interceptors.request.use(
  (config) => {
    config.headers['tenant-id'] = TENANT_ID
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

function redirectLogin() {
  const fullPath = window.location.pathname + window.location.search
  if (!window.location.pathname.startsWith('/login')) {
    window.location.replace(`/login?redirect=${encodeURIComponent(fullPath)}`)
  }
}

/** 判断本次请求是否携带了登录 Token（兼容 axios 1.x 的 AxiosHeaders） */
function requestHadAuth(config) {
  const headers = config?.headers
  if (!headers) return false
  if (typeof headers.get === 'function') {
    return !!headers.get('Authorization')
  }
  return !!headers.Authorization
}

service.interceptors.response.use(
  (response) => {
    // 文件流等非标准响应直接返回
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res === null || typeof res !== 'object' || res.code === undefined) {
      return res
    }
    if (res.code !== 0) {
      if (res.code === 401) {
        if (requestHadAuth(response.config)) {
          clearAuth()
          redirectLogin()
        }
        return Promise.reject(new Error(res.msg || '请先登录后再操作'))
      }
      ElMessage.error(res.msg || '请求失败，请稍后重试')
      return Promise.reject(new Error(res.msg || 'Error'))
    }
    return res.data
  },
  (error) => {
    const status = error?.response?.status
    if (status === 401) {
      if (requestHadAuth(error.config)) {
        clearAuth()
        redirectLogin()
      }
    } else {
      const msg =
        error?.response?.data?.msg ||
        error?.message ||
        '网络异常，请检查后端服务是否启动'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

/**
 * yudao 风格请求对象：业务 API 统一使用 request.get({ url, params }) /
 * request.post({ url, data }) / request.put(...) / request.delete(...)
 * 注意：axios 原生实例方法签名是 get(url, config)，直接传单个配置对象会把对象当成 URL，
 * 因此这里包一层，把单个配置对象还原为 axios(config) 调用。
 */
const request = {
  get: (config) => service({ ...config, method: 'get' }),
  post: (config) => service({ ...config, method: 'post' }),
  put: (config) => service({ ...config, method: 'put' }),
  delete: (config) => service({ ...config, method: 'delete' })
}

export { service }
export default request
