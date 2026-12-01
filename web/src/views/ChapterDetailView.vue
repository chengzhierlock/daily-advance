<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCards, getSubject } from '../api'

const route = useRoute()
const router = useRouter()

const chapterId = route.params.chapterId
const chapterLabel = route.query.label || '章节'
const subject = route.query.subject || getSubject()

const cards = ref([])
const loading = ref(true)
const failed = ref(false)
// 默认收起答案，先自问一遍再看；点卡片展开
const expanded = ref(new Set())
const allExpanded = ref(false)

const known = computed(() => cards.value.filter((c) => (c.cardType || 'KNOWLEDGE') !== 'QUESTION'))
const questions = computed(() => cards.value.filter((c) => c.cardType === 'QUESTION'))

const load = async () => {
  loading.value = true
  failed.value = false
  try {
    cards.value = await getCards({ subject, chapterId })
  } catch (e) {
    console.error('[chapter] 加载本章卡片失败：', e)
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)

const isOpen = (id) => allExpanded.value || expanded.value.has(id)

const toggle = (id) => {
  if (allExpanded.value) {
    // 处于全展开状态时点单张：退出全展开，并把除这张外的都收起来
    allExpanded.value = false
    expanded.value = new Set(cards.value.map((c) => c.id).filter((x) => x !== id))
    return
  }
  const next = new Set(expanded.value)
  next.has(id) ? next.delete(id) : next.add(id)
  expanded.value = next
}

const toggleAll = () => {
  allExpanded.value = !allExpanded.value
  expanded.value = new Set()
}

const back = () => router.back()
</script>

<template>
  <div class="page">
    <van-nav-bar class="detail-nav" :title="chapterLabel" left-arrow @click-left="back" />

    <van-loading v-if="loading" class="loading" size="20px">加载本章卡片...</van-loading>

    <div v-else-if="failed" class="card empty">
      <div class="empty-title">加载失败</div>
      <div class="muted">请返回重试，或检查后端是否正常。</div>
    </div>

    <template v-else>
      <div class="summary">
        <span class="muted">本章共 {{ cards.length }} 张卡片</span>
        <van-button v-if="cards.length" size="mini" plain type="primary" @click="toggleAll">
          {{ allExpanded ? '收起全部' : '展开全部' }}
        </van-button>
      </div>

      <div v-if="!cards.length" class="card empty">
        <div class="empty-title">该章暂无卡片</div>
        <div class="muted">这一章的知识点还没录入，先学别的章节吧。</div>
      </div>

      <template v-else>
        <div v-if="known.length" class="group-title">
          <span>知识点</span>
          <span class="muted">{{ known.length }}</span>
        </div>
        <div
          v-for="card in known"
          :key="card.id"
          class="card card-item"
          :class="{ open: isOpen(card.id) }"
          @click="toggle(card.id)"
        >
          <div class="card-q">
            <span class="idx">{{ card.sortOrder || '' }}</span>
            <span>{{ card.question }}</span>
          </div>
          <div v-if="isOpen(card.id)" class="card-a">{{ card.answer }}</div>
          <div v-else class="tap-tip muted">点一下看答案</div>
        </div>

        <div v-if="questions.length" class="group-title">
          <span>题目</span>
          <span class="muted">{{ questions.length }}</span>
        </div>
        <div
          v-for="card in questions"
          :key="card.id"
          class="card card-item"
          :class="{ open: isOpen(card.id) }"
          @click="toggle(card.id)"
        >
          <div class="card-q">
            <van-tag type="warning" plain size="small">题目</van-tag>
            <span>{{ card.question }}</span>
          </div>
          <div v-if="isOpen(card.id)" class="card-a">{{ card.answer }}</div>
          <div v-else class="tap-tip muted">点一下看答案</div>
        </div>
      </template>
    </template>
  </div>
</template>

<style scoped>
.loading { display: block; text-align: center; padding: 50px 0; }
/* 用 sticky 而不是 fixed：fixed 会按视口定宽，桌面预览时超出 480px 容器 */
.detail-nav { position: sticky; top: 0; z-index: 10; }
.summary { display: flex; align-items: center; justify-content: space-between; padding: 12px 16px 4px; font-size: 12px; }
.group-title {
  display: flex;
  justify-content: space-between;
  padding: 16px 16px 8px;
  font-size: 14px;
  font-weight: 500;
  color: #323233;
}
.group-title .muted { font-size: 12px; font-weight: 400; }
.card-item { padding: 13px 14px; margin: 0 12px 8px; touch-action: manipulation; }
.card-item.open { border-left: 3px solid #07c160; }
.card-q { display: flex; gap: 8px; font-size: 14px; line-height: 1.6; color: #323233; }
.idx { color: #969799; font-size: 12px; min-width: 16px; }
.card-a {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #ebedf0;
  font-size: 13px;
  line-height: 1.75;
  color: #646566;
  white-space: pre-wrap;
}
.tap-tip { font-size: 12px; margin-top: 6px; }
.empty { margin: 12px; padding: 22px 16px; }
.empty-title { font-size: 15px; color: #323233; margin-bottom: 8px; }
.empty .muted { font-size: 13px; line-height: 1.7; }
</style>
