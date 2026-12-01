import axios from 'axios'

const request = axios.create({
  // 部署前缀 /study/daily/，由 nginx 反代到后端 /api/
  baseURL: '/study/daily/api',
  // AI 判分/讲解可能较慢，单独放宽超时
  timeout: 120000,
})

// 当前学习科目：localStorage 持久化，默认 408
export const SUBJECTS = [
  { value: '408', label: '408', short: '408' },
  { value: 'MATH', label: '数学一', short: '数学' },
  { value: 'POLITICS', label: '政治', short: '政治' },
]

export const getSubject = () => localStorage.getItem('da_subject') || '408'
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

// AI
export const getAiStatus = () => request.get('/ai/status').then((r) => r.data.data)
export const aiGrade = (taskId, userAnswer) =>
  request.post('/ai/grade', { taskId, userAnswer }).then((r) => r.data.data)
export const aiAsk = (cardId, question, context) =>
  request.post('/ai/ask', { cardId, question, context }).then((r) => r.data.data)
