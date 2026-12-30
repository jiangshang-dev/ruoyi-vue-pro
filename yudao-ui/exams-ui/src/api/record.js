import request from '@/utils/request'

/**
 * 作答记录接口 —— URL / 参数 / 返回字段与管理端
 * src/api/exam/record/index.ts 完全对齐（TS 去类型改写）。
 */

/** 开始考试：data = { paperId }，返回 recordId */
export const createExamRecord = (data) => {
  return request.post({ url: '/exam/record/create-exam', data })
}

/**
 * 开始练习：data = {
 *   subjectId, practiceMode, knowledgePointIds?, types?, difficulty?, questionCount
 * }
 * practiceMode：1 章节 2 随机 3 真题 4 错题重做 5 收藏
 */
export const createPracticeRecord = (data) => {
  return request.post({ url: '/exam/record/create-practice', data })
}

/** 保存单题作答：{ recordId, questionId, userAnswer?, marked?, duration? } */
export const saveAnswer = (data) => {
  return request.put({ url: '/exam/record/save-answer', data })
}

/** 交卷判分：{ id, answers?, duration? } */
export const submitRecord = (data) => {
  return request.post({ url: '/exam/record/submit', data })
}

/** 获得作答详情（含答题明细、选项、解析）：{ record, answers, showAnswer } */
export const getRecordDetail = (id) => {
  return request.get({ url: '/exam/record/detail?id=' + id })
}

/** 获得练习/背题模式详情（作答过程中即返回答案解析）：{ record, answers, showAnswer } */
export const getPracticeRecordDetail = (id) => {
  return request.get({ url: '/exam/record/practice-detail?id=' + id })
}

/** 获得作答记录 */
export const getRecord = (id) => {
  return request.get({ url: '/exam/record/get?id=' + id })
}

/** 获得作答记录分页 */
export const getRecordPage = (params) => {
  return request.get({ url: '/exam/record/page', params })
}

/** 获得答题明细列表 */
export const getAnswerList = (recordId) => {
  return request.get({ url: '/exam/record/answer-list?recordId=' + recordId })
}

/** 删除作答记录 */
export const deleteRecord = (id) => {
  return request.delete({ url: '/exam/record/delete?id=' + id })
}
