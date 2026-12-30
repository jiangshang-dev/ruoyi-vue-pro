import request from '@/utils/request'

/** 获得我的错题分页：params { pageNo, pageSize, subjectId?, knowledgePointId?, questionId?, mastered? } */
export const getWrongQuestionPage = (params) => {
  return request.get({ url: '/exam/wrong-question/page', params })
}

/** 获得未掌握错题数量 */
export const getUnmasteredCount = (subjectId) => {
  return request.get({
    url: '/exam/wrong-question/unmastered-count',
    params: { subjectId }
  })
}

/** 更新错题（标记掌握 / 备注）：{ id, mastered, remark? } */
export const updateWrongQuestion = (data) => {
  return request.put({ url: '/exam/wrong-question/update', data })
}

/** 删除错题 */
export const deleteWrongQuestion = (id) => {
  return request.delete({ url: '/exam/wrong-question/delete?id=' + id })
}
