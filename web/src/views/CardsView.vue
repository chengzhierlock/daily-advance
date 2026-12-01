<script setup>
import { ref, onMounted } from 'vue'
import { showToast } from 'vant'
import { getCards, createCard, getSubject, SUBJECTS, subjectName } from '../api'

const cards = ref([])
const subject = ref(getSubject())
const category = ref('')
const showAdd = ref(false)
const loading = ref(false)
// 点卡片展开/收起答案
const expanded = ref(new Set())
const toggle = (id) => {
  const next = new Set(expanded.value)
  next.has(id) ? next.delete(id) : next.add(id)
  expanded.value = next
}

const form = ref({
  subject: getSubject(),
  category: '',
  cardType: 'KNOWLEDGE',
  chapter: '',
  question: '',
  answer: '',
})

const subjectOptions = [
  ...SUBJECTS.map((s) => ({ text: s.label, value: s.value })),
  { text: '全部', value: '' },
]

const load = async () => {
  loading.value = true
  try {
    cards.value = await getCards({
      subject: subject.value || undefined,
      category: category.value || undefined,
    })
  } catch (e) {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}
onMounted(load)

const save = async () => {
  if (!form.value.question.trim() || !form.value.answer.trim()) {
    showToast('问题和答案必填')
    return
  }
  try {
    await createCard(form.value)
    showAdd.value = false
    showToast('卡片已添加')
    form.value = {
      subject: subject.value || getSubject(),
      category: '',
      cardType: 'KNOWLEDGE',
      chapter: '',
      question: '',
      answer: '',
    }
    load()
  } catch (e) {
    showToast('保存失败')
  }
}
</script>

<template>
  <div class="page">
    <div class="filter-bar">
      <van-dropdown-menu>
        <van-dropdown-item v-model="subject" :options="subjectOptions" @change="load" />
      </van-dropdown-menu>
      <van-search v-model="category" placeholder="分类筛选，如 数据结构" @search="load" />
    </div>

    <div class="section-title">
      <span>卡片列表 <span class="muted">{{ cards.length }} 张</span></span>
      <van-button size="small" type="primary" icon="plus" @click="showAdd = true">新增</van-button>
    </div>

    <van-loading v-if="loading" size="20px" class="loading" />
    <div v-else-if="cards.length === 0" class="card muted">没有符合条件的卡片</div>
    <div
      v-for="card in cards"
      :key="card.id"
      class="card item-card"
      :class="{ open: expanded.has(card.id) }"
      @click="toggle(card.id)"
    >
      <div class="item-head">
        <van-tag plain type="primary">{{ subjectName(card.subject) }}</van-tag>
        <van-tag plain>{{ card.cardType === 'QUESTION' ? '题目' : '知识点' }}</van-tag>
        <span class="muted ellipsis">{{ card.category }} · {{ card.chapter }}</span>
        <van-icon :name="expanded.has(card.id) ? 'arrow-up' : 'arrow-down'" class="chev" />
      </div>
      <div class="item-q">{{ card.question }}</div>
      <div class="item-a muted" :class="{ full: expanded.has(card.id) }">{{ card.answer }}</div>
    </div>

    <van-popup v-model:show="showAdd" position="bottom" round style="height: 82%">
      <div class="form">
        <div class="form-title">新增学习卡</div>
        <van-field label="科目">
          <template #input>
            <van-radio-group v-model="form.subject" direction="horizontal" class="subject-radios">
              <van-radio v-for="s in SUBJECTS" :key="s.value" :name="s.value">{{ s.short }}</van-radio>
            </van-radio-group>
          </template>
        </van-field>
        <van-field label="类型">
          <template #input>
            <van-radio-group v-model="form.cardType" direction="horizontal">
              <van-radio name="KNOWLEDGE">知识点</van-radio>
              <van-radio name="QUESTION">题目</van-radio>
            </van-radio-group>
          </template>
        </van-field>
        <van-field v-model="form.category" label="分类" placeholder="如：数据结构" />
        <van-field v-model="form.chapter" label="章节" placeholder="如：第2章 线性表" />
        <van-field v-model="form.question" label="问题" type="textarea" rows="2" placeholder="要记住的问题或题干" autosize />
        <van-field v-model="form.answer" label="答案" type="textarea" rows="4" placeholder="答案或详解" autosize />
        <div class="form-actions">
          <van-button block type="primary" @click="save">保存卡片</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.filter-bar { position: sticky; top: 0; z-index: 5; background: #f7f8fa; }
.subject-radios { flex-wrap: wrap; gap: 4px 0; }
.subject-radios :deep(.van-radio) { margin-right: 14px; margin-bottom: 6px; }
.item-card { padding: 13px 14px; cursor: pointer; touch-action: manipulation; }
.item-card:active { background: #f2f3f5; }
.item-card.open { border-left: 3px solid #1989fa; }
.chev { color: #c8c9cc; font-size: 14px; flex-shrink: 0; }
.item-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.ellipsis { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-q { font-size: 14px; line-height: 1.5; margin-bottom: 6px; }
.item-a { font-size: 12px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.item-a.full { display: block; overflow: visible; white-space: pre-wrap; line-height: 1.7; margin-top: 4px; padding-top: 8px; border-top: 1px dashed #ebedf0; }
.loading { display: block; text-align: center; padding: 40px 0; }
.form { padding: 16px; height: 100%; overflow-y: auto; }
.form-title { font-size: 16px; font-weight: 500; text-align: center; margin-bottom: 16px; }
.form-actions { margin-top: 20px; }
</style>
