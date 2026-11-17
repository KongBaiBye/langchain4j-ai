<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { listDocuments, uploadDocument } from '../../../api/system'
import type { KbDocument } from '../../../api/types'
import { hasPerm } from '../../../auth/session'

const router = useRouter()
const files = ref<KbDocument[]>([])
const pending = ref(false)

async function load() {
  files.value = await listDocuments()
}

async function upload(options: UploadRequestOptions) {
  pending.value = true
  try {
    await uploadDocument(options.file)
    ElMessage.success('已上传')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '上传失败')
  } finally {
    pending.value = false
  }
}

function formatSize(size: number | string) {
  const value = Number(size)
  if (value < 1024) {
    return `${value} B`
  }
  if (value < 1024 * 1024) {
    return `${(value / 1024).toFixed(1)} KB`
  }
  return `${(value / 1024 / 1024).toFixed(1)} MB`
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

onMounted(() => {
  void load().catch((exception: unknown) => {
    ElMessage.error(exception instanceof Error ? exception.message : '加载失败')
  })
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>知识库</h1>
      <el-upload
        v-if="hasPerm('rag:document:upload')"
        :show-file-list="false"
        :http-request="upload"
        :disabled="pending"
        accept=".txt,.md,.markdown,.pdf,.doc,.docx,.html,.htm"
      >
        <el-button type="primary" :loading="pending">上传文件</el-button>
      </el-upload>
    </div>
    <el-table :data="files" row-key="docId">
      <el-table-column prop="originalName" label="文件名" min-width="180" />
      <el-table-column prop="fileSuffix" label="后缀" width="90" />
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="chunkCount" label="切片数" width="90" />
      <el-table-column prop="createBy" label="上传人" width="120" />
      <el-table-column label="上传时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button v-if="hasPerm('rag:chunk:list')" link type="primary" @click="router.push(`/admin/rag/chunks/${row.docId}`)">
            查看切片
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
