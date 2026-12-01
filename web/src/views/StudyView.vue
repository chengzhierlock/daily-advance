<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getToday, completeTask, getAiStatus, aiGrade, aiAsk } from '../api'

const route = useRoute()
const router = useRouter()
const taskId = Number(route.params.taskId)

const tasks = ref([])
const currentIndex = ref(0)
const showAnswer = ref(false)
const submitting = ref(false)
const aiAvailable = ref(false)
const aiStatusMsg = ref('')

// 主观题作答区
const userAnswer = ref('')
const grading = ref(false)
const gradeResult = ref(null)

// AI 讲解/追问
const askPanelOpen = ref(false)
const askQuestion = ref('')
const asking = ref(false)
const askAnswer = ref('')

const current = computed(() => tasks.value[currentIndex.value])
const isEssay = computed(() => current.value?.cardType === 'QUESTION')
// 已完成的卡片：进入即回看模式，只展示答案，不再提交熟悉度
const isDone = computed(() => current.value?.status === 'DONE')

const options = computed(() => {
  const raw = current.value?.options
  if (!raw) return []
  try { return JSON.parse(raw) } catch { return [] }
})

const buttons = computed(() => {
  if (isEssay.value) {
    return [
      { label: '没答好', result: 'WRONG', type: 'default' },
      { label: '基本会', result: 'HARD', type: 'warning' },
      { label: '掌握了', result: 'RIGHT', type: 'primary' },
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
    const [data, status] = await Promise.all([getToday(), getAiStatus()])
    tasks.value = data.tasks || []
    const idx = tasks.value.findIndex((t) => t.taskId === taskId)
    currentIndex.value = idx >= 0 ? idx : 0
    aiAvailable.value = !!status.available
    aiStatusMsg.value = status.message || ''
    initCurrent()
  } catch (e) {
    showToast('加载失败')
  }
})

watch(currentIndex, initCurrent)

function initCurrent() {
  const t = current.value
  // 回看已完成卡片时直接展开答案
  showAnswer.value = !!t && t.status === 'DONE'
  gradeResult.value = null
  askAnswer.value = ''
  askQuestion.value = ''
  askPanelOpen.value = false
  userAnswer.value = t?.userAnswer || ''
}

/** AI 判分 */
const doGrade = async () => {
  if (!current.value || grading.value) return
  if (!userAnswer.value.trim()) {
    showToast('先写下你的答案')
    return
  }
  grading.value = true
  try {
    const r = await aiGrade(current.value.taskId, userAnswer.value)
    if (!r.available) {
      showToast(r.message || 'AI 不可用')
      return
    }
    gradeResult.value = r
    showAnswer.value = true
  } catch (e) {
    showToast('判分失败：' + (e.response?.data?.message || '网络错误'))
  } finally {
    grading.value = false
  }
}

/** AI 讲解 / 追问 */
const doAsk = async () => {
  if (!current.value || asking.value) return
  asking.value = true
  try {
    const r = await aiAsk(current.value.cardId, askQuestion.value || '请讲解这个知识点，并指出易错点')
    if (!r.available) {
      showToast(r.message || 'AI 不可用')
      return
    }
    askAnswer.value = r.answer
  } catch (e) {
    showToast('提问失败：' + (e.response?.data?.message || '网络错误'))
  } finally {
    asking.value = false
  }
}

const submit = async (result) => {
  if (submitting.value || !current.value || isDone.value) return
  // 主观题若未作答，提醒但不强制（可手动判分）
  if (isEssay.value && !userAnswer.value.trim()) {
    showToast('建议先作答，或直接选择熟悉度')
  }
  submitting.value = true
  try {
    const extra = isEssay.value ? {
      userAnswer: userAnswer.value.trim(),
      aiScore: gradeResult.value?.score ?? null,
      aiFeedback: gradeResult.value ? JSON.stringify(gradeResult.value) : null,
    } : {}
    const data = await completeTask(current.value.taskId, result, extra)
    tasks.value = data.tasks || []
    showToast(data.checkedIn ? '今日已自动打卡' : '已记录，继续下一张')
    const next = tasks.value.findIndex((t) => t.status === 'PENDING')
    if (next >= 0) {
      currentIndex.value = next
    } else {
      router.push('/')
    }
  } catch (e) {
    showToast('提交失败')
  } finally {
    submitting.value = false
  }
}

const verdictText = computed(() => {
  const v = gradeResult.value?.verdict
  return v === 'RIGHT' ? '掌握较好' : v === 'HARD' ? '基本理解' : v === 'WRONG' ? '需要加强' : ''
})
</script>

<template>
  <div class="study-shell">
    <div class="study-head" @click="router.push('/')">
      <van-icon name="arrow-left" size="18" />
      <span>今日任务</span>
    </div>

    <div v-if="current" class="study-card">
      <div class="tags">
        <van-tag plain :type="isEssay ? 'warning' : 'primary'">{{ isEssay ? '问答题' : '知识点' }}</van-tag>
        <van-tag plain>{{ current.category }}</van-tag>
        <span class="muted">{{ current.chapter }}</span>
      </div>
      <div class="question-text">{{ current.question }}</div>

      <div v-if="options.length" class="options">
        <div v-for="(option, i) in options" :key="i" class="option">{{ option }}</div>
      </div>

      <!-- 主观题作答区 -->
      <div v-if="isEssay" class="answer-area">
        <div class="answer-label">你的作答</div>
        <van-field
          v-model="userAnswer"
          type="textarea"
          rows="4"
          autosize
          placeholder="写出你的答案，再由 AI 对照参考答案判分"
          class="answer-field"
        />
        <van-button
          v-if="aiAvailable && !isDone"
          block
          size="small"
          type="primary"
          plain
          :loading="grading"
          class="grade-btn"
          @click="doGrade"
        >AI 判分</van-button>
        <div v-else-if="!isDone" class="ai-tip">{{ aiStatusMsg }}</div>
      </div>

      <!-- AI 判分结果 -->
      <div v-if="gradeResult" class="grade-result">
        <div class="grade-head">
          <span class="grade-score">{{ gradeResult.score }}</span>
          <span class="grade-verdict">{{ verdictText }}</span>
          <van-tag :type="gradeResult.verdict === 'RIGHT' ? 'success' : gradeResult.verdict === 'HARD' ? 'warning' : 'danger'">
            {{ gradeResult.verdict }}
          </van-tag>
        </div>
        <div v-if="gradeResult.comment" class="grade-comment">{{ gradeResult.comment }}</div>
        <div v-if="gradeResult.hitPoints?.length" class="point-block">
          <div class="point-title hit">✓ 答对的要点</div>
          <div v-for="(p, i) in gradeResult.hitPoints" :key="'h'+i" class="point-item">{{ p }}</div>
        </div>
        <div v-if="gradeResult.missedPoints?.length" class="point-block">
          <div class="point-title miss">✗ 遗漏的要点</div>
          <div v-for="(p, i) in gradeResult.missedPoints" :key="'m'+i" class="point-item">{{ p }}</div>
        </div>
        <div v-if="gradeResult.suggestion" class="point-block">
          <div class="point-title">建议</div>
          <div class="point-item">{{ gradeResult.suggestion }}</div>
        </div>
      </div>

      <div v-if="showAnswer || !isEssay" class="answer">
        <div class="answer-label">参考答案与详解</div>
        <div class="answer-text">{{ current.answer }}</div>
      </div>
      <div v-else-if="!gradeResult" class="reveal" @click="showAnswer = true">点击显示参考答案</div>

      <!-- AI 讲解 / 追问 -->
      <div class="ask-section">
        <div v-if="aiAvailable" class="ask-toggle" @click="askPanelOpen = !askPanelOpen">
          <van-icon name="chat-o" size="16" />
          <span>{{ askPanelOpen ? '收起 AI 讲解' : '让 AI 讲讲这题 / 追问' }}</span>
          <van-icon :name="askPanelOpen ? 'arrow-up' : 'arrow-down'" size="14" />
        </div>
        <div v-if="askPanelOpen && aiAvailable" class="ask-panel">
          <van-field
            v-model="askQuestion"
            placeholder="例如：为什么这里要用头结点？"
            class="ask-input"
          />
          <van-button block size="small" type="primary" :loading="asking" @click="doAsk">
            {{ askQuestion.trim() ? '提问' : '讲解这道题' }}
          </van-button>
          <div v-if="askAnswer" class="ask-answer">{{ askAnswer }}</div>
        </div>
      </div>
    </div>

    <div v-if="isDone" class="actions">
      <van-button block type="primary" @click="router.push('/')">已完成 · 返回今日任务</van-button>
    </div>
    <div v-else-if="showAnswer || !isEssay || gradeResult" class="actions">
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
.study-shell { display: flex; flex-direction: column; height: 100vh; height: 100dvh; max-width: 480px; margin: 0 auto; background: #f7f8fa; }
.study-head { display: flex; align-items: center; gap: 6px; padding: 14px 16px; font-size: 14px; color: #646566; flex-shrink: 0; }
.study-card { flex: 1; margin: 0 12px; background: #fff; border-radius: 12px; padding: 18px; overflow-y: auto; }
.tags { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; }
.question-text { font-size: 17px; line-height: 1.65; font-weight: 500; color: #323233; }
.options { margin-top: 14px; }
.option { padding: 10px 12px; background: #f7f8fa; border-radius: 8px; margin-bottom: 8px; font-size: 14px; line-height: 1.5; }
.answer-area { margin-top: 20px; }
.answer-label { font-size: 13px; color: #969799; margin-bottom: 8px; }
.answer-field { background: #f7f8fa; border-radius: 8px; padding: 6px; }
.grade-btn { margin-top: 10px; }
.ai-tip { font-size: 12px; color: #969799; padding: 8px 0; line-height: 1.5; }
.grade-result { margin-top: 16px; padding: 12px; background: #f0fdf4; border: 1px solid #d9f2e3; border-radius: 8px; }
.grade-head { display: flex; align-items: center; gap: 8px; }
.grade-score { font-size: 26px; font-weight: 600; color: #07c160; }
.grade-verdict { flex: 1; font-size: 14px; color: #323233; }
.grade-comment { font-size: 13px; line-height: 1.6; color: #646566; margin-top: 8px; }
.point-block { margin-top: 10px; }
.point-title { font-size: 12px; font-weight: 500; color: #646566; margin-bottom: 4px; }
.point-title.hit { color: #07c160; }
.point-title.miss { color: #ee0a24; }
.point-item { font-size: 12px; line-height: 1.6; color: #646566; padding-left: 10px; }
.answer { margin-top: 20px; padding-top: 16px; border-top: 1px solid #ebedf0; }
.answer-text { font-size: 15px; line-height: 1.7; white-space: pre-wrap; }
.reveal { margin-top: 24px; text-align: center; padding: 14px; border: 1px dashed #dcdee0; border-radius: 8px; color: #969799; font-size: 14px; }
.ask-section { margin-top: 20px; border-top: 1px solid #ebedf0; padding-top: 12px; }
.ask-toggle { display: flex; align-items: center; gap: 6px; color: #1989fa; font-size: 13px; }
.ask-toggle span { flex: 1; }
.ask-panel { margin-top: 10px; }
.ask-input { background: #f7f8fa; border-radius: 8px; margin-bottom: 8px; }
.ask-answer { margin-top: 10px; padding: 10px 12px; background: #f0f7ff; border-radius: 8px; font-size: 13px; line-height: 1.7; white-space: pre-wrap; color: #323233; }
.actions { padding: 12px 12px calc(12px + env(safe-area-inset-bottom, 0px)); display: flex; flex-direction: column; gap: 8px; flex-shrink: 0; }
.hint { text-align: center; padding: 16px; flex-shrink: 0; }
</style>
