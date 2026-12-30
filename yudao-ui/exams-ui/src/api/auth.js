import request from '@/utils/request'

/**
 * C 端邮箱验证码登录（后端并行新增接口）
 * 首次登录后端自动建号，无注册/密码流程。
 */

/** 发送邮箱验证码 */
export const sendEmailCode = (email) => {
  return request.post({
    url: '/exam/auth/email-code',
    data: { email }
  })
}

/** 邮箱验证码登录，返回 { userId, accessToken, refreshToken, expiresTime } */
export const emailLogin = (email, code) => {
  return request.post({
    url: '/exam/auth/email-login',
    data: { email, code }
  })
}
