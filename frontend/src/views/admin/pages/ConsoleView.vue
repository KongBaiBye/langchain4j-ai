<script setup lang="ts">
import { computed } from 'vue'
import { profile } from '../../../auth/session'

const name = computed(() => profile.value?.nickName || '管理员')
</script>

<template>
  <el-card shadow="never">
    <div class="console-hero">
      <h1>{{ name }}，欢迎回来</h1>
      <p>左侧菜单来自后台配置。</p>
    </div>
  </el-card>
</template>
