<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { deleteOss, downloadOss, getOssConfig, listOss, saveOssConfig, uploadOss } from '../../../api/system'
import type { OssConfig, OssItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, formatDateTime, formatSize } from '../../../lib/text'

const files = ref<OssItem[]>([])
const config = ref<OssConfig | null>(null)
const form = ref<OssConfig | null>(null)
const keyword = ref('')
const pending = ref(false)
const saving = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

async function load() {
  const result = await listOss(keyword.value, page.value, size.value)
  files.value = result.records
  total.value = Number(result.total)
  try {
    config.value = await getOssConfig()
  } catch {
    // 列表分页不依赖 OSS 配置；配置失败单独处理，避免整页 Failed to fetch
  }
}

async function reload() {
  try {
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '加载失败'))
  }
}

function search() {
  page.value = 1
  void reload()
}

function changePage(value: number) {
  page.value = value
  void reload()
}

function changeSize(value: number) {
  size.value = value
  page.value = 1
  void reload()
}

function openConfig() {
  if (!config.value) {
    return
  }
  form.value = { ...config.value }
}

async function saveConfig() {
  if (!form.value) {
    return
  }
  saving.value = true
  try {
    await saveOssConfig(form.value)
    ElMessage.success('配置已保存')
    form.value = null
  } catch (exception) {
    ElMessage.error(errorText(exception, '保存失败'))
    return
  } finally {
    saving.value = false
  }
  await reload()
}

async function upload(options: UploadRequestOptions) {
  pending.value = true
  try {
    await uploadOss(options.file)
    ElMessage.success('已上传')
  } catch (exception) {
    ElMessage.error(errorText(exception, '上传失败'))
    return
  } finally {
    pending.value = false
  }
  page.value = 1
  await reload()
}

async function download(item: OssItem) {
  try {
    await downloadOss(item)
  } catch (exception) {
    ElMessage.error(errorText(exception, '下载失败'))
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
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
    return
  }
  await reload()
}

onMounted(() => {
  void reload()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>文件管理</h1>
      <div class="page-actions">
        <el-input v-model="keyword" class="query-input" clearable placeholder="文件名" @clear="search" @keyup.enter="search" />
        <el-button @click="search">查询</el-button>
        <el-button v-if="hasPerm('system:ossConfig:edit')" @click="openConfig">修改配置</el-button>
        <el-upload v-if="hasPerm('system:oss:upload')" :show-file-list="false" :http-request="upload" :disabled="pending">
          <el-button type="primary" :loading="pending">上传</el-button>
        </el-upload>
      </div>
    </div>
    <el-table :data="files" row-key="ossId" empty-text="还没有文件" max-height="calc(100vh - 360px)">
      <el-table-column prop="originalName" label="文件名" min-width="180" />
      <el-table-column prop="fileSuffix" label="后缀" width="90" />
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="createBy" label="上传人" width="120" />
      <el-table-column label="上传时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:oss:download')" link type="primary" @click="download(row)">下载</el-button>
          <el-button v-if="hasPerm('system:oss:remove')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager">
      <el-pagination
        :current-page="page"
        :page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="changePage"
        @size-change="changeSize"
      />
    </div>
  </el-card>

  <el-dialog :model-value="form != null" title="修改配置" width="520px" @close="form = null">
    <el-form v-if="form" label-width="96px">
      <el-form-item label="配置标识">
        <el-input :model-value="form.configKey" disabled />
      </el-form-item>
      <el-form-item label="访问站点">
        <el-input v-model="form.endpoint" />
      </el-form-item>
      <el-form-item label="AccessKey">
        <el-input v-model="form.accessKey" />
      </el-form-item>
      <el-form-item label="SecretKey">
        <el-input v-model="form.secretKey" type="password" show-password />
      </el-form-item>
      <el-form-item label="桶名称">
        <el-input v-model="form.bucketName" />
      </el-form-item>
      <el-form-item label="HTTPS">
        <el-select v-model="form.https">
          <el-option label="否" value="N" />
          <el-option label="是" value="Y" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="form = null">取消</el-button>
      <el-button type="primary" :loading="saving" @click="saveConfig">保存</el-button>
    </template>
  </el-dialog>
</template>
