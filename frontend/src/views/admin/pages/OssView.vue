<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { deleteOss, downloadOss, getOssConfig, listOss, saveOssConfig, uploadOss } from '../../../api/system'
import type { OssConfig, OssItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'

const files = ref<OssItem[]>([])
const config = ref<OssConfig | null>(null)
const keyword = ref('')
const pending = ref(false)
const saving = ref(false)

async function load() {
  const [rows, current] = await Promise.all([listOss(keyword.value), getOssConfig()])
  files.value = rows
  config.value = current
}

async function saveConfig() {
  if (!config.value) {
    return
  }
  saving.value = true
  try {
    await saveOssConfig(config.value)
    ElMessage.success('配置已保存')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function upload(options: UploadRequestOptions) {
  pending.value = true
  try {
    await uploadOss(options.file)
    ElMessage.success('已上传')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '上传失败')
  } finally {
    pending.value = false
  }
}

async function download(item: OssItem) {
  try {
    await downloadOss(item)
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '下载失败')
  }
}

async function remove(item: OssItem) {
  try {
    await ElMessageBox.confirm(`删除文件 ${item.originalName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteOss(item.ossId)
    ElMessage.success('已删除')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '删除失败')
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
  <el-card v-if="config" shadow="never" class="oss-config">
    <div class="page-bar">
      <h1>存储配置</h1>
      <el-button v-if="hasPerm('system:ossConfig:edit')" type="primary" :loading="saving" @click="saveConfig">保存</el-button>
    </div>
    <el-form label-width="96px">
      <el-form-item label="配置标识">
        <el-input :model-value="config.configKey" disabled />
      </el-form-item>
      <el-form-item label="访问站点">
        <el-input v-model="config.endpoint" />
      </el-form-item>
      <el-form-item label="AccessKey">
        <el-input v-model="config.accessKey" />
      </el-form-item>
      <el-form-item label="SecretKey">
        <el-input v-model="config.secretKey" type="password" show-password />
      </el-form-item>
      <el-form-item label="桶名称">
        <el-input v-model="config.bucketName" />
      </el-form-item>
      <el-form-item label="HTTPS">
        <el-select v-model="config.https">
          <el-option label="否" value="N" />
          <el-option label="是" value="Y" />
        </el-select>
      </el-form-item>
    </el-form>
  </el-card>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>文件管理</h1>
      <div class="page-actions">
        <el-input v-model="keyword" clearable placeholder="文件名" style="width: 220px" @clear="load" @keyup.enter="load" />
        <el-button @click="load">查询</el-button>
        <el-upload v-if="hasPerm('system:oss:upload')" :show-file-list="false" :http-request="upload" :disabled="pending">
          <el-button type="primary" :loading="pending">上传</el-button>
        </el-upload>
      </div>
    </div>
    <el-table :data="files" row-key="ossId">
      <el-table-column prop="originalName" label="文件名" min-width="180" />
      <el-table-column prop="fileSuffix" label="后缀" width="90" />
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="createBy" label="上传人" width="120" />
      <el-table-column label="上传时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:oss:download')" link type="primary" @click="download(row)">下载</el-button>
          <el-button v-if="hasPerm('system:oss:remove')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
