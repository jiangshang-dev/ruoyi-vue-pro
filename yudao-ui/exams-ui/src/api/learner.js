import request from '@/utils/request'

/**
 * 学习者档案 / 积分（后端并行新增接口）
 */

/** 获取个人档案：{ userId, email, nickname, avatar, introduction, totalPoints, continuousDays, signedToday } */
export const getLearnerProfile = () => {
  return request.get({ url: '/exam/learner/profile' })
}

/** 更新个人档案 */
export const updateLearnerProfile = (data) => {
  return request.put({ url: '/exam/learner/profile', data })
}

/** 积分流水分页 */
export const getPointPage = (params) => {
  return request.get({ url: '/exam/learner/point-page', params })
}

/**
 * 通用文件上传（yudao infra），FormData 字段名 file，返回图片 URL 字符串
 */
export const uploadFile = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post({
    url: '/infra/file/upload',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
