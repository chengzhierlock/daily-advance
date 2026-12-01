<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast } from 'vant'
import { getToday, getSubject, getConfigs, saveConfig, refreshToday, subjectName } from '../api'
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
  // 已完成的卡片也允许点进去回看（复习模式，不重复提交）
  router.push(`/study/${task.taskId}`)
}
const subjectLabel = computed(() => subjectName(subject.value))

// ---------------- 每日任务量设置 ----------------
const settingsOpen = ref(false)
const configs = ref([])
const saving = ref(false)

const openSettings = async () => {
  settingsOpen.value = true
  try {
    configs.value = await getConfigs()
  } catch (e) {
    showToast('读取配置失败')
  }
}

const saveSettings = async () => {
  saving.value = true
  try {
    for (const c of configs.value) {
      await saveConfig(c.subject, { dailyNew: c.dailyNew, maxReview: c.maxReview })
    }
    // 顺手重排今天还没做的任务，让新数量当场生效
    await refreshToday(subject.value)
    settingsOpen.value = false
    showSuccessToast('已保存')
    await load()
  } catch (e) {
    showToast('保存失败')
  } finally {
    saving.value = false
  }
}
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
          <div class="hero-right">
            <van-tag v-if="data.checkedIn" type="success" size="large">今日已打卡</van-tag>
            <van-tag v-else type="warning" size="large">今日待完成</van-tag>
            <button class="settings-btn" @click="openSettings">
              <van-icon name="setting-o" /> 每日量
            </button>
          </div>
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
        <div v-if="data.currentChapter" class="chapter-line">
          正在学：{{ data.currentChapter.label }}
        </div>
      </div>

      <div v-for="group in groups" :key="group.key">
        <div class="section-title">
          <span>{{ group.label }} <span class="muted">{{ doneCount(group.tasks) }}/{{ group.tasks.length }}</span></span>
          <van-tag v-if="group.required" plain type="primary">必做</van-tag>
          <van-tag v-else plain>选做</van-tag>
        </div>
        <div v-if="group.tasks.length === 0" class="card muted empty-hint">
          {{ group.key === 'NEW' ? '今天没有新学卡片：该科目章节已全部过完，或这一章暂时没有卡片' : '暂无任务' }}
        </div>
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

    <van-popup v-model:show="settingsOpen" position="bottom" round :style="{ maxHeight: '82vh' }">
      <div class="settings-panel">
        <div class="settings-head">每日任务量</div>
        <div class="muted settings-tip">
          按科目分别设置，保存后今天还没做的任务会立刻按新数量重排；已完成的不会变。
        </div>
        <div v-for="c in configs" :key="c.subject" class="setting-row">
          <span class="setting-name">{{ subjectName(c.subject) }}</span>
          <van-stepper v-model="c.dailyNew" :min="1" :max="30" integer button-size="26px" />
          <span class="muted unit">张/天</span>
        </div>
        <div class="settings-foot">
          <van-button block type="primary" :loading="saving" @click="saveSettings">保存</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.loading { display: block; text-align: center; margin-top: 80px; }
.hero-top { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; }
.streak-num { font-size: 34px; font-weight: 500; line-height: 1.1; color: #323233; }
.hero-right { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.settings-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  border: none;
  background: #f2f3f5;
  color: #646566;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 999px;
  touch-action: manipulation;
}
.progress-lines { margin-top: 18px; }
.progress-row { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.row-label { font-size: 13px; width: 30px; flex-shrink: 0; }
.progress-row :deep(.van-progress) { flex: 1; }
.count { width: 38px; text-align: right; flex-shrink: 0; }
.chapter-line { margin-top: 6px; font-size: 12px; color: #07c160; }
.task-card { padding: 13px 14px; }
.task-card.done { opacity: 0.55; }
.task-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.ellipsis { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.question { font-size: 14px; line-height: 1.55; color: #323233; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.ai-score-tag { margin-top: 6px; font-size: 11px; color: #ff976a; }
.empty-hint { font-size: 13px; line-height: 1.6; }

.settings-panel { padding: 18px 16px calc(18px + env(safe-area-inset-bottom)); }
.settings-head { font-size: 16px; font-weight: 500; text-align: center; color: #323233; }
.settings-tip { font-size: 12px; line-height: 1.6; margin: 8px 0 16px; }
.setting-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #f2f3f5;
}
.setting-name { flex: 1; font-size: 14px; color: #323233; }
.unit { font-size: 12px; width: 40px; text-align: right; }
.settings-foot { margin-top: 18px; }
</style>
