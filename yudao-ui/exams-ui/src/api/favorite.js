import request from '@/utils/request'

/** 获得我的题目收藏分页：params { pageNo, pageSize, subjectId?, questionType? } */
export const getFavoritePage = (params) => {
  return request.get({ url: '/exam/favorite/page', params })
}

/** 判断是否已收藏某题 */
export const isFavorite = (questionId) => {
  return request.get({
    url: '/exam/favorite/is-favorite',
    params: { questionId }
  })
}

/** 切换收藏状态，返回切换后是否已收藏 */
export const toggleFavorite = (questionId) => {
  return request.post({
    url: '/exam/favorite/toggle',
    params: { questionId }
  })
}

/** 取消收藏（按收藏记录 id） */
export const deleteFavorite = (id) => {
  return request.delete({ url: '/exam/favorite/delete?id=' + id })
}
