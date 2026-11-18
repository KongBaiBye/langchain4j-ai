<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listFollowUps, updateFollowUpStatus } from '../../../api/system'
import type { ChatFollowUp } from '../../../api/types'
import { errorText, formatDateTime } from '../../../lib/text'

const rows = ref<ChatFollowUp[]>([])
const loading = ref(false)
const savingId = ref('')

async function load() {
  loading.value = true
  try {
    rows.value = await listFollowUps()
  } catch (exception) {
    ElMessage.error(errorText(exception, '加载失败'))
  } finally {
    loading.value = false
  }
}

function statusName(status: string) {
  return status === '1' ? '已解决' : '未解决'
}

async function setStatus(row: ChatFollowUp, status: string) {
  savingId.value = row.followUpId
  try {
    await updateFollowUpStatus(row.followUpId, status)
    ElMessage.success(status === '1' ? '已标为解决' : '已标为未解决')
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '更新失败'))
  } finally {
    savingId.value = ''
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>待人工解答</h1>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" row-key="followUpId" empty-text="还没有登记">
      <el-table-column prop="contactName" label="姓名" width="120" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column prop="question" label="未解决问题" min-width="260" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === '1' ? 'success' : 'warning'">{{ statusName(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="memoryId" label="会话" min-width="160" show-overflow-tooltip />
      <el-table-column label="登记时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status !== '1'"
            link
            type="primary"
            :loading="savingId === row.followUpId"
            @click="setStatus(row, '1')"
          >
            标为已解决
          </el-button>
          <el-button
            v-else
            link
            type="warning"
            :loading="savingId === row.followUpId"
            @click="setStatus(row, '0')"
          >
            标为未解决
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
