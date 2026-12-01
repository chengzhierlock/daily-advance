import { createRouter, createWebHistory } from 'vue-router'
import TodayView from '../views/TodayView.vue'
import StudyView from '../views/StudyView.vue'
import ProgressView from '../views/ProgressView.vue'
import CardsView from '../views/CardsView.vue'

const routes = [
  { path: '/', component: TodayView },
  { path: '/study/:taskId', component: StudyView, meta: { fullscreen: true } },
  { path: '/progress', component: ProgressView },
  { path: '/cards', component: CardsView },
]

export default createRouter({
  history: createWebHistory(),
  routes,
})
