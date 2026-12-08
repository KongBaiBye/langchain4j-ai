<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearLoginLogs, exportLoginLogs, listLoginLogs } from '../../../api/system'
import type { LoginLogItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, formatDateTime } from '../../../lib/text'

const rows = ref<LoginLogItem[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

const query = reactive({
  userName: '',
  nickName: '',
  status: '' as '' | '0' | '1',
  deviceType: '' as '' | 'PC' | '手机' | '平板' | '未知',
})

async function load() {
  loading.value = true
  try {
    const result = await listLoginLogs(page.value, size.value, {
      userName: query.userName.trim() || undefined,
      nickName: query.nickName.trim() || undefined,
      status: query.status || undefined,
      deviceType: query.deviceType || undefined,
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
  query.userName = ''
  query.nickName = ''
  query.status = ''
  query.deviceType = ''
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
    await ElMessageBox.confirm('确定清空全部登录日志？', '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await clearLoginLogs()
    ElMessage.success('已清空')
    page.value = 1
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '清空失败'))
  }
}

async function exportCsv() {
  try {
    await exportLoginLogs()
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
      <h1>登录日志</h1>
      <div>
        <el-button v-if="hasPerm('monitor:login:export')" @click="exportCsv">导出</el-button>
        <el-button v-if="hasPerm('monitor:login:remove')" type="danger" plain @click="clearAll">清空</el-button>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <el-form class="query-bar" :inline="true" @submit.prevent="search">
      <el-form-item label="账号">
        <el-input v-model="query.userName" clearable placeholder="登录账号" @keyup.enter="search" />
      </el-form-item>
      <el-form-item label="昵称">
        <el-input v-model="query.nickName" clearable placeholder="显示名称" @keyup.enter="search" />
      </el-form-item>
      <el-form-item label="设备">
        <el-select v-model="query.deviceType" clearable placeholder="全部" style="width: 120px">
          <el-option label="PC" value="PC" />
          <el-option label="手机" value="手机" />
          <el-option label="平板" value="平板" />
          <el-option label="未知" value="未知" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px">
          <el-option label="成功" value="0" />
          <el-option label="失败" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="infoId" empty-text="暂无登录记录" max-height="calc(100vh - 420px)">
      <el-table-column prop="userName" label="账号" width="140" />
      <el-table-column prop="nickName" label="昵称" width="140" />
      <el-table-column prop="deviceType" label="登录设备类型" width="130" />
      <el-table-column prop="ipaddr" label="IP" width="160" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'">
            {{ row.status === '0' ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="msg" label="说明" min-width="180" show-overflow-tooltip />
      <el-table-column label="时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.loginTime) }}</template>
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
</style>
