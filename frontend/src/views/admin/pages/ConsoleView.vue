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

interface TokenLinePoint extends ChartPoint {
  x: number
  y: number
}

interface DonutSegment {
  key: string
  label: string
  value: number
  ratio: number
  percent: string
  color: string
  dasharray: string
  dashoffset: number
}

type TokenPeriodKey = 'day' | 'week' | 'month' | 'total'

const PLOT_LEFT = 58
const PLOT_RIGHT = 660
const PLOT_TOP = 34
const PLOT_BOTTOM = 180
const DONUT_CIRCUMFERENCE = 2 * Math.PI * 52
const TYPE_COLORS = ['#5b55e7', '#16a3b6', '#e9a23b', '#e66f8d', '#58a67c', '#98a2b3']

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
  const total = numberValue(overview.value.sessionCount)
  if (total <= 0) {
    return '还没有会话'
  }
  return `累计 ${formatCount(total)} 个，按最后往来统计`
})
const averageChunks = computed(() => {
  const documents = numberValue(overview.value?.documentCount)
  if (!overview.value || documents <= 0) {
    return '—'
  }
  return (numberValue(overview.value.chunkCount) / documents).toFixed(1)
})
const sessionBars = computed(() => chartPoints(overview.value?.recentDays, 'sessions', '个会话'))
const followUpBars = computed(() => chartPoints(overview.value?.recentDays, 'followUps', '条待人工'))
const tokenBars = computed(() => chartPoints(overview.value?.recentDays, 'tokens', 'token'))
const sessionSummary = computed(() => chartSummary('近 7 日会话', sessionBars.value))
const followUpSummary = computed(() => chartSummary('近 7 日待人工', followUpBars.value))
const tokenSummary = computed(() => chartSummary('近 7 日 Token', tokenBars.value))
const sessionWeekTotal = computed(() => sumPoints(sessionBars.value))
const followUpWeekTotal = computed(() => sumPoints(followUpBars.value))
const tokenWeekTotal = computed(() => sumPoints(tokenBars.value))
const followUpNote = computed(() => {
  if (!overview.value) {
    return '知识库答不上来时登记的人工跟进'
  }
  return `今日未解决 ${formatCount(overview.value.todayFollowUpCount ?? 0)} · 仅统计未解决`
})
const tokenWeekAverage = computed(() => Math.round(tokenWeekTotal.value / 7))
const tokenMax = computed(() => niceCeiling(Math.max(...tokenBars.value.map((point) => point.value), 0)))
const tokenLinePoints = computed<TokenLinePoint[]>(() => {
  const points = tokenBars.value
  const step = points.length > 1 ? (PLOT_RIGHT - PLOT_LEFT) / (points.length - 1) : 0
  return points.map((point, index) => ({
    ...point,
    x: PLOT_LEFT + step * index,
    y: PLOT_BOTTOM - (point.value / tokenMax.value) * (PLOT_BOTTOM - PLOT_TOP),
  }))
})
const tokenLinePath = computed(() => tokenLinePoints.value.map((point, index) => `${index === 0 ? 'M' : 'L'} ${point.x} ${point.y}`).join(' '))
const tokenAreaPath = computed(() => {
  const points = tokenLinePoints.value
  if (points.length === 0) {
    return ''
  }
  return `${tokenLinePath.value} L ${points[points.length - 1].x} ${PLOT_BOTTOM} L ${points[0].x} ${PLOT_BOTTOM} Z`
})
const tokenAxis = computed(() => [1, 0.75, 0.5, 0.25, 0].map((ratio) => ({
  y: PLOT_BOTTOM - ratio * (PLOT_BOTTOM - PLOT_TOP),
  label: formatCompact(tokenMax.value * ratio),
})))
const hasTokenValues = computed(() => tokenBars.value.some((point) => point.value > 0))
const tokenSegments = computed(() => {
  const counts = tokenCounts(
    overview.value?.inputTokenCount,
    overview.value?.outputTokenCount,
    overview.value?.cacheHitTokenCount,
  )
  return donutSegments([
    { key: 'input', label: '输入 Token', value: counts.input - counts.cache, color: '#5b55e7' },
    { key: 'output', label: '输出 Token', value: counts.output, color: '#16a3b6' },
    { key: 'cache', label: '缓存命中', value: counts.cache, color: '#e9a23b' },
  ])
})
const tokenPeriods = computed<Array<{ key: TokenPeriodKey; label: string }>>(() => [
  { key: 'day', label: '今日' },
  { key: 'week', label: '本周' },
  { key: 'month', label: '本月' },
  { key: 'total', label: '总数' },
])
const activeTokenPeriod = ref<TokenPeriodKey>('total')
const activeTokenFigure = computed(() => {
  const data = overview.value
  if (activeTokenPeriod.value === 'day') {
    return figure(data?.todayTokenCount)
  }
  if (activeTokenPeriod.value === 'week') {
    return figure(data?.weekTokenCount)
  }
  if (activeTokenPeriod.value === 'month') {
    return figure(data?.monthTokenCount)
  }
  return figure(data?.tokenCount)
})
const activeTokenParts = computed(() => {
  const data = overview.value
  if (!data) {
    return tokenCounts()
  }
  if (activeTokenPeriod.value === 'day') {
    return tokenCounts(data.todayInputTokenCount, data.todayOutputTokenCount, data.todayCacheHitTokenCount)
  }
  if (activeTokenPeriod.value === 'week') {
    return tokenCounts(data.weekInputTokenCount, data.weekOutputTokenCount, data.weekCacheHitTokenCount)
  }
  if (activeTokenPeriod.value === 'month') {
    return tokenCounts(data.monthInputTokenCount, data.monthOutputTokenCount, data.monthCacheHitTokenCount)
  }
  return tokenCounts(data.inputTokenCount, data.outputTokenCount, data.cacheHitTokenCount)
})
const activeTokenNote = computed(() => {
  if (!overview.value) {
    return '已记录的模型实际用量'
  }
  const parts = activeTokenParts.value
  return `输入 ${formatCount(parts.input)} · 输出 ${formatCount(parts.output)} · 缓存命中 ${formatCount(parts.cache)}`
})
function selectTokenPeriod(period: TokenPeriodKey) {
  activeTokenPeriod.value = period
}
const documentTypeSegments = computed(() => {
  const rows = (overview.value?.documentTypes ?? []).map((item, index) => ({
    key: item.type,
    label: item.type,
    value: numberValue(item.count),
    color: TYPE_COLORS[index % TYPE_COLORS.length],
  }))
  const visible = rows.slice(0, 5)
  const rest = rows.slice(5)
  if (rest.length > 0) {
    visible.push({
      key: 'other-types',
      label: '其他类型',
      value: rest.reduce((total, item) => total + item.value, 0),
      color: TYPE_COLORS[5],
    })
  }
  return donutSegments(visible)
})
const documentTypeTotal = computed(() => documentTypeSegments.value.reduce((total, item) => total + item.value, 0))
const documentRows = computed(() => {
  const rows = (overview.value?.documents ?? []).map((document) => ({
    ...document,
    count: numberValue(document.chunkCount),
    sizeText: formatSize(document.fileSize),
  }))
  const max = Math.max(...rows.map((document) => document.count), 0)
  return rows.map((document) => ({ ...document, ratio: max > 0 ? document.count / max : 0 }))
})

