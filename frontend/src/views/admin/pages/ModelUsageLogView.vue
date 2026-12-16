<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listModelUsageLogs } from '../../../api/system'
import type { ModelUsageLogItem } from '../../../api/types'
import { errorText, formatDateTime } from '../../../lib/text'

const rows = ref<ModelUsageLogItem[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

const query = reactive({
  modelName: '',
  stream: '' as '' | 'true' | 'false',
})

async function load() {
  loading.value = true
  try {
    const result = await listModelUsageLogs(page.value, size.value, {
      modelName: query.modelName.trim() || undefined,
      stream: query.stream === '' ? undefined : query.stream === 'true',
    })
    rows.value = result.records
    total.value = result.total
  } catch (exception) {
    ElMessage.error(errorText(exception, '加载失败'))
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  void load()
}

function reset() {
  query.modelName = ''
  query.stream = ''
  page.value = 1
  void load()
}

function changePage(value: number) {
  page.value = value
  void load()
}

function changeSize(value: number) {
  size.value = value
  page.value = 1
  void load()
}

function formatMs(ms: number | null | undefined): string {
  if (ms == null) {
    return '-'
  }
  if (ms < 1000) {
    return `${ms} ms`
  }
  return `${(ms / 1000).toFixed(1)} s`
}

function formatSpeed(row: ModelUsageLogItem): string {
  if (row.tokensPerSecond == null) {
    return ''
  }
  return `${row.tokensPerSecond.toFixed(1)} t/s`
}

onMounted(() => {
  void load()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>模型使用日志</h1>
      <div>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <el-form class="query-bar" :inline="true" @submit.prevent="search">
      <el-form-item label="模型">
        <el-input v-model="query.modelName" clearable placeholder="模型名称" @keyup.enter="search" />
      </el-form-item>
      <el-form-item label="流式">
        <el-select v-model="query.stream" clearable placeholder="全部" style="width: 120px">
          <el-option label="流式" value="true" />
          <el-option label="非流式" value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="usageId" empty-text="暂无使用记录" max-height="calc(100vh - 420px)">
      <el-table-column label="时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column prop="modelName" label="模型" min-width="160" show-overflow-tooltip />
      <el-table-column label="流" width="120">
        <template #default="{ row }">
          <div v-if="row.stream">
            <el-tag size="small" type="success">流</el-tag>
            <div v-if="formatSpeed(row)" class="sub">{{ formatSpeed(row) }}</div>
          </div>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column label="Token" width="140">
        <template #default="{ row }">
          <div>{{ row.inputTokens }} / {{ row.outputTokens }}</div>
          <!-- 缓存命中占输入的比例，没有命中时显示 0 -->
          <div class="sub">缓存 {{ row.cacheHitTokens }}<template v-if="row.inputTokens > 0"> ({{ ((row.cacheHitTokens / row.inputTokens) * 100).toFixed(0) }}%)</template></div>
        </template>
      </el-table-column>
      <el-table-column label="耗时" width="160">
        <template #default="{ row }">
          <div>首字 {{ formatMs(row.firstTokenMs) }}</div>
          <div class="sub">耗时 {{ formatMs(row.durationMs) }}</div>
        </template>
      </el-table-column>
    </el-table>

    <div class="page-footer">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-size="size"
        :current-page="page"
        :page-sizes="[10, 20, 50]"
        @current-change="changePage"
        @size-change="changeSize"
      />
    </div>
  </el-card>
</template>

<style scoped>
.query-bar {
  margin-bottom: 12px;
}

.sub {
  margin-top: 2px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
