<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { getStats, getCalendar, getSubject, SUBJECTS } from '../api'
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
          <div v-if="d" class="day" :class="{ checked: d.checked, today: d.isToday }">{{ d.day }}</div>
        </div>
      </div>
      <div class="legend">
        <span class="legend-dot checked"></span> 已打卡
        <span class="legend-dot"></span> 未打卡
      </div>
    </div>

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
.day { width: 30px; height: 30px; line-height: 30px; margin: 0 auto; border-radius: 50%; font-size: 13px; color: #646566; }
.day.checked { background: #07c160; color: #fff; }
.day.today { border: 1px solid #07c160; }
.legend { margin-top: 14px; font-size: 12px; color: #969799; display: flex; align-items: center; gap: 6px; }
.legend-dot { width: 10px; height: 10px; border-radius: 50%; background: #ebedf0; display: inline-block; margin-left: 8px; }
.legend-dot.checked { background: #07c160; margin-left: 0; }
.rule-card .muted { line-height: 1.6; }
</style>
