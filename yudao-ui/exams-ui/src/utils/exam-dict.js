/**
 * 考试域字典（与后端 system_dict_data / exam.sql 保持一致）
 * 前端独立维护，避免依赖管理端字典接口。
 */

// 题目类型：1 单选 2 多选 3 判断 4 填空 5 案例材料 6 案例小问 7 论文
export const QUESTION_TYPE_MAP = {
  1: { label: '单选题', tag: 'primary' },
  2: { label: '多选题', tag: 'warning' },
  3: { label: '判断题', tag: 'info' },
  4: { label: '填空题', tag: 'info' },
  5: { label: '案例材料', tag: 'info' },
  6: { label: '案例题', tag: 'danger' },
  7: { label: '论文题', tag: 'danger' }
}

// 练习可选题型（排除案例材料容器题 5，与 StartPracticeDialog 一致）
export const PRACTICE_TYPE_OPTIONS = [
  { value: 1, label: '单选题' },
  { value: 2, label: '多选题' },
  { value: 3, label: '判断题' },
  { value: 4, label: '填空题' },
  { value: 6, label: '案例题' },
  { value: 7, label: '论文题' }
]

export const DIFFICULTY_MAP = {
  1: { label: '容易', tag: 'success' },
  2: { label: '中等', tag: 'warning' },
  3: { label: '困难', tag: 'danger' }
}

export const DIFFICULTY_OPTIONS = [
  { value: 1, label: '容易' },
  { value: 2, label: '中等' },
  { value: 3, label: '困难' }
]

export const PAPER_TYPE_MAP = {
  1: '历年真题',
  2: '模拟试卷',
  3: '章节练习',
  4: '专项训练',
  5: '每日一练'
}

export const GRADE_MAP = {
  1: { label: '初级', tag: 'info' },
  2: { label: '中级', tag: 'warning' },
  3: { label: '高级', tag: 'danger' }
}

export const PRACTICE_MODE_MAP = {
  1: '章节练习',
  2: '随机练习',
  3: '真题练习',
  4: '错题重做',
  5: '收藏练习'
}

// 自定义练习的作答模式：exam 统一交卷判分 / practice 逐题即时出答案 / recite 直接背答案
export const ANSWER_MODE_OPTIONS = [
  { value: 'exam', label: '考试模式', desc: '全部做完后统一交卷、判分并查看答案' },
  { value: 'practice', label: '练习模式', desc: '每做完一题立即显示正确答案与解析' },
  { value: 'recite', label: '背题模式', desc: '题目自带答案解析，无需作答，直接背诵' }
]

// 记录状态：0 作答中 10 待阅卷 20 已完成 30 已过期
export const RECORD_STATUS_MAP = {
  0: '作答中',
  10: '待阅卷',
  20: '已完成',
  30: '已过期'
}

// 积分流水类型（与后端 ExamPointRecordDO.type 字符串编码严格一致）
export const POINT_TYPE_MAP = {
  daily_login: { label: '每日登录', color: '#00a1d6' },
  streak_bonus: { label: '连签奖励', color: '#fb7299' },
  practice: { label: '练习奖励', color: '#52c41a' },
  exam: { label: '考试参与', color: '#722ed1' },
  exam_pass: { label: '考试通过', color: '#faad14' },
  admin_adjust: { label: '管理员调整', color: '#9499a0' }
}

export function questionTypeLabel(value) {
  return QUESTION_TYPE_MAP[value]?.label || '题目'
}

export function questionTypeTag(value) {
  return QUESTION_TYPE_MAP[value]?.tag || 'info'
}

export function difficultyLabel(value) {
  return DIFFICULTY_MAP[value]?.label || ''
}

export function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(
    date.getHours()
  )}:${pad(date.getMinutes())}`
}

export function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/** 秒 → mm:ss / hh:mm:ss */
export function formatSeconds(seconds) {
  if (seconds === undefined || seconds === null || Number.isNaN(Number(seconds))) {
    return '--:--'
  }
  let s = Number(seconds)
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  s = s % 60
  const pad = (n) => String(n).padStart(2, '0')
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`
}

/** 去除富文本 HTML 标签，生成纯文本摘要 */
export function stripHtml(html, maxLen = 120) {
  if (!html) return ''
  const text = String(html)
    .replace(/<style[\s\S]*?<\/style>/gi, '')
    .replace(/<script[\s\S]*?<\/script>/gi, '')
    .replace(/<[^>]+>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/\s+/g, ' ')
    .trim()
  return text.length > maxLen ? text.slice(0, maxLen) + '…' : text
}
