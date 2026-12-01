<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getToday, getSubject, SUBJECTS } from '../api'
import SubjectSwitch from '../components/SubjectSwitch.vue'

const router = useRouter()
const data = ref(null)
const loading = ref(true)
const subject = ref(getSubject())

const load = async () => {
  loading.value = true
  try {
    data.value = await getToday(subject.value)
  } catch (e) {
    showToast('加载失败，请确认后端已启动')
  } finally {
    loading.value = false
  }
}
onMounted(load)

const changeSubject = async (value) => {
  subject.value = value
  await load()
}

const pct = (a, b) => (b ? Math.round((a / b) * 100) : 0)

const groups = computed(() => {
  const tasks = data.value?.tasks || []
  return [
    { key: 'REVIEW', label: '到期复习', required: true, tasks: tasks.filter((t) => t.taskType === 'REVIEW') },
    { key: 'NEW', label: '新学卡片', required: true, tasks: tasks.filter((t) => t.taskType === 'NEW') },
    { key: 'PRACTICE', label: '练习题', required: false, tasks: tasks.filter((t) => t.taskType === 'PRACTICE') },
  ]
})

const doneCount = (tasks) => tasks.filter((t) => t.status === 'DONE').length
const goStudy = (task) => {
  if (task.status === 'DONE') return
  router.push(`/study/${task.taskId}`)
}
const subjectLabel = computed(() => SUBJECTS.find((s) => s.value === subject.value)?.label || subject.value)
</script>

<template>
  <div class="page">
    <SubjectSwitch v-model="subject" :subjects="data?.subjects || []" @change="changeSubject" />

    <van-loading v-if="loading" class="loading" size="24px">加载中...</van-loading>

    <template v-else-if="data">
      <div class="card hero">
        <div class="hero-top">
          <div>
            <div class="streak-num">{{ data.streak }}</div>
            <div class="muted">{{ subjectLabel }} · 连续打卡天数</div>
          </div>
          <van-tag v-if="data.checkedIn" type="success" size="large">今日已打卡</van-tag>
          <van-tag v-else type="warning" size="large">今日待完成</van-tag>
        </div>
        <div class="progress-lines">
          <div class="progress-row">
            <span class="row-label">复习</span>
            <van-progress :percentage="pct(data.progress.reviewDone, data.progress.reviewTotal)" :show-pivot="false" />
            <span class="muted count">{{ data.progress.reviewDone }}/{{ data.progress.reviewTotal }}</span>
          </div>
          <div class="progress-row">
            <span class="row-label">新学</span>
            <van-progress :percentage="pct(data.progress.newDone, data.progress.newTotal)" :show-pivot="false" color="#ff976a" />
            <span class="muted count">{{ data.progress.newDone }}/{{ data.progress.newTotal }}</span>
          </div>
          <div class="progress-row">
            <span class="row-label">练习</span>
            <van-progress :percentage="pct(data.progress.practiceDone, data.progress.practiceTotal)" :show-pivot="false" color="#1989fa" />
            <span class="muted count">{{ data.progress.practiceDone }}/{{ data.progress.practiceTotal }}</span>
          </div>
        </div>
      </div>

      <div v-for="group in groups" :key="group.key">
        <div class="section-title">
          <span>{{ group.label }} <span class="muted">{{ doneCount(group.tasks) }}/{{ group.tasks.length }}</span></span>
          <van-tag v-if="group.required" plain type="primary">必做</van-tag>
          <van-tag v-else plain>选做</van-tag>
        </div>
        <div v-if="group.tasks.length === 0" class="card muted">暂无任务</div>
        <div
          v-for="task in group.tasks"
          :key="task.taskId"
          class="card task-card"
          :class="{ done: task.status === 'DONE' }"
          @click="goStudy(task)"
        >
          <div class="task-head">
            <van-tag plain :type="task.cardType === 'QUESTION' ? 'warning' : 'primary'">
              {{ task.cardType === 'QUESTION' ? '问答' : '知识点' }}
            </van-tag>
            <span class="muted ellipsis">{{ task.category }} · {{ task.chapter }}</span>
            <van-icon v-if="task.status === 'DONE'" name="checked" color="#07c160" size="18" />
            <van-icon v-else name="arrow" color="#c8c9cc" />
          </div>
          <div class="question">{{ task.question }}</div>
          <div v-if="task.aiScore != null" class="ai-score-tag">AI 判分 {{ task.aiScore }}</div>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.loading { display: block; text-align: center; margin-top: 80px; }
.hero-top { display: flex; align-items: center; justify-content: space-between; }
.streak-num { font-size: 34px; font-weight: 500; line-height: 1.1; color: #323233; }
.progress-lines { margin-top: 18px; }
.progress-row { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.row-label { font-size: 13px; width: 30px; flex-shrink: 0; }
.progress-row :deep(.van-progress) { flex: 1; }
.count { width: 38px; text-align: right; flex-shrink: 0; }
.task-card { padding: 13px 14px; }
.task-card.done { opacity: 0.55; }
.task-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.ellipsis { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.question { font-size: 14px; line-height: 1.55; color: #323233; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.ai-score-tag { margin-top: 6px; font-size: 11px; color: #ff976a; }
</style>
