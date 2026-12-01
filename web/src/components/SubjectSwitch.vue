<script setup>
import { SUBJECTS, setSubject } from '../api'

const props = defineProps({
  modelValue: { type: String, default: 'DS' },
  subjects: { type: Array, default: () => [] }, // [{subject, total, learned}]
})
const emit = defineEmits(['update:modelValue', 'change'])

const choose = (value) => {
  if (value === props.modelValue) return
  setSubject(value)
  emit('update:modelValue', value)
  emit('change', value)
}

const badge = (value) => {
  const s = props.subjects.find((x) => x.subject === value)
  return s ? `${s.learned}/${s.total}` : ''
}
</script>

<template>
  <div class="subject-switch">
    <button
      v-for="(s, i) in SUBJECTS"
      :key="s.value"
      class="subject-btn"
      :class="{ active: modelValue === s.value, wide: i >= 4 }"
      @click="choose(s.value)"
    >
      <span class="subject-name">{{ s.short }}</span>
      <span v-if="badge(s.value)" class="subject-badge">{{ badge(s.value) }}</span>
    </button>
  </div>
</template>

<style scoped>
/* 408 拆成四门后共六科：上面四门、下面两门各占两格，一屏放得下 */
.subject-switch {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
  padding: 10px 12px 2px;
}
.subject-btn {
  border: 1px solid #ebedf0;
  background: #fff;
  border-radius: 9px;
  padding: 7px 2px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  color: #646566;
  font-size: 13px;
  line-height: 1.2;
  transition: all 0.15s;
  touch-action: manipulation;
}
.subject-btn.wide {
  grid-column: span 2;
}
.subject-btn.active {
  background: #07c160;
  border-color: #07c160;
  color: #fff;
  font-weight: 500;
}
.subject-btn.active .subject-badge {
  color: rgba(255, 255, 255, 0.85);
}
.subject-name {
  white-space: nowrap;
}
.subject-badge {
  font-size: 10px;
  color: #969799;
}
</style>
