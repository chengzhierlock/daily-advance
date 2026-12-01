import { createRouter, createWebHistory } from 'vue-router'
import TodayView from '../views/TodayView.vue'
import StudyView from '../views/StudyView.vue'
import ProgressView from '../views/ProgressView.vue'
import CardsView from '../views/CardsView.vue'
import ChaptersView from '../views/ChaptersView.vue'
import ChapterDetailView from '../views/ChapterDetailView.vue'
import MaterialsView from '../views/MaterialsView.vue'

const routes = [
  { path: '/', component: TodayView },
  { path: '/chapters', component: ChaptersView },
  // 章节详情：点章节地图某一章进入，列出该章全部卡片
  { path: '/chapter/:chapterId', component: ChapterDetailView },
  // 注意：不能叫 /materials —— 磁盘上真的存在 materials/ 目录，
  // 浏览器访问 /study/daily/materials 会被 nginx 当成目录 301 + 403，进不到 SPA
  { path: '/docs', component: MaterialsView },
  { path: '/study/:taskId', component: StudyView, meta: { fullscreen: true } },
  { path: '/progress', component: ProgressView },
  { path: '/cards', component: CardsView },
]

export default createRouter({
  // 与 vite base 保持一致：部署在 /study/daily/ 前缀下
  history: createWebHistory('/study/daily/'),
  routes,
})
