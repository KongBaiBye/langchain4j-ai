<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearOperLogs, exportOperLogs, listOperLogs } from '../../../api/system'
import type { OperLogItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, formatDateTime } from '../../../lib/text'

const rows = ref<OperLogItem[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const detail = ref<OperLogItem | null>(null)

const query = reactive({
  title: '',
  operName: '',
  businessType: '' as '' | '0' | '1' | '2' | '3',
  status: '' as '' | '0' | '1',
})

const businessNames: Record<number, string> = {
  0: '其它',
  1: '新增',
  2: '修改',
  3: '删除',
}

const detailParam = computed(() => formatBody(detail.value?.operParam ?? ''))
const detailResult = computed(() => formatBody(detail.value?.jsonResult ?? ''))

function formatBody(raw: string): { json: boolean; text: string } {
  const text = raw?.trim() ?? ''
  if (!text) {
    return { json: false, text: '-' }
  }
  try {
    return { json: true, text: JSON.stringify(JSON.parse(text), null, 2) }
  } catch {
    return { json: false, text }
  }
}

async function load() {
  loading.value = true
  try {
    const result = await listOperLogs(page.value, size.value, {
      title: query.title.trim() || undefined,
      operName: query.operName.trim() || undefined,
      businessType: query.businessType === '' ? undefined : Number(query.businessType),
      status: query.status === '' ? undefined : Number(query.status),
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
  query.title = ''
  query.operName = ''
  query.businessType = ''
  query.status = ''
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

async function clearAll() {
  try {
    await ElMessageBox.confirm('确定清空全部操作日志？', '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await clearOperLogs()
    ElMessage.success('已清空')
    page.value = 1
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '清空失败'))
  }
}

async function exportCsv() {
  try {
    await exportOperLogs()
  } catch (exception) {
    ElMessage.error(errorText(exception, '导出失败'))
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>操作日志</h1>
      <div>
        <el-button v-if="hasPerm('monitor:oper:export')" @click="exportCsv">导出</el-button>
        <el-button v-if="hasPerm('monitor:oper:remove')" type="danger" plain @click="clearAll">清空</el-button>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <el-form class="query-bar" :inline="true" @submit.prevent="search">
      <el-form-item label="模块">
        <el-input v-model="query.title" clearable placeholder="名称 / 权限标识" @keyup.enter="search" />
      </el-form-item>
      <el-form-item label="操作人">
        <el-input v-model="query.operName" clearable placeholder="账号" @keyup.enter="search" />
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="query.businessType" clearable placeholder="全部" style="width: 120px">
          <el-option label="其它" value="0" />
          <el-option label="新增" value="1" />
          <el-option label="修改" value="2" />
          <el-option label="删除" value="3" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px">
          <el-option label="正常" value="0" />
          <el-option label="异常" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="operId" empty-text="暂无操作记录" max-height="calc(100vh - 420px)">
      <el-table-column label="模块" min-width="180">
        <template #default="{ row }">
          <div class="module-cell">
            <span>{{ row.title || row.operPerms || '-' }}</span>
            <span v-if="row.operPerms" class="module-perms">{{ row.operPerms }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template #default="{ row }">{{ businessNames[row.businessType] ?? '其它' }}</template>
      </el-table-column>
      <el-table-column prop="operName" label="操作人" width="120" />
      <el-table-column prop="requestMethod" label="方式" width="80" />
      <el-table-column prop="operUrl" label="地址" min-width="180" show-overflow-tooltip />
      <el-table-column prop="operIp" label="IP" width="140" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : 'danger'">
            {{ row.status === 0 ? '正常' : '异常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="costTime" label="耗时(ms)" width="100" />
      <el-table-column label="时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.operTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="detail = row">查看</el-button>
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

    <el-dialog :model-value="detail != null" title="操作详情" width="720px" @close="detail = null">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="模块">{{ detail.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="权限标识">{{ detail.operPerms || '-' }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ businessNames[detail.businessType] ?? '其它' }}</el-descriptions-item>
          <el-descriptions-item label="操作人">{{ detail.operName }}</el-descriptions-item>
          <el-descriptions-item label="IP">{{ detail.operIp }}</el-descriptions-item>
          <el-descriptions-item label="方式">{{ detail.requestMethod }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ detail.status === 0 ? '正常' : '异常' }}</el-descriptions-item>
          <el-descriptions-item label="地址" :span="2">{{ detail.operUrl }}</el-descriptions-item>
          <el-descriptions-item label="方法" :span="2">{{ detail.method }}</el-descriptions-item>
          <el-descriptions-item label="耗时">{{ detail.costTime }} ms</el-descriptions-item>
          <el-descriptions-item label="时间">{{ formatDateTime(detail.operTime) }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.errorMsg" label="错误" :span="2">{{ detail.errorMsg }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-block">
          <div class="detail-label">请求参数</div>
          <pre :class="detailParam.json ? 'json-body' : 'text-body'">{{ detailParam.text }}</pre>
        </div>
        <div class="detail-block">
          <div class="detail-label">返回结果</div>
          <pre :class="detailResult.json ? 'json-body' : 'text-body'">{{ detailResult.text }}</pre>
        </div>
      </template>
      <template #footer>
        <el-button type="primary" @click="detail = null">关闭</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.query-bar {
  margin-bottom: 12px;
}

.module-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.3;
}

.module-perms {
  color: #909399;
  font-size: 12px;
}

.detail-block {
  margin-top: 16px;
}

.detail-label {
  margin-bottom: 8px;
  font-weight: 600;
}

.json-body,
.text-body {
  margin: 0;
  padding: 12px;
  max-height: 240px;
  overflow: auto;
  border-radius: 8px;
  background: #f5f7fa;
  white-space: pre-wrap;
  word-break: break-all;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.5;
}
</style>
