<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="shell">
    <header class="topbar">
      <div class="brand">
        <span class="mark">KB</span>
        <div>
          <strong>AI 知识库</strong>
        </div>
      </div>
      <nav>
        <RouterLink to="/chat">对话</RouterLink>
      </nav>
    </header>
    <main>
      <RouterView />
    </main>
  </div>
</template>