function tokenCounts(inputValue?: string | number | null, outputValue?: string | number | null, cacheValue?: string | number | null) {
  const input = numberValue(inputValue)
  return {
    input,
    output: numberValue(outputValue),
    cache: Math.min(numberValue(cacheValue), input),
  }
}

function numberValue(value: string | number | null | undefined) {
  const count = Number(value ?? 0)
  return Number.isFinite(count) ? Math.max(count, 0) : 0
}

function formatCount(value: string | number) {
  return new Intl.NumberFormat('zh-CN').format(numberValue(value))
}

function formatCompact(value: number) {
  return new Intl.NumberFormat('zh-CN', { notation: 'compact', maximumFractionDigits: 1 }).format(numberValue(value))
}

function formatPercent(ratio: number) {
  if (ratio > 0 && ratio < 0.01) {
    return '<1%'
  }
  return `${Math.round(ratio * 100)}%`
}

function chartPoints(days: ConsoleDay[] | undefined, key: 'sessions' | 'tokens' | 'followUps', unit: string): ChartPoint[] {
  const loaded = Boolean(days && days.length > 0)
  const rows = loaded && days ? days : emptyWeek()
  const values = rows.map((row) => numberValue(row[key]))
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

function sumPoints(points: ChartPoint[]) {
  return points.reduce((total, point) => total + point.value, 0)
}

function niceCeiling(value: number) {
  if (value <= 0) {
    return 4
  }
  const magnitude = 10 ** Math.floor(Math.log10(value))
  const normalized = value / magnitude
  const step = normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10
  return step * magnitude
}

function donutSegments(items: Array<{ key: string; label: string; value: number; color: string }>): DonutSegment[] {
  const total = items.reduce((sum, item) => sum + item.value, 0)
  let offset = 0
  return items.map((item) => {
    const ratio = total > 0 ? item.value / total : 0
    const gap = ratio > 0 ? Math.min(3, ratio * DONUT_CIRCUMFERENCE * 0.2) : 0
    const length = Math.max(ratio * DONUT_CIRCUMFERENCE - gap, 0)
    const segment = {
      ...item,
      ratio,
      percent: formatPercent(ratio),
      dasharray: `${length} ${DONUT_CIRCUMFERENCE - length}`,
      dashoffset: -offset,
    }
    offset += ratio * DONUT_CIRCUMFERENCE
    return segment
  })
}

function emptyWeek(): ConsoleDay[] {
  const end = now.value
  const days: ConsoleDay[] = []
  for (let offset = 6; offset >= 0; offset -= 1) {
    const date = new Date(end.getFullYear(), end.getMonth(), end.getDate() - offset)
    days.push({ day: isoDay(date), sessions: '0', tokens: '0', followUps: '0' })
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
  return formatCount(value)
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
      <div class="console-heading">
        <span class="console-kicker">控制台概览</span>
        <h1>{{ name }}</h1>
        <p>{{ dateText }} · 汇总知识库与会话使用情况</p>
      </div>
      <div class="console-now">
        <div class="console-time">
          <span>服务器时间</span>
          <time class="console-clock" :datetime="dateTimeAttr">{{ timeText }}</time>
        </div>
        <button type="button" class="console-refresh" :disabled="loading" @click="load">
          <svg class="console-refresh-icon" :class="{ spinning: loading }" viewBox="0 0 20 20" aria-hidden="true">
            <path d="M16.2 7.2A6.5 6.5 0 1 0 16 13M16.2 3.8v3.6h-3.6" />
          </svg>
          {{ loading ? '正在刷新' : '刷新数据' }}
        </button>
      </div>
    </header>

    <p v-if="loadError" class="console-error" role="alert">{{ loadError }}</p>

    <div class="console-board" :aria-busy="loading">
      <div class="console-primary">
        <article class="metric-card tone-violet">
          <div class="metric-top">
            <h2>切片</h2>
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24"><path d="m12 3 8 4-8 4-8-4 8-4Zm-8 9 8 4 8-4M4 16l8 4 8-4" /></svg>
            </span>
          </div>
          <strong class="console-figure">{{ figure(overview?.chunkCount) }}</strong>
          <p>当前文本块 · 平均每篇 {{ averageChunks }} 个</p>
        </article>
        <article class="metric-card tone-cyan">
          <div class="metric-top">
            <h2>今日会话</h2>
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24"><path d="M20 15a3 3 0 0 1-3 3H9l-5 3v-6a3 3 0 0 1-1-2V7a3 3 0 0 1 3-3h11a3 3 0 0 1 3 3v8Z" /></svg>
            </span>
          </div>
          <strong class="console-figure">{{ figure(overview?.todaySessionCount) }}</strong>
          <p>{{ sessionNote }}</p>
        </article>
        <article class="metric-card tone-rose">
          <div class="metric-top">
            <h2>待人工</h2>
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24"><path d="M8 7h8M8 12h5M5 4h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-5l-4 3v-3H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z" /></svg>
            </span>
          </div>
          <strong class="console-figure">{{ figure(overview?.followUpCount) }}</strong>
          <p>{{ followUpNote }}</p>
        </article>
        <article class="metric-card token-card tone-amber">
          <div class="metric-top">
            <h2>Token</h2>
            <span class="metric-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24"><path d="m13 2-8 12h6l-1 8 9-13h-6V2Z" /></svg>
            </span>
          </div>
          <strong class="console-figure" aria-live="polite">{{ activeTokenFigure }}</strong>
          <p>{{ activeTokenNote }}</p>
          <div class="token-periods" role="group" aria-label="Token 统计周期">
            <button
              v-for="period in tokenPeriods"
              :key="period.key"
              type="button"
              class="token-period"
              :class="{ active: activeTokenPeriod === period.key }"
              :aria-pressed="activeTokenPeriod === period.key"
              @click="selectTokenPeriod(period.key)"
            >
              {{ period.label }}
            </button>
          </div>
        </article>
      </div>

      <div class="console-charts">
        <figure class="console-chart" :aria-label="sessionSummary">
          <figcaption class="console-chart-head">
            <div>
              <h2>近 7 日会话</h2>
              <p>按会话最后往来日期统计</p>
            </div>
            <span class="console-chart-summary"><strong>{{ formatCount(sessionWeekTotal) }}</strong>7 日合计</span>
          </figcaption>
          <ol class="console-bars">
            <li v-for="point in sessionBars" :key="point.key" :title="point.title">
              <span class="console-bar-slot">
                <span v-if="point.loaded && point.value > 0" class="console-bar-value">{{ point.text }}</span>
                <span class="console-bar" :class="{ empty: point.loaded && point.value === 0 }" :style="{ '--h': point.ratio }"></span>
              </span>
              <span class="console-tick">{{ point.label }}</span>
            </li>
          </ol>
        </figure>

        <figure class="console-chart followups" :aria-label="followUpSummary">
          <figcaption class="console-chart-head">
            <div>
              <h2>近 7 日待人工</h2>
              <p>按登记日期统计未解决的人工跟进</p>
            </div>
            <span class="console-chart-summary"><strong>{{ formatCount(followUpWeekTotal) }}</strong>7 日合计</span>
          </figcaption>
          <ol class="console-bars followup-bars">
            <li v-for="point in followUpBars" :key="point.key" :title="point.title">
              <span class="console-bar-slot">
                <span v-if="point.loaded && point.value > 0" class="console-bar-value">{{ point.text }}</span>
                <span class="console-bar" :class="{ empty: point.loaded && point.value === 0 }" :style="{ '--h': point.ratio }"></span>
              </span>
              <span class="console-tick">{{ point.label }}</span>
            </li>
          </ol>
        </figure>

        <figure class="console-chart tokens" :aria-label="tokenSummary">
          <figcaption class="console-chart-head">
            <div>
              <h2>近 7 日 Token</h2>
              <p>日均 {{ formatCount(tokenWeekAverage) }} · 按记录日期合计</p>
            </div>
            <span class="console-chart-summary"><strong>{{ formatCount(tokenWeekTotal) }}</strong>7 日合计</span>
          </figcaption>
          <div class="token-chart-wrap">
            <svg class="token-line-chart" viewBox="0 0 680 220" role="img" aria-label="近 7 日 Token 折线趋势图">
              <defs>
                <linearGradient id="token-area-gradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#5b55e7" stop-opacity="0.22" />
                  <stop offset="100%" stop-color="#5b55e7" stop-opacity="0.01" />
                </linearGradient>
              </defs>
              <g v-for="tick in tokenAxis" :key="tick.y" class="token-axis-row">
                <line :x1="PLOT_LEFT" :x2="PLOT_RIGHT" :y1="tick.y" :y2="tick.y" />
                <text :x="PLOT_LEFT - 12" :y="tick.y + 4" text-anchor="end">{{ tick.label }}</text>
              </g>
              <path v-if="tokenAreaPath && hasTokenValues" class="token-area" :d="tokenAreaPath" />
              <path v-if="tokenLinePath" class="token-line" :class="{ empty: !hasTokenValues }" :d="tokenLinePath" />
              <g v-for="point in tokenLinePoints" :key="point.key" class="token-point">
                <circle :cx="point.x" :cy="point.y" r="9" class="token-point-hit" />
                <circle :cx="point.x" :cy="point.y" :r="point.value > 0 ? 4 : 3" class="token-point-dot" />
                <text v-if="point.value > 0" class="token-point-value" :x="point.x" :y="point.y - 12" text-anchor="middle">{{ point.text }}</text>
                <title>{{ point.title }}</title>
              </g>
              <text v-if="overview && !hasTokenValues" class="token-empty-label" x="359" y="105" text-anchor="middle">暂无用量记录</text>
              <g v-for="point in tokenLinePoints" :key="`${point.key}-label`">
                <text class="token-x-label" :x="point.x" y="208" text-anchor="middle">{{ point.label }}</text>
              </g>
            </svg>
          </div>
        </figure>
      </div>

      <div class="console-insights">
        <figure class="console-chart composition-chart" aria-label="Token 输入输出构成">
          <figcaption class="console-chart-head">
            <div>
              <h2>Token 构成</h2>
              <p>缓存命中从输入中拆出，三项合计为总 Token</p>
            </div>
          </figcaption>
          <div class="donut-layout">
            <div class="donut-visual">
              <svg viewBox="0 0 140 140" role="img" aria-label="Token 构成环形图">
                <circle class="donut-track" cx="70" cy="70" r="52" />
                <circle
                  v-for="segment in tokenSegments"
                  v-show="segment.value > 0"
                  :key="segment.key"
                  class="donut-segment"
                  cx="70"
                  cy="70"
                  r="52"
                  :stroke="segment.color"
                  :stroke-dasharray="segment.dasharray"
                  :stroke-dashoffset="segment.dashoffset"
                >
                  <title>{{ segment.label }} {{ formatCount(segment.value) }}，{{ segment.percent }}</title>
                </circle>
                <text class="donut-value" x="70" y="68" text-anchor="middle">{{ formatCompact(numberValue(overview?.tokenCount)) }}</text>
                <text class="donut-label" x="70" y="87" text-anchor="middle">总 Token</text>
              </svg>
            </div>
            <ul class="chart-legend-list">
              <li v-for="segment in tokenSegments" :key="segment.key">
                <span class="legend-dot" :style="{ background: segment.color }"></span>
                <span class="legend-label">{{ segment.label }}</span>
                <strong>{{ segment.percent }}</strong>
                <span class="legend-value">{{ formatCount(segment.value) }}</span>
              </li>
            </ul>
          </div>
        </figure>

        <figure class="console-chart type-chart" aria-label="知识库文档类型分布">
          <figcaption class="console-chart-head">
            <div>
              <h2>文档类型分布</h2>
              <p>按当前知识库文档后缀统计</p>
            </div>
            <span class="console-chart-summary"><strong>{{ formatCount(documentTypeTotal) }}</strong>篇文档</span>
          </figcaption>
          <div v-if="documentTypeTotal > 0" class="type-chart-body">
            <div class="type-stack" role="img" aria-label="文档类型占比条">
              <span
                v-for="segment in documentTypeSegments"
                :key="segment.key"
                :style="{ width: `${segment.ratio * 100}%`, background: segment.color }"
                :title="`${segment.label} ${formatCount(segment.value)} 篇，${segment.percent}`"
              ></span>
            </div>
            <ul class="chart-legend-list type-legend">
              <li v-for="segment in documentTypeSegments" :key="segment.key">
                <span class="legend-dot" :style="{ background: segment.color }"></span>
                <span class="legend-label">{{ segment.label }}</span>
                <strong>{{ segment.percent }}</strong>
                <span class="legend-value">{{ formatCount(segment.value) }} 篇</span>
              </li>
            </ul>
          </div>
          <p v-else class="console-empty">{{ overview ? '暂无文档类型数据' : '正在读取文档类型' }}</p>
        </figure>

        <figure class="console-chart ranking-chart" aria-label="文档切片量对比">
          <figcaption class="console-chart-head">
            <div>
              <h2>文档切片量对比</h2>
              <p>当前知识库中切片量最多的 6 篇文档</p>
            </div>
            <span class="console-badge">TOP 6</span>
          </figcaption>
          <ol v-if="documentRows.length > 0" class="document-ranking">
            <li v-for="(document, index) in documentRows" :key="`${document.originalName}-${index}`" :title="`${document.originalName}：${formatCount(document.count)} 个切片`">
              <span class="document-rank">{{ String(index + 1).padStart(2, '0') }}</span>
              <div class="document-copy">
                <strong>{{ document.originalName }}</strong>
                <span>{{ document.fileSuffix }} · {{ document.sizeText }}</span>
              </div>
              <div class="document-bar-track" aria-hidden="true">
                <span :style="{ width: `${document.ratio * 100}%` }"></span>
              </div>
              <strong class="document-value">{{ formatCount(document.count) }}</strong>
            </li>
          </ol>
          <p v-else class="console-empty">{{ overview ? '暂无可对比的文档' : '正在读取文档数据' }}</p>
        </figure>
      </div>
    </div>
  </section>
</template>
