import axios from 'axios'

const request = axios.create({
  // 部署前缀 /study/daily/，由 nginx 反代到后端 /api/
  baseURL: '/study/daily/api',
  // AI 判分/讲解可能较慢，单独放宽超时
  timeout: 120000,
})

/**
 * 六科：408 拆成四门独立科目，各自任务包、打卡、连续天数互不影响。
 * value 与数据库 subject 字段一致，改动要同步 sql/migration-004-split-408.sql。
 */
export const SUBJECTS = [
  { value: 'DS', label: '数据结构', short: '数据结构' },
  { value: 'CO', label: '计算机组成原理', short: '计组' },
  { value: 'OS', label: '操作系统', short: '操作系统' },
  { value: 'CN', label: '计算机网络', short: '计网' },
  { value: 'MATH', label: '数学一', short: '数学' },
  { value: 'POLITICS', label: '政治', short: '政治' },
]

export const DEFAULT_SUBJECT = 'DS'

export const subjectName = (value) => SUBJECTS.find((s) => s.value === value)?.label || value

// 当前学习科目：localStorage 持久化
export const getSubject = () => {
  const saved = localStorage.getItem('da_subject')
  // 老版本存的是 '408'，拆科后统一归到数据结构，避免打开就空白
  if (!saved || saved === '408') return DEFAULT_SUBJECT
  return SUBJECTS.some((s) => s.value === saved) ? saved : DEFAULT_SUBJECT
}
export const setSubject = (value) => localStorage.setItem('da_subject', value)

const subj = () => getSubject()

export const getToday = (subject = subj()) => request.get('/today', { params: { subject } }).then((r) => r.data.data)
export const completeTask = (taskId, result, extra = {}) =>
  request.post('/today/complete', { taskId, result, ...extra }).then((r) => r.data.data)
export const getStats = (subject = subj()) => request.get('/stats', { params: { subject } }).then((r) => r.data.data)
export const getCalendar = (year, month, subject = subj()) =>
  request.get('/checkin/calendar', { params: { subject, year, month } }).then((r) => r.data.data)
export const getCards = (params) => request.get('/cards', { params }).then((r) => r.data.data)
export const createCard = (data) => request.post('/cards', data).then((r) => r.data.data)
export const getChapters = (subject = subj()) => request.get('/chapters', { params: { subject } }).then((r) => r.data.data)

// 某天某科的学习详情（进度页点日历格子）
export const getDayDetail = (subject, date) =>
  request.get('/day', { params: { subject, date } }).then((r) => r.data.data)

// 各科每日任务量配置
export const getConfigs = () => request.get('/config').then((r) => r.data.data)
export const saveConfig = (subject, payload) =>
  request.put('/config', { subject, ...payload }).then((r) => r.data.data)
export const refreshToday = (subject = subj()) =>
  request.post('/today/refresh', null, { params: { subject } }).then((r) => r.data.data)

// 资料清单（静态文件，不走后端接口）
export const getMaterialsManifest = () =>
  fetch(`${import.meta.env.BASE_URL}materials/manifest.json`, { cache: 'no-cache' }).then((r) => {
    if (!r.ok) throw new Error('manifest 404')
    return r.json()
  })

// AI
export const getAiStatus = () => request.get('/ai/status').then((r) => r.data.data)
export const aiGrade = (taskId, userAnswer) =>
  request.post('/ai/grade', { taskId, userAnswer }).then((r) => r.data.data)
export const aiAsk = (cardId, question, context) =>
  request.post('/ai/ask', { cardId, question, context }).then((r) => r.data.data)
