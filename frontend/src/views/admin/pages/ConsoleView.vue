<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { consoleOverview } from '../../../api/system'
import type { ConsoleDay, ConsoleOverview } from '../../../api/types'
import { profile } from '../../../auth/session'
import { errorText, formatSize } from '../../../lib/text'

interface ChartPoint {
  key: string
  label: string
  text: string
  title: string
  value: number
  ratio: number
  loaded: boolean
}

const name = computed(() => profile.value?.nickName || profile.value?.userName || '管理员')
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
const sessionBars = computed(() => chartPoints(overview.value?.recentDays, 'sessions', '个会话'))
const tokenBars = computed(() => chartPoints(overview.value?.recentDays, 'tokens', 'token'))
const sessionSummary = computed(() => chartSummary('近 7 日会话', sessionBars.value))
const tokenSummary = computed(() => chartSummary('近 7 日 Token', tokenBars.value))

function formatCount(value: string | number) {
  return new Intl.NumberFormat('zh-CN').format(Number(value))
}

function chartPoints(days: ConsoleDay[] | undefined, key: 'sessions' | 'tokens', unit: string): ChartPoint[] {
  const loaded = Boolean(days && days.length > 0)
  const rows = loaded && days ? days : emptyWeek()
  const values = rows.map((row) => {
    const count = Number(row[key])
    return Number.isFinite(count) ? count : 0
  })
  const max = Math.max(...values, 0)
  return rows.map((row, index) => {
    const value = values[index]
    const spoken = daySpoken(row.day)
    return {
      key: `${row.day}-${key}`,
      label: dayLabel(row.day),
      text: loaded ? formatCount(value) : '—',
      title: loaded ? `${spoken} ${formatCount(value)} ${unit}` : spoken,
      value,
      ratio: loaded && max > 0 ? value / max : 0,
      loaded,
    }
  })
}

function chartSummary(title: string, points: ChartPoint[]) {
  if (!overview.value) {
    return `${title}，正在读取`
  }
  return `${title}。${points.map((point) => point.title).join('，')}`
}

function emptyWeek(): ConsoleDay[] {
  const end = now.value
  const days: ConsoleDay[] = []
  for (let offset = 6; offset >= 0; offset -= 1) {
    const date = new Date(end.getFullYear(), end.getMonth(), end.getDate() - offset)
    days.push({ day: isoDay(date), sessions: '0', tokens: '0' })
  }
  return days
}

function isoDay(date: Date) {
  const pad = (part: number) => String(part).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function dayParts(value: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(value)
  if (!match) {
    return null
  }
  return { month: Number(match[2]), date: Number(match[3]) }
}

function dayLabel(value: string) {
  const parts = dayParts(value)
  return parts ? `${parts.month}/${parts.date}` : value
}

function daySpoken(value: string) {
  const parts = dayParts(value)
  return parts ? `${parts.month}月${parts.date}日` : value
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
      <div class="console-charts">
        <figure class="console-chart" :aria-label="sessionSummary">
          <figcaption>
            <h2>近 7 日会话</h2>
            <p>按当天有过往来</p>
          </figcaption>
          <ol class="console-bars">
            <li v-for="point in sessionBars" :key="point.key">
              <span class="console-bar-slot">
                <span v-if="point.loaded && point.value > 0" class="console-bar-value">{{ point.text }}</span>
                <span
                  class="console-bar"
                  :class="{ empty: point.loaded && point.value === 0 }"
                  :style="{ '--h': point.ratio }"
                  :title="point.title"
                ></span>
              </span>
              <span class="console-tick">{{ point.label }}</span>
            </li>
          </ol>
        </figure>
        <figure class="console-chart tokens" :aria-label="tokenSummary">
          <figcaption>
            <h2>近 7 日 Token</h2>
            <p>当天提问实际消耗</p>
          </figcaption>
          <ol class="console-bars">
            <li v-for="point in tokenBars" :key="point.key">
              <span class="console-bar-slot">
                <span v-if="point.loaded && point.value > 0" class="console-bar-value">{{ point.text }}</span>
                <span
                  class="console-bar"
                  :class="{ empty: point.loaded && point.value === 0 }"
                  :style="{ '--h': point.ratio }"
                  :title="point.title"
                ></span>
              </span>
              <span class="console-tick">{{ point.label }}</span>
            </li>
          </ol>
        </figure>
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
  </section>
</template>
