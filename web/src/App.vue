<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const isFullscreen = computed(() => !!route.meta.fullscreen)
</script>

<template>
  <div class="app-shell" :class="{ 'is-fullscreen': isFullscreen }">
    <div class="app-content">
      <router-view />
    </div>
    <van-tabbar v-if="!isFullscreen" :fixed="false" route>
      <van-tabbar-item to="/" icon="calendar-o">今日</van-tabbar-item>
      <van-tabbar-item to="/chapters" icon="apps-o">章节</van-tabbar-item>
      <van-tabbar-item to="/materials" icon="description">资料</van-tabbar-item>
      <van-tabbar-item to="/progress" icon="chart-trending-o">进度</van-tabbar-item>
      <van-tabbar-item to="/cards" icon="notes-o">卡片</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<style scoped>
.app-shell {
  display: flex;
  flex-direction: column;
  height: 100vh;
  height: 100dvh;
  max-width: 480px;
  margin: 0 auto;
  background: #f7f8fa;
}

.app-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

/* 全屏页（学习页）自己管滚动，外层不再滚动，避免双层滚动导致按钮点不到 */
.app-shell.is-fullscreen .app-content {
  overflow: hidden;
}
</style>
