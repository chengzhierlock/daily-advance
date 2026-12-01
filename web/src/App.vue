<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const showTabbar = computed(() => !route.meta.fullscreen)
</script>

<template>
  <div class="app-shell">
    <div class="app-content">
      <router-view />
    </div>
    <van-tabbar v-if="showTabbar" :fixed="false" route>
      <van-tabbar-item to="/" icon="calendar-o">今日</van-tabbar-item>
      <van-tabbar-item to="/chapters" icon="apps-o">章节</van-tabbar-item>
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
  max-width: 480px;
  margin: 0 auto;
  background: #f7f8fa;
}

.app-content {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}
</style>
