<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createMenu, deleteMenu, listMenus, updateMenu } from '../../../api/system'
import type { MenuNode } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, menuTypeName } from '../../../lib/text'
import { refreshAccess } from '../../../router/guard'

interface MenuForm {
  menuId: string | null
  menuName: string
  parentId: string
  orderNum: number
  path: string
  component: string
  menuType: string
  visible: string
  status: string
  perms: string
}

interface FlatMenu extends MenuNode {
  depth: number
}

const router = useRouter()
const menuTree = ref<MenuNode[]>([])
const form = ref<MenuForm | null>(null)
const pending = ref(false)
const flatMenus = computed(() => flatten(menuTree.value, 0))
const parentOptions = computed(() => {
  const excluded = new Set<string>()
  if (form.value?.menuId != null) {
    const current = find(menuTree.value, form.value.menuId)
    if (current) {
      collect(current, excluded)
    }
  }
  return flatMenus.value.filter((menu) => {
    if (excluded.has(menu.menuId) || menu.menuType === 'F') {
      return false
    }
    if (form.value?.menuType === 'F') {
      return menu.menuType === 'C'
    }
    return true
  })
})

function flatten(nodes: MenuNode[], depth: number): FlatMenu[] {
  return nodes.flatMap((node) => {
    const { children, ...rest } = node
    const row: FlatMenu = { ...rest, children: [], depth }
    return [row, ...flatten(children ?? [], depth + 1)]
  })
}

function find(nodes: MenuNode[], menuId: string): MenuNode | null {
  for (const node of nodes) {
    if (node.menuId === menuId) {
      return node
    }
    const child = find(node.children ?? [], menuId)
    if (child) {
      return child
    }
  }
  return null
}

function collect(node: MenuNode, into: Set<string>) {
  into.add(node.menuId)
  node.children?.forEach((child) => collect(child, into))
}

function blankForm(parentId = '0'): MenuForm {
  return {
    menuId: null,
    menuName: '',
    parentId,
    orderNum: 1,
    path: '',
    component: '',
    menuType: 'C',
    visible: '0',
    status: '0',
    perms: '',
  }
}

async function load() {
  menuTree.value = await listMenus()
}

function edit(menu: MenuNode) {
  form.value = {
    menuId: menu.menuId,
    menuName: menu.menuName,
    parentId: menu.parentId,
    orderNum: menu.orderNum,
    path: menu.path ?? '',
    component: menu.component ?? '',
    menuType: menu.menuType,
    visible: menu.visible,
    status: menu.status,
    perms: menu.perms ?? '',
  }
}

async function save() {
  if (!form.value) {
    return
  }
  pending.value = true
  const current = form.value
  const payload = {
    menuName: current.menuName,
    parentId: current.parentId,
    orderNum: Number(current.orderNum),
    path: current.path,
    component: current.component,
    menuType: current.menuType,
    visible: current.visible,
    status: current.status,
    perms: current.perms,
  }
  try {
    if (current.menuId == null) {
      await createMenu(payload)
    } else {
      await updateMenu(current.menuId, payload)
    }
    form.value = null
    ElMessage.success('已保存')
    await load()
    await refreshAccess(router)
  } catch (exception) {
    ElMessage.error(errorText(exception, '保存失败'))
  } finally {
    pending.value = false
  }
}

async function remove(menu: MenuNode) {
  try {
    await ElMessageBox.confirm(`删除菜单 ${menu.menuName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteMenu(menu.menuId)
    ElMessage.success('已删除')
    await load()
    await refreshAccess(router)
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

function keepParent() {
  const current = form.value
  if (!current) {
    return
  }
  const options = parentOptions.value
  if (options.some((menu) => menu.menuId === current.parentId)) {
    return
  }
  if (current.menuType !== 'F' && current.parentId === '0') {
    return
  }
  current.parentId = options[0]?.menuId ?? '0'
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
      <h1>菜单管理</h1>
      <el-button v-if="hasPerm('system:menu:add')" type="primary" @click="form = blankForm()">新增</el-button>
    </div>
    <el-table :data="flatMenus" row-key="menuId" empty-text="还没有菜单">
      <el-table-column label="名称" min-width="180">
        <template #default="{ row }">
          <span class="tree-label" :style="{ '--depth': row.depth }">{{ row.menuName }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template #default="{ row }">{{ menuTypeName(row.menuType) }}</template>
      </el-table-column>
      <el-table-column prop="path" label="路由" />
      <el-table-column prop="perms" label="权限" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:menu:add')" link type="primary" @click="form = blankForm(row.menuId)">新增</el-button>
          <el-button v-if="hasPerm('system:menu:edit')" link type="primary" @click="edit(row)">修改</el-button>
          <el-button v-if="hasPerm('system:menu:remove')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog :model-value="form != null" :title="form?.menuId == null ? '新增菜单' : '修改菜单'" width="560px" @close="form = null">
      <el-form v-if="form" label-width="88px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId">
            <el-option v-if="form.menuType !== 'F'" label="根目录" value="0" />
            <el-option v-for="menu in parentOptions" :key="menu.menuId" :label="menu.menuName" :value="menu.menuId" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单类型">
          <el-select v-model="form.menuType" @change="keepParent">
            <el-option label="目录" value="M" />
            <el-option label="菜单" value="C" />
            <el-option label="按钮" value="F" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="form.menuName" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.orderNum" :min="0" />
        </el-form-item>
        <el-form-item v-if="form.menuType !== 'F'" label="路由地址">
          <el-input v-model="form.path" placeholder="例如 console" />
        </el-form-item>
        <el-form-item v-if="form.menuType === 'C'" label="组件">
          <el-input v-model="form.component" placeholder="例如 ConsoleView" />
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input v-model="form.perms" placeholder="例如 system:user:list" />
        </el-form-item>
        <el-form-item label="显示">
          <el-select v-model="form.visible">
            <el-option label="显示" value="0" />
            <el-option label="隐藏" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="正常" value="0" />
            <el-option label="停用" value="1" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="form = null">取消</el-button>
        <el-button type="primary" :loading="pending" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>
