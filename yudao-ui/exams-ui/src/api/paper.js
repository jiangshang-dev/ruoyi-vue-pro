import request from '@/utils/request'

/** 查询试卷分页（学员端公开接口，后端强制只返回已发布试卷） */
export const getPaperPage = (params) => {
  return request.get({ url: '/exam/app/paper-page', params })
}

/** 查询试卷详情（管理端权限接口，C 端当前未使用，保留备用） */
export const getPaper = (id) => {
  return request.get({ url: '/exam/paper/get?id=' + id })
}

/** 查询已发布试卷精简列表（可按科目过滤） */
export const getSimplePaperList = (subjectId) => {
  return request.get({
    url: '/exam/paper/simple-list',
    params: { subjectId }
  })
}
