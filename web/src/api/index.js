import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

export const getToday = () => request.get('/today').then((r) => r.data.data)
export const completeTask = (taskId, result) =>
  request.post('/today/complete', { taskId, result }).then((r) => r.data.data)
export const getStats = () => request.get('/stats').then((r) => r.data.data)
export const getCalendar = (year, month) =>
  request.get('/checkin/calendar', { params: { year, month } }).then((r) => r.data.data)
export const getCards = (params) => request.get('/cards', { params }).then((r) => r.data.data)
export const createCard = (data) => request.post('/cards', data).then((r) => r.data.data)
