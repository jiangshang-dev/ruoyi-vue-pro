import request from '@/utils/request'

/** 查询考试科目分页（学员端公开接口，后端强制只返回已开启科目） */
export const getSubjectPage = (params) => {
  return request.get({ url: '/exam/app/subject-page', params })
}

/** 查询考试科目精简列表（可按大类过滤，登录学员可用） */
export const getSimpleSubjectList = (categoryId) => {
  return request.get({
    url: '/exam/subject/simple-list',
    params: { categoryId }
  })
}

/** 查询考试科目详情（学员端公开接口，仅返回已开启科目） */
export const getSubject = (id) => {
  return request.get({ url: '/exam/app/subject-get?id=' + id })
}
