<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getToday, completeTask } from '../api'

const route = useRoute()
const router = useRouter()
const taskId = Number(route.params.taskId)

const tasks = ref([])
const currentIndex = ref(0)
const showAnswer = ref(false)
const submitting = ref(false)

const current = computed(() => tasks.value[currentIndex.value])

const options = computed(() => {
  const raw = current.value?.options
  if (!raw) return []
  try {
    return JSON.parse(raw)
  } catch {
    return []
  }
})

const buttons = computed(() => {
  if (current.value?.cardType === 'QUESTION') {
    return [
      { label: '答错', result: 'WRONG', type: 'default' },
      { label: '不确定', result: 'HARD', type: 'warning' },
      { label: '答对', result: 'RIGHT', type: 'primary' },
    ]
  }
  return [
    { label: '忘了', result: 'AGAIN', type: 'default' },
    { label: '模糊', result: 'HARD', type: 'warning' },
    { label: '记住了', result: 'GOOD', type: 'primary' },
  ]
})

onMounted(async () => {
  try {
    const data = await getToday()
    tasks.value = data.tasks || []
    const idx = tasks.value.findIndex((t) => t.taskId === taskId)
    currentIndex.value = idx >= 0 ? idx : 0
  } catch (e) {
    showToast('加载失败')
  }
})

const submit = async (result) => {
  if (submitting.value || !current.value) return
  submitting.value = true
  try {
    const data = await completeTask(current.value.taskId, result)
    tasks.value = data.tasks || []
    showAnswer.value = false
    const next = tasks.value.findIndex((t) => t.status === 'PENDING')
    if (next >= 0) {
      currentIndex.value = next
      showToast(data.checkedIn ? '今日已自动打卡' : '已记录，继续下一张')
    } else {
      showToast('今日任务全部完成，已自动打卡')
      router.push('/')
    }
  } catch (e) {
    showToast('提交失败')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="study-shell">
    <div class="study-head" @click="router.push('/')">
      <van-icon name="arrow-left" size="18" />
      <span>今日任务</span>
    </div>

    <div v-if="current" class="study-card">
      <div class="tags">
        <van-tag plain type="primary">{{ current.subject }}</van-tag>
        <van-tag plain>{{ current.category }}</van-tag>
        <span class="muted">{{ current.chapter }}</span>
      </div>
      <div class="question-text">{{ current.question }}</div>

      <div v-if="options.length" class="options">
        <div v-for="(option, i) in options" :key="i" class="option">{{ option }}</div>
      </div>

      <div v-if="showAnswer" class="answer">
        <div class="answer-label">答案与详解</div>
        <div class="answer-text">{{ current.answer }}</div>
      </div>
      <div v-else class="reveal" @click="showAnswer = true">点击显示答案</div>
    </div>

    <div v-if="showAnswer" class="actions">
      <van-button
        v-for="btn in buttons"
        :key="btn.result"
        block
        :type="btn.type"
        :loading="submitting"
        @click="submit(btn.result)"
      >{{ btn.label }}</van-button>
    </div>

    <div v-else class="hint muted">先自己想一遍，再看答案</div>
  </div>
</template>

<style scoped>
.study-shell { display: flex; flex-direction: column; height: 100vh; max-width: 480px; margin: 0 auto; background: #f7f8fa; }
.study-head { display: flex; align-items: center; gap: 6px; padding: 14px 16px; font-size: 14px; color: #646566; }
.study-card { flex: 1; margin: 0 12px; background: #fff; border-radius: 12px; padding: 20px 18px; overflow-y: auto; }
.tags { display: flex; align-items: center; gap: 8px; margin-bottom: 20px; flex-wrap: wrap; }
.question-text { font-size: 17px; line-height: 1.65; font-weight: 500; color: #323233; }
.options { margin-top: 16px; }
.option { padding: 10px 12px; background: #f7f8fa; border-radius: 8px; margin-bottom: 8px; font-size: 14px; line-height: 1.5; }
.answer { margin-top: 24px; padding-top: 18px; border-top: 1px solid #ebedf0; }
.answer-label { font-size: 13px; color: #969799; margin-bottom: 8px; }
.answer-text { font-size: 15px; line-height: 1.7; white-space: pre-wrap; }
.reveal { margin-top: 28px; text-align: center; padding: 14px; border: 1px dashed #dcdee0; border-radius: 8px; color: #969799; font-size: 14px; }
.actions { padding: 12px; display: flex; flex-direction: column; gap: 8px; }
.hint { text-align: center; padding: 16px; }
</style>
