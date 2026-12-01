import { createRouter, createWebHistory } from 'vue-router'
import TodayView from '../views/TodayView.vue'
import StudyView from '../views/StudyView.vue'
import ProgressView from '../views/ProgressView.vue'
import CardsView from '../views/CardsView.vue'
import ChaptersView from '../views/ChaptersView.vue'
import MaterialsView from '../views/MaterialsView.vue'

const routes = [
  { path: '/', component: TodayView },
  { path: '/chapters', component: ChaptersView },
  { path: '/materials', component: MaterialsView },
  { path: '/study/:taskId', component: StudyView, meta: { fullscreen: true } },
  { path: '/progress', component: ProgressView },
  { path: '/cards', component: CardsView },
]

export default createRouter({
  // 与 vite base 保持一致：部署在 /study/daily/ 前缀下
  history: createWebHistory('/study/daily/'),
  routes,
})
