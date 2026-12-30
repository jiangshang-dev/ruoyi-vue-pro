import request from '@/utils/request'

/** 查询知识点分页 */
export const getKnowledgePointPage = (params) => {
  return request.get({ url: '/exam/knowledge-point/page', params })
}

/** 查询知识点精简列表（学员端公开接口，只包含开启状态，可按科目过滤） */
export const getSimpleKnowledgePointList = (subjectId) => {
  return request.get({
    url: '/exam/app/knowledge-point-list',
    params: { subjectId }
  })
}

/** 查询知识点详情 */
export const getKnowledgePoint = (id) => {
  return request.get({ url: '/exam/knowledge-point/get?id=' + id })
}
