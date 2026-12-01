<script setup>
import { ref, onMounted, computed } from 'vue'
import { SUBJECTS, getSubject, getMaterialsManifest } from '../api'

const base = import.meta.env.BASE_URL
const manifest = ref(null)
const loading = ref(true)
const failed = ref(false)
const active = ref(getSubject())

// 六科 + 大纲与综合，顺序与学习页一致；大纲放最后
const tabs = computed(() => [
  ...SUBJECTS.map((s) => ({ code: s.value, name: s.short })),
  { code: 'OUTLINE', name: '大纲' },
])

const current = computed(() => {
  const list = manifest.value?.subjects || []
  return list.find((s) => s.code === active.value) || { code: active.value, name: '', groups: [] }
})

const fileCount = computed(() =>
  (manifest.value?.subjects || []).reduce((sum, s) => sum + s.groups.reduce((n, g) => n + g.files.length, 0), 0)
)

const iconOf = (type) => ({ pdf: 'description', doc: 'notes-o', png: 'photo-o', jpg: 'photo-o', jpeg: 'photo-o', xlsx: 'bar-chart-o' }[type] || 'description')

const sizeText = (n) => {
  if (!n) return ''
  return n >= 1024 * 1024 ? (n / 1024 / 1024).toFixed(1) + ' MB' : Math.round(n / 1024) + ' KB'
}

const openFile = (file) => {
  // 中文文件名必须逐段编码，整体 encodeURI 会把路径分隔符也编码掉
  const path = file.path.split('/').map(encodeURIComponent).join('/')
  window.open(base + 'materials/' + path, '_blank')
}

const load = async () => {
  loading.value = true
  failed.value = false
  try {
    manifest.value = await getMaterialsManifest()
  } catch (e) {
    // 静默失败会让人误以为"资料没上传"，控制台留一条线索
    console.error('[materials] manifest 加载失败：', e)
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <div class="page">
    <div class="mat-tabs">
      <button
        v-for="t in tabs"
        :key="t.code"
        class="mat-tab"
        :class="{ active: active === t.code }"
        @click="active = t.code"
      >
        {{ t.name }}
      </button>
    </div>

    <van-loading v-if="loading" class="loading" size="22px">读取资料清单...</van-loading>

    <div v-else-if="failed" class="card empty">
      <div class="empty-title">还没上传资料</div>
      <div class="muted">
        服务器上缺少 <code>materials/manifest.json</code>。把资料包解压到
        <code>web/study/daily/materials/</code> 后刷新本页即可。
      </div>
    </div>

    <template v-else>
      <div class="summary muted">
        共 {{ fileCount }} 个文件 · 生成于 {{ manifest.generated }}
      </div>

      <template v-if="current.groups.length">
        <div v-for="group in current.groups" :key="group.name" class="group">
          <div class="group-title">
            <span>{{ group.name }}</span>
            <span class="muted">{{ group.files.length }}</span>
          </div>
          <div
            v-for="file in group.files"
            :key="file.path"
            class="card file-row"
            @click="openFile(file)"
          >
            <van-icon :name="iconOf(file.type)" size="20" color="#1989fa" />
            <div class="file-main">
              <div class="file-name">{{ file.name }}</div>
              <div class="muted file-meta">{{ file.type.toUpperCase() }} · {{ sizeText(file.size) }}</div>
            </div>
            <van-icon name="arrow" color="#c8c9cc" />
          </div>
        </div>
      </template>

      <div v-else class="card empty">
        <div class="empty-title">该科目暂无资料</div>
        <div class="muted">408 四门与大纲已就位；数学一、政治的讲义还没整理，后面补上会出现在这里。</div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.mat-tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 12px 12px 4px;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: none;
}
.mat-tabs::-webkit-scrollbar { display: none; }
.mat-tab {
  flex: 0 0 auto;
  border: 1px solid #ebedf0;
  background: #fff;
  color: #646566;
  font-size: 13px;
  padding: 7px 14px;
  border-radius: 999px;
  touch-action: manipulation;
}
.mat-tab.active {
  background: #07c160;
  border-color: #07c160;
  color: #fff;
  font-weight: 500;
}
.loading { display: block; text-align: center; padding: 60px 0; }
.summary { font-size: 12px; padding: 8px 14px 0; }
.group { margin-top: 16px; }
.group-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 14px 8px;
  font-size: 14px;
  font-weight: 500;
  color: #323233;
}
.file-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  margin-bottom: 8px;
}
.file-main { flex: 1; min-width: 0; }
.file-name {
  font-size: 14px;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-meta { font-size: 11px; margin-top: 2px; }
.empty { padding: 22px 16px; }
.empty-title { font-size: 15px; color: #323233; margin-bottom: 8px; }
.empty .muted { font-size: 13px; line-height: 1.7; }
</style>
