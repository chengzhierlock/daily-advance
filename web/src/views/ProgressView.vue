<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { getStats, getCalendar, getSubject, SUBJECTS, getDayDetail } from '../api'
import SubjectSwitch from '../components/SubjectSwitch.vue'

const stats = ref({})
const checkins = ref([])
const subject = ref(getSubject())
const now = new Date()
const year = now.getFullYear()
const month = now.getMonth() + 1

const calendarDays = computed(() => {
  const firstWeekday = new Date(year, month - 1, 1).getDay()
  const total = new Date(year, month, 0).getDate()
  const days = []
  for (let i = 0; i < firstWeekday; i++) days.push(null)
  for (let d = 1; d <= total; d++) {
    const date = `${year}-${String(month).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    days.push({
      day: d,
      date,
      checked: checkins.value.some((c) => c.checkinDate === date),
      isToday: d === now.getDate(),
    })
  }
  return days
})

const checkedThisMonth = computed(() => checkins.value.length)
const subjectLabel = computed(() => SUBJECTS.find((s) => s.value === subject.value)?.label || subject.value)

const load = async () => {
  try {
    const [s, c] = await Promise.all([
      getStats(subject.value),
      getCalendar(year, month, subject.value),
    ])
    stats.value = s
    checkins.value = c
  } catch (e) {
    // 静默失败
  }
}
onMounted(load)
watch(subject, load)

// 点日历格子看当天详情
const showDay = ref(false)
const dayLoading = ref(false)
const dayData = ref(null)
const dayError = ref('')

const openDay = async (d) => {
  if (!d) return
  showDay.value = true
  dayLoading.value = true
  dayError.value = ''
  dayData.value = null
  try {
    dayData.value = await getDayDetail(subject.value, d.date)
    dayData.value.displayDate = `${d.date.slice(5).replace('-', ' 月 ')} 日`
  } catch (e) {
    console.error('[progress] 当天详情加载失败：', e)
    dayError.value = '加载失败，稍后再试'
  } finally {
    dayLoading.value = false
  }
}

const typeText = (t) => ({ NEW: '新学', REVIEW: '复习', PRACTICE: '练习' }[t] || t)
</script>

<template>
  <div class="page">
    <SubjectSwitch v-model="subject" />

    <div class="card streak-card">
      <div class="streak-num">{{ stats.streak || 0 }}</div>
      <div class="muted">{{ subjectLabel }} · 连续打卡天数</div>
      <div class="divider"></div>
      <div class="mini-stats">
        <div><div class="mini-num">{{ stats.totalCards || 0 }}</div><div class="muted">卡片总数</div></div>
        <div><div class="mini-num">{{ stats.learnedCards || 0 }}</div><div class="muted">已学</div></div>
        <div><div class="mini-num">{{ stats.masteredCards || 0 }}</div><div class="muted">已掌握</div></div>
      </div>
    </div>

    <div class="card">
      <div class="section-title" style="margin-top:0">
        <span>{{ year }} 年 {{ month }} 月</span>
        <span class="muted">已打卡 {{ checkedThisMonth }} 天</span>
      </div>
      <div class="weekdays">
        <span v-for="w in ['日','一','二','三','四','五','六']" :key="w">{{ w }}</span>
      </div>
      <div class="calendar">
        <div v-for="(d, i) in calendarDays" :key="i" class="day-cell">
          <div
            v-if="d"
            class="day"
            :class="{ checked: d.checked, today: d.isToday }"
            @click="openDay(d)"
          >{{ d.day }}</div>
        </div>
      </div>
      <div class="legend">
        <span class="legend-dot checked"></span> 已打卡
        <span class="legend-dot"></span> 未打卡
        <span class="legend-tip">点日期看当天详情</span>
      </div>
    </div>

    <van-popup v-model:show="showDay" position="bottom" round :style="{ maxHeight: '70%' }">
      <div class="day-panel">
        <div class="day-head">
          <span>{{ dayData?.displayDate || '' }}</span>
          <van-tag v-if="dayData" :type="dayData.checked ? 'success' : 'default'" size="small">
            {{ dayData.checked ? '已打卡' : '未打卡' }}
          </van-tag>
        </div>

        <van-loading v-if="dayLoading" size="18px" class="day-loading">读取中...</van-loading>

        <div v-else-if="dayError" class="muted day-empty">{{ dayError }}</div>

        <template v-else-if="dayData">
          <div class="day-stats">
            <div><div class="n">{{ dayData.newDone }}/{{ dayData.newTotal }}</div><div class="muted">新学</div></div>
            <div><div class="n">{{ dayData.reviewDone }}/{{ dayData.reviewTotal }}</div><div class="muted">复习</div></div>
            <div><div class="n">{{ dayData.done }}/{{ dayData.total }}</div><div class="muted">全部任务</div></div>
          </div>

          <div v-if="!dayData.items.length" class="muted day-empty">当天没有学习记录</div>
          <div v-else class="day-items">
            <div v-for="it in dayData.items" :key="it.taskId" class="day-item">
              <van-tag plain size="small" :type="it.taskType === 'NEW' ? 'primary' : 'success'">{{ typeText(it.taskType) }}</van-tag>
              <span class="q">{{ it.question }}</span>
              <van-icon :name="it.status === 'DONE' ? 'checked' : 'circle'" :color="it.status === 'DONE' ? '#07c160' : '#c8c9cc'" />
            </div>
          </div>
        </template>
      </div>
    </van-popup>

    <div class="card rule-card">
      <div class="section-title" style="margin-top:0">打卡规则（每科独立）</div>
      <div class="muted">某科到期复习全部清空 + 新学卡片达标 → 该科自动打卡，连续天数独立计算。练习题选做，不影响打卡。</div>
    </div>
  </div>
</template>

<style scoped>
.streak-card { text-align: center; }
.streak-num { font-size: 42px; font-weight: 500; line-height: 1.2; color: #07c160; }
.divider { height: 1px; background: #ebedf0; margin: 16px 0; }
.mini-stats { display: flex; justify-content: space-around; }
.mini-num { font-size: 20px; font-weight: 500; margin-bottom: 2px; }
.weekdays, .calendar { display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; }
.weekdays span { font-size: 12px; color: #969799; padding: 6px 0; }
.day-cell { padding: 5px 0; }
.day { width: 30px; height: 30px; line-height: 30px; margin: 0 auto; border-radius: 50%; font-size: 13px; color: #646566; cursor: pointer; touch-action: manipulation; }
.day:active { background: #ebedf0; }
.day.checked:active { background: #06ad56; }
.day.checked { background: #07c160; color: #fff; }
.day.today { border: 1px solid #07c160; }
.legend { margin-top: 14px; font-size: 12px; color: #969799; display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.legend-tip { margin-left: auto; color: #c8c9cc; }
.day-panel { padding: 18px 16px 26px; }
.day-head { display: flex; align-items: center; justify-content: space-between; font-size: 16px; font-weight: 500; margin-bottom: 14px; }
.day-loading { display: block; text-align: center; padding: 24px 0; }
.day-empty { padding: 18px 0; text-align: center; font-size: 13px; }
.day-stats { display: flex; justify-content: space-around; padding: 12px 0 16px; border-bottom: 1px solid #f2f3f5; margin-bottom: 8px; text-align: center; }
.day-stats .n { font-size: 18px; font-weight: 500; color: #323233; }
.day-stats .muted { font-size: 11px; margin-top: 2px; }
.day-items { max-height: 42vh; overflow-y: auto; }
.day-item { display: flex; align-items: center; gap: 8px; padding: 9px 0; border-bottom: 1px solid #f7f8fa; font-size: 13px; }
.day-item .q { flex: 1; color: #323233; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.legend-dot { width: 10px; height: 10px; border-radius: 50%; background: #ebedf0; display: inline-block; margin-left: 8px; }
.legend-dot.checked { background: #07c160; margin-left: 0; }
.rule-card .muted { line-height: 1.6; }
</style>
