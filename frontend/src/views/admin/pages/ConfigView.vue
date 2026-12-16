<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createConfig, deleteConfig, listConfigs, updateConfig } from '../../../api/system'
import type { ConfigItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText } from '../../../lib/text'

interface ConfigForm {
  configId: string | null
  configName: string
  configKey: string
  configValue: string
  configSort: number
  remark: string
}

const rows = ref<ConfigItem[]>([])
const form = ref<ConfigForm | null>(null)
const pending = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

function blankForm(): ConfigForm {
  return { configId: null, configName: '', configKey: '', configValue: '', configSort: 0, remark: '' }
}

async function load() {
  const result = await listConfigs(page.value, size.value)
  rows.value = result.records
  total.value = result.total
}

async function reload() {
  try {
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '加载失败'))
  }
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

function edit(row: ConfigItem) {
  form.value = {
    configId: row.configId,
    configName: row.configName,
    configKey: row.configKey,
    configValue: row.configValue,
    configSort: row.configSort,
    remark: row.remark ?? '',
  }
}

async function save() {
  if (!form.value) {
    return
  }
  pending.value = true
  const current = form.value
  try {
    const payload = {
      configName: current.configName,
      configKey: current.configKey,
      configValue: current.configValue,
      configSort: Number(current.configSort),
      remark: current.remark,
    }
    if (current.configId == null) {
      await createConfig(payload)
      page.value = 1
    } else {
      await updateConfig(current.configId, payload)
    }
    form.value = null
    ElMessage.success('已保存')
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '保存失败'))
  } finally {
    pending.value = false
  }
}

async function remove(row: ConfigItem) {
  if (row.configType === 'Y') {
    ElMessage.warning('系统内置参数不能删除')
    return
  }
  try {
    await ElMessageBox.confirm(`删除参数 ${row.configName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteConfig(row.configId)
    ElMessage.success('已删除')
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

onMounted(() => {
  void reload()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>参数设置</h1>
      <el-button v-if="hasPerm('system:config:add')" type="primary" @click="form = blankForm()">新增</el-button>
    </div>
    <p class="page-hint">游客限流等运行参数在这里改；保存后立即生效。内置参数可改值，不能删。</p>
    <el-table :data="rows" row-key="configId" empty-text="还没有参数" max-height="calc(100vh - 380px)">
      <!-- 列表按这一列升序排列 -->
      <el-table-column prop="configSort" label="排序" width="80" />
      <el-table-column prop="configName" label="名称" min-width="160" />
      <el-table-column prop="configKey" label="键名" min-width="220" />
      <el-table-column prop="configValue" label="键值" min-width="100" />
      <el-table-column label="内置" width="80">
        <template #default="{ row }">{{ row.configType === 'Y' ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="180" />
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:config:edit')" link type="primary" @click="edit(row)">修改</el-button>
          <el-button
            v-if="hasPerm('system:config:remove') && row.configType !== 'Y'"
            link
            type="danger"
            @click="remove(row)"
          >
            删除
          </el-button>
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

    <el-dialog :model-value="form != null" :title="form?.configId == null ? '新增参数' : '修改参数'" width="520px" @close="form = null">
      <el-form v-if="form" label-width="88px">
        <el-form-item label="名称">
          <el-input v-model="form.configName" />
        </el-form-item>
        <el-form-item label="键名">
          <el-input v-model="form.configKey" :disabled="form.configId != null" placeholder="如 guest.limit.chat-per-minute" />
        </el-form-item>
        <el-form-item label="键值">
          <el-input v-model="form.configValue" />
        </el-form-item>
        <!-- 数字越小越靠前 -->
        <el-form-item label="排序">
          <el-input-number v-model="form.configSort" :min="0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="form = null">取消</el-button>
        <el-button type="primary" :loading="pending" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.page-hint {
  margin: 0 0 16px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  line-height: 1.5;
}
</style>
