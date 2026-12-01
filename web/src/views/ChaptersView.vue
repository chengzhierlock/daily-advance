<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getChapters, getSubject, SUBJECTS } from '../api'
import SubjectSwitch from '../components/SubjectSwitch.vue'

const router = useRouter()
const subject = ref(getSubject())
const chapters = ref([])
const loading = ref(true)

const subjectLabel = computed(() => SUBJECTS.find((s) => s.value === subject.value)?.label || subject.value)

// 按 category 分组
const grouped = computed(() => {
  const map = new Map()
  for (const ch of chapters.value) {
    if (!map.has(ch.category)) map.set(ch.category, [])
    map.get(ch.category).push(ch)
  }
  return [...map.entries()].map(([category, list]) => ({ category, list }))
})

const totalStats = computed(() => {
  const total = chapters.value.reduce((s, c) => s + (c.total || 0), 0)
  const learned = chapters.value.reduce((s, c) => s + (c.learned || 0), 0)
  return { total, learned, percent: total ? Math.round(learned * 100 / total) : 0 }
})

const load = async () => {
  loading.value = true
  try {
    chapters.value = await getChapters(subject.value)
  } catch (e) {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}
onMounted(load)
watch(subject, load)

const goToday = () => router.push('/')

// 点章节进入该章卡片列表
const openChapter = (ch) => {
  router.push({ path: `/chapter/${ch.chapterId}`, query: { label: ch.label, subject: subject.value } })
}
</script>

<template>
  <div class="page">
    <SubjectSwitch v-model="subject" />

    <div class="card overview">
      <div class="overview-top">
        <div>
          <div class="overview-num">{{ totalStats.percent }}%</div>
          <div class="muted">{{ subjectLabel }} 知识点总进度</div>
        </div>
        <div class="overview-count">{{ totalStats.learned }} / {{ totalStats.total }}</div>
      </div>
      <van-progress :percentage="totalStats.percent" :show-pivot="false" color="#07c160" />
    </div>

    <van-loading v-if="loading" class="loading" size="20px" />
    <template v-else>
      <div v-for="group in grouped" :key="group.category" class="group">
        <div class="group-title">
          <span>{{ group.category }}</span>
          <span class="muted">{{ group.list.filter((c) => c.learned >= c.total && c.total > 0).length }}/{{ group.list.length }} 章已过</span>
        </div>
        <div
          v-for="ch in group.list"
          :key="ch.chapterId"
          class="card chapter-card"
          :class="{ current: ch.current, empty: ch.total === 0 }"
          @click="openChapter(ch)"
        >
          <div class="chapter-head">
            <span class="chapter-label">{{ ch.label }}</span>
            <van-tag v-if="ch.current" type="success" size="small">正在学</van-tag>
            <van-tag v-else-if="ch.total > 0 && ch.learned >= ch.total" type="primary" size="small" plain>已过完</van-tag>
            <van-tag v-else-if="ch.total === 0" size="small" plain>待填充</van-tag>
            <span v-else class="muted chapter-count">{{ ch.learned }}/{{ ch.total }}</span>
            <van-icon name="arrow" class="chev" />
          </div>
          <van-progress
            v-if="ch.total > 0"
            :percentage="ch.percent"
            :show-pivot="false"
            :color="ch.current ? '#07c160' : '#1989fa'"
            stroke-width="4"
          />
          <div v-if="ch.total === 0" class="muted empty-tip">该章暂无知识点卡片，等你填充</div>
        </div>
      </div>

      <div class="card tip-card">
        <div class="section-title" style="margin-top:0">章节推进规则</div>
        <div class="muted">
          每天从「正在学」的章节取知识点，按顺序过；本章知识点全部学完，才自动进入下一章。
          复习不受章节限制，仍按遗忘曲线到期提醒。题目和 AI 判分留到知识点过完后再开。
        </div>
        <van-button block size="small" type="primary" plain class="go-today" @click="goToday">
          去学当前章节
        </van-button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.loading { display: block; text-align: center; padding: 40px 0; }
.overview { padding: 14px 16px; }
.overview-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.overview-num { font-size: 28px; font-weight: 500; line-height: 1.1; color: #07c160; }
.overview-count { font-size: 13px; color: #646566; }
.group { margin-top: 16px; }
.group-title { display: flex; justify-content: space-between; align-items: center; padding: 0 4px 8px; font-size: 14px; font-weight: 500; color: #323233; }
.group-title .muted { font-size: 12px; font-weight: 400; }
.chapter-card { padding: 11px 13px; margin-bottom: 8px; cursor: pointer; touch-action: manipulation; }
.chapter-card:active { background: #f2f3f5; }
.chev { color: #c8c9cc; font-size: 14px; }
.chapter-card.current { border: 1px solid #07c160; background: #f0fdf4; }
.chapter-card.empty { opacity: .65; }
.chapter-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.chapter-label { flex: 1; font-size: 14px; color: #323233; }
.chapter-count { font-size: 12px; }
.empty-tip { font-size: 12px; }
.tip-card { margin-top: 20px; }
.tip-card .muted { line-height: 1.6; font-size: 12px; }
.go-today { margin-top: 14px; }
</style>
