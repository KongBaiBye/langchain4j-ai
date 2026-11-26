<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createDictData,
  createDictType,
  deleteDictData,
  deleteDictType,
  listDictData,
  listDictTypes,
  updateDictData,
  updateDictType,
} from '../../../api/system'
import type { DictDataItem, DictTypeItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, statusName } from '../../../lib/text'

interface TypeForm {
  dictId: string | null
  dictName: string
  dictType: string
  status: string
  remark: string
}

interface DataForm {
  dictCode: string | null
  dictSort: number
  dictLabel: string
  dictValue: string
  dictType: string
  status: string
  remark: string
}

const types = ref<DictTypeItem[]>([])
const dataRows = ref<DictDataItem[]>([])
const activeType = ref('')
const typeForm = ref<TypeForm | null>(null)
const dataForm = ref<DataForm | null>(null)
const pending = ref(false)
const typePage = ref(1)
const typeSize = ref(10)
const typeTotal = ref(0)
const dataPage = ref(1)
const dataSize = ref(10)
const dataTotal = ref(0)

function blankType(): TypeForm {
  return { dictId: null, dictName: '', dictType: '', status: '0', remark: '' }
}

function blankData(dictType: string): DataForm {
  return { dictCode: null, dictSort: 1, dictLabel: '', dictValue: '', dictType, status: '0', remark: '' }
}

async function loadTypes() {
  const result = await listDictTypes(typePage.value, typeSize.value)
  types.value = result.records
  typeTotal.value = result.total
  if (!activeType.value && types.value.length > 0) {
    activeType.value = types.value[0].dictType
  }
}

async function loadData() {
  if (!activeType.value) {
    dataRows.value = []
    dataTotal.value = 0
    return
  }
  const result = await listDictData(activeType.value, dataPage.value, dataSize.value)
  dataRows.value = result.records
  dataTotal.value = result.total
}

async function reload() {
  try {
    await loadTypes()
    await loadData()
  } catch (exception) {
    ElMessage.error(errorText(exception, '加载失败'))
  }
}

function changeTypePage(value: number) {
  typePage.value = value
  void reload()
}

function changeTypeSize(value: number) {
  typeSize.value = value
  typePage.value = 1
  void reload()
}

function changeDataPage(value: number) {
  dataPage.value = value
  void loadData().catch((exception: unknown) => {
    ElMessage.error(errorText(exception, '加载失败'))
  })
}

function changeDataSize(value: number) {
  dataSize.value = value
  dataPage.value = 1
  void loadData().catch((exception: unknown) => {
    ElMessage.error(errorText(exception, '加载失败'))
  })
}

function editType(row: DictTypeItem) {
  typeForm.value = {
    dictId: row.dictId,
    dictName: row.dictName,
    dictType: row.dictType,
    status: row.status,
    remark: row.remark ?? '',
  }
}

async function saveType() {
  if (!typeForm.value) {
    return
  }
  pending.value = true
  const current = typeForm.value
  try {
    const payload = {
      dictName: current.dictName,
      dictType: current.dictType,
      status: current.status,
      remark: current.remark,
    }
    if (current.dictId == null) {
      await createDictType(payload)
      activeType.value = current.dictType
      typePage.value = 1
    } else {
      await updateDictType(current.dictId, payload)
      activeType.value = current.dictType
    }
    typeForm.value = null
    ElMessage.success('已保存')
    await reload()
  } catch (exception) {
    ElMessage.error(errorText(exception, '保存失败'))
  } finally {
    pending.value = false
  }
}

