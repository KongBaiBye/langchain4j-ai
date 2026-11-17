<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { consoleOverview } from '../../../api/system'
import type { ConsoleOverview, MenuNode } from '../../../api/types'
import { menus, profile } from '../../../auth/session'
import { errorText, formatSize } from '../../../lib/text'

const route = useRoute()
const name = computed(() => profile.value?.nickName || profile.value?.userName || '管理员')
const entries = computed(() => pages(menus.value).filter((item) => route.path !== `/admin/${item.path}`))
const overview = ref<ConsoleOverview>()
const loading = ref(false)
const loadError = ref('')
const now = ref(new Date())
const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

let offset = 0
let timer = 0

const dateText = computed(() => {
  const date = now.value
  return `${date.getMonth() + 1}月${date.getDate()}日 ${weekdays[date.getDay()]}`
})
const timeText = computed(() => {
  const date = now.value
  const pad = (part: number) => String(part).padStart(2, '0')
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
})
const dateTimeAttr = computed(() => {
  const date = now.value
  const pad = (part: number) => String(part).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${timeText.value}`
})
const sessionNote = computed(() => {
  if (!overview.value) {
    return '今天有过往来的会话'
  }
  const total = Number(overview.value.sessionCount)
  if (!Number.isFinite(total) || total <= 0) {
    return '还没有会话'
  }
  return `累计 ${formatCount(total)} 个，今天有过往来`
})
const fileNote = computed(() => (overview.value ? formatSize(overview.value.fileBytes) : '—'))

function pages(nodes: MenuNode[]): MenuNode[] {
  return nodes.flatMap((node) => {
    if (node.menuType === 'C' && node.path) {
      return [node]
    }
    return pages(node.children ?? [])
  })
}

function formatCount(value: string | number) {
  return new Intl.NumberFormat('zh-CN').format(Number(value))
}

function figure(value: string | number | undefined) {
  if (value == null || value === '') {
    return '—'
  }
  const count = Number(value)
  return Number.isFinite(count) ? formatCount(count) : '—'
}

function tick() {
  now.value = new Date(Date.now() + offset)
}

function applyServerTime(value: string) {
  const parsed = new Date(value)
  offset = Number.isNaN(parsed.getTime()) ? 0 : parsed.getTime() - Date.now()
  tick()
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await consoleOverview()
    overview.value = data
    applyServerTime(data.serverTime)
  } catch (exception) {
    loadError.value = errorText(exception, '概览没有读出来')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  tick()
  timer = window.setInterval(tick, 1000)
  void load()
})

onUnmounted(() => {
  window.clearInterval(timer)
})
</script>

<template>
  <section class="console-home">
    <header class="console-head">
      <div>
        <h1>{{ name }}</h1>
        <p>{{ dateText }}</p>
      </div>
      <div class="console-now">
        <time class="console-clock" :datetime="dateTimeAttr">{{ timeText }}</time>
        <button type="button" class="console-refresh" :disabled="loading" @click="load">
          {{ loading ? '正在读取' : '刷新数字' }}
        </button>
      </div>
    </header>

    <p v-if="loadError" class="console-error">{{ loadError }}</p>

    <div class="console-board" :aria-busy="loading">
      <div class="console-primary">
        <article>
          <strong class="console-figure">{{ figure(overview?.chunkCount) }}</strong>
          <h2>切片</h2>
          <p>知识库里现在的文本块</p>
        </article>
        <article>
          <strong class="console-figure">{{ figure(overview?.todaySessionCount) }}</strong>
          <h2>今日会话</h2>
          <p>{{ sessionNote }}</p>
        </article>
        <article>
          <strong class="console-figure">{{ figure(overview?.tokenCount) }}</strong>
          <h2>Token</h2>
          <p>从现在起，每次提问实际消耗的 token</p>
        </article>
      </div>
      <dl class="console-secondary">
        <div>
          <dt>文档</dt>
          <dd>{{ figure(overview?.documentCount) }}</dd>
        </div>
        <div>
          <dt>文件</dt>
          <dd>{{ figure(overview?.fileCount) }}</dd>
          <p>{{ fileNote }}</p>
        </div>
        <div>
          <dt>用户</dt>
          <dd>{{ figure(overview?.userCount) }}</dd>
        </div>
        <div>
          <dt>提问</dt>
          <dd>{{ figure(overview?.questionCount) }}</dd>
        </div>
      </dl>
    </div>

    <p v-if="entries.length === 0">当前账号还没有可打开的菜单。</p>
    <template v-else>
      <p>选择要处理的内容。</p>
      <ul class="console-links">
        <li v-for="item in entries" :key="item.menuId">
          <RouterLink :to="`/admin/${item.path}`">{{ item.menuName }}</RouterLink>
        </li>
      </ul>
    </template>
  </section>
</template>
