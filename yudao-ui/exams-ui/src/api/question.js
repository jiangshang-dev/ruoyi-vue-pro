import request from '@/utils/request'

/** 查询题目分页 */
export const getQuestionPage = (params) => {
  return request.get({ url: '/exam/question/page', params })
}

/** 查询题目详情（含选项、得分点、案例小问） */
export const getQuestion = (id) => {
  return request.get({ url: '/exam/question/get?id=' + id })
}
