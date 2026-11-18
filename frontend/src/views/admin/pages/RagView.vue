<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { deleteDocument, listDocuments, uploadDocument } from '../../../api/system'
import type { KbDocument } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, formatDateTime, formatSize } from '../../../lib/text'

const router = useRouter()
const files = ref<KbDocument[]>([])
const pending = ref(false)
const removingId = ref('')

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
    ElMessage.error(errorText(exception, '上传失败'))
  } finally {
    pending.value = false
  }
}

async function remove(row: KbDocument) {
  try {
    await ElMessageBox.confirm(`删除文档「${row.originalName}」？将同时清除切片和向量。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  removingId.value = row.docId
  try {
    await deleteDocument(row.docId)
    ElMessage.success('已删除')
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  } finally {
    removingId.value = ''
  }
}

onMounted(() => {
  void load().catch((exception: unknown) => {
    ElMessage.error(errorText(exception, '加载失败'))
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
        accept=".txt,.md,.markdown,.pdf,.doc,.docx,.ppt,.pptx,.html,.htm"
      >
        <el-button type="primary" :loading="pending">上传文件</el-button>
      </el-upload>
    </div>
    <el-table :data="files" row-key="docId" empty-text="还没有文档">
      <el-table-column prop="originalName" label="文件名" min-width="180" />
      <el-table-column prop="fileSuffix" label="后缀" width="90" />
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="chunkCount" label="切片数" width="90" />
      <el-table-column prop="createBy" label="上传人" width="120" />
      <el-table-column label="上传时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button v-if="hasPerm('rag:chunk:list')" link type="primary" @click="router.push(`/admin/rag/chunks/${row.docId}`)">
            查看切片
          </el-button>
          <el-button
            v-if="hasPerm('rag:document:remove')"
            link
            type="danger"
            :loading="removingId === row.docId"
            @click="remove(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
