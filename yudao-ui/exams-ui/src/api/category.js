import request from '@/utils/request'

/** 查询考试大类分页 */
export const getCategoryPage = (params) => {
  return request.get({ url: '/exam/category/page', params })
}

/** 查询考试大类精简列表（学员端公开接口，游客可访问） */
export const getSimpleCategoryList = () => {
  return request.get({ url: '/exam/app/category-list' })
}

/** 查询考试大类 */
export const getCategory = (id) => {
  return request.get({ url: '/exam/category/get?id=' + id })
}