async function removeType(row: DictTypeItem) {
  try {
    await ElMessageBox.confirm(`删除字典类型 ${row.dictName}？其下数据会一起删掉。`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteDictType(row.dictId)
    if (activeType.value === row.dictType) {
      activeType.value = ''
    }
    ElMessage.success('已删除')
    await reload()
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

function editData(row: DictDataItem) {
  dataForm.value = {
    dictCode: row.dictCode,
    dictSort: row.dictSort,
    dictLabel: row.dictLabel,
    dictValue: row.dictValue,
    dictType: row.dictType,
    status: row.status,
    remark: row.remark ?? '',
  }
}

async function saveData() {
  if (!dataForm.value) {
    return
  }
  pending.value = true
  const current = dataForm.value
  try {
    const payload = {
      dictSort: Number(current.dictSort),
      dictLabel: current.dictLabel,
      dictValue: current.dictValue,
      dictType: current.dictType,
      status: current.status,
      remark: current.remark,
    }
    if (current.dictCode == null) {
      await createDictData(payload)
      dataPage.value = 1
    } else {
      await updateDictData(current.dictCode, payload)
    }
    dataForm.value = null
    ElMessage.success('已保存')
    await loadData()
  } catch (exception) {
    ElMessage.error(errorText(exception, '保存失败'))
  } finally {
    pending.value = false
  }
}

async function removeData(row: DictDataItem) {
  try {
    await ElMessageBox.confirm(`删除字典项 ${row.dictLabel}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteDictData(row.dictCode)
    ElMessage.success('已删除')
    await loadData()
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

watch(activeType, () => {
  dataPage.value = 1
  void loadData().catch((exception: unknown) => {
    ElMessage.error(errorText(exception, '加载失败'))
  })
})

onMounted(() => {
  void reload()
})
</script>

<template>
  <div class="dict-layout">
    <el-card shadow="never" class="dict-types">
      <div class="page-bar">
        <h1>字典类型</h1>
        <el-button v-if="hasPerm('system:dict:add')" type="primary" @click="typeForm = blankType()">新增</el-button>
      </div>
      <el-table
        :data="types"
        row-key="dictId"
        highlight-current-row
        empty-text="还没有字典"
        max-height="calc(100vh - 380px)"
        @current-change="(row?: DictTypeItem) => { if (row) activeType = row.dictType }"
      >
        <el-table-column prop="dictName" label="名称" />
        <el-table-column prop="dictType" label="类型" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ statusName(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button v-if="hasPerm('system:dict:edit')" link type="primary" @click="editType(row)">修改</el-button>
            <el-button v-if="hasPerm('system:dict:remove')" link type="danger" @click="removeType(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          :current-page="typePage"
          :page-size="typeSize"
          :total="typeTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="changeTypePage"
          @size-change="changeTypeSize"
        />
      </div>
    </el-card>

    <el-card shadow="never" class="dict-data">
      <div class="page-bar">
        <h1>字典数据{{ activeType ? ` · ${activeType}` : '' }}</h1>
        <el-button
          v-if="hasPerm('system:dict:add') && activeType"
          type="primary"
          @click="dataForm = blankData(activeType)"
        >
          新增
        </el-button>
      </div>
      <el-table :data="dataRows" row-key="dictCode" empty-text="先选左侧字典类型" max-height="calc(100vh - 380px)">
        <el-table-column prop="dictSort" label="排序" width="80" />
        <el-table-column prop="dictLabel" label="标签" />
        <el-table-column prop="dictValue" label="键值" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ statusName(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button v-if="hasPerm('system:dict:edit')" link type="primary" @click="editData(row)">修改</el-button>
            <el-button v-if="hasPerm('system:dict:remove')" link type="danger" @click="removeData(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          :current-page="dataPage"
          :page-size="dataSize"
          :total="dataTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="changeDataPage"
          @size-change="changeDataSize"
        />
      </div>
    </el-card>
  </div>

  <el-dialog :model-value="typeForm != null" :title="typeForm?.dictId == null ? '新增字典类型' : '修改字典类型'" width="480px" @close="typeForm = null">
    <el-form v-if="typeForm" label-width="88px">
      <el-form-item label="名称">
        <el-input v-model="typeForm.dictName" />
      </el-form-item>
      <el-form-item label="类型">
        <el-input v-model="typeForm.dictType" placeholder="如 sys_normal_disable" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="typeForm.status">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="typeForm.remark" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="typeForm = null">取消</el-button>
      <el-button type="primary" :loading="pending" @click="saveType">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog :model-value="dataForm != null" :title="dataForm?.dictCode == null ? '新增字典数据' : '修改字典数据'" width="480px" @close="dataForm = null">
    <el-form v-if="dataForm" label-width="88px">
      <el-form-item label="排序">
        <el-input-number v-model="dataForm.dictSort" :min="0" />
      </el-form-item>
      <el-form-item label="标签">
        <el-input v-model="dataForm.dictLabel" />
      </el-form-item>
      <el-form-item label="键值">
        <el-input v-model="dataForm.dictValue" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="dataForm.status">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="dataForm.remark" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dataForm = null">取消</el-button>
      <el-button type="primary" :loading="pending" @click="saveData">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.dict-layout {
  display: grid;
  gap: 16px;
  grid-template-columns: minmax(280px, 1fr) minmax(360px, 1.4fr);
}

@media (max-width: 960px) {
  .dict-layout {
    grid-template-columns: 1fr;
  }
}
</style>
