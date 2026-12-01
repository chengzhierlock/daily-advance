<script setup>
import { SUBJECTS, getSubject, setSubject } from '../api'

const props = defineProps({
  modelValue: { type: String, default: '408' },
  subjects: { type: Array, default: () => [] }, //  [{subject, total, learned}]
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
      v-for="s in SUBJECTS"
      :key="s.value"
      class="subject-btn"
      :class="{ active: modelValue === s.value }"
      @click="choose(s.value)"
    >
      <span class="subject-name">{{ s.short }}</span>
      <span v-if="badge(s.value)" class="subject-badge">{{ badge(s.value) }}</span>
    </button>
  </div>
</template>

<style scoped>
.subject-switch {
  display: flex;
  gap: 8px;
  padding: 12px 12px 4px;
}
.subject-btn {
  flex: 1;
  min-width: 0;
  border: 1px solid #ebedf0;
  background: #fff;
  border-radius: 10px;
  padding: 10px 4px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  color: #646566;
  font-size: 14px;
  transition: all .15s;
}
.subject-btn.active {
  background: #07c160;
  border-color: #07c160;
  color: #fff;
  font-weight: 500;
}
.subject-badge {
  font-size: 10px;
  opacity: .8;
}
</style>
