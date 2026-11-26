<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listChunks } from '../../../api/system'
import type { KbChunk } from '../../../api/types'
import { renderMarkdown } from '../../../lib/markdown'
import { errorText } from '../../../lib/text'

const route = useRoute()
const router = useRouter()
const title = ref('')
const total = ref(0)
const chunks = ref<KbChunk[]>([])
const keyword = ref('')
const current = ref<KbChunk | null>(null)
const open = ref(false)
const page = ref(1)
const size = ref(10)

async function load() {
  const docId = String(route.params.docId)
  const result = await listChunks(docId, keyword.value, page.value, size.value)
  title.value = result.originalName
  total.value = result.total
  chunks.value = result.chunks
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

function show(chunk: KbChunk) {
  current.value = chunk
  open.value = true
}

onMounted(() => {
  void reload()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <div>
        <h1>{{ title || '切片内容' }}</h1>
        <p class="chunk-total">共 {{ total }} 个切片</p>
      </div>
      <div class="page-actions">
        <el-input v-model="keyword" class="query-input" clearable placeholder="搜索切片内容" @clear="search" @keyup.enter="search" />
        <el-button @click="search">搜索</el-button>
        <el-button @click="router.push('/admin/rag')">返回</el-button>
      </div>
    </div>
    <p v-if="chunks.length === 0" class="chunk-empty">{{ keyword.trim() ? '没有匹配的切片' : '还没有切片' }}</p>
    <div v-else class="chunk-grid">
      <button v-for="chunk in chunks" :key="chunk.chunkId" type="button" class="chunk-card" @click="show(chunk)">
        <span>第 {{ chunk.chunkIndex + 1 }} 段</span>
        <div class="chunk-preview markdown-body" v-html="renderMarkdown(chunk.content)"></div>
      </button>
    </div>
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
  <el-drawer v-model="open" :title="current ? `第 ${current.chunkIndex + 1} 段` : '切片'" size="520px">
    <div class="chunk-full markdown-body" v-html="renderMarkdown(current?.content || '')"></div>
  </el-drawer>
</template>
