<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createRole, deleteRole, listMenus, listRoles, updateRole } from '../../../api/system'
import type { MenuNode, RoleItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'

interface RoleForm {
  roleId: number | null
  roleName: string
  roleKey: string
  roleSort: number
  status: string
  remark: string
  menuIds: number[]
}

interface FlatMenu extends MenuNode {
  depth: number
}

const roles = ref<RoleItem[]>([])
const menuTree = ref<MenuNode[]>([])
const form = ref<RoleForm | null>(null)
const pending = ref(false)
const flatMenus = computed(() => flatten(menuTree.value, 0))

function flatten(nodes: MenuNode[], depth: number): FlatMenu[] {
  return nodes.flatMap((node) => [{ ...node, depth }, ...flatten(node.children ?? [], depth + 1)])
}

function blankForm(): RoleForm {
  return { roleId: null, roleName: '', roleKey: '', roleSort: 1, status: '0', remark: '', menuIds: [] }
}

async function load() {
  const [roleList, menus] = await Promise.all([listRoles(), listMenus()])
  roles.value = roleList
  menuTree.value = menus
}

function edit(role: RoleItem) {
  form.value = {
    roleId: role.roleId,
    roleName: role.roleName,
    roleKey: role.roleKey,
    roleSort: role.roleSort,
    status: role.status,
    remark: role.remark ?? '',
    menuIds: [...role.menuIds],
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
      roleName: current.roleName,
      roleKey: current.roleKey,
      roleSort: Number(current.roleSort),
      status: current.status,
      remark: current.remark,
      menuIds: current.menuIds,
    }
    if (current.roleId == null) {
      await createRole(payload)
    } else {
      await updateRole(current.roleId, payload)
    }
    form.value = null
    ElMessage.success('已保存')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '保存失败')
  } finally {
    pending.value = false
  }
}

async function remove(role: RoleItem) {
  try {
    await ElMessageBox.confirm(`删除角色 ${role.roleName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteRole(role.roleId)
    ElMessage.success('已删除')
    await load()
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '删除失败')
  }
}

function typeName(menuType: string) {
  if (menuType === 'M') {
    return '目录'
  }
  if (menuType === 'C') {
    return '菜单'
  }
  return '按钮'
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
      <h1>角色管理</h1>
      <el-button v-if="hasPerm('system:role:add')" type="primary" @click="form = blankForm()">新增</el-button>
    </div>
    <el-table :data="roles" row-key="roleId">
      <el-table-column prop="roleName" label="名称" />
      <el-table-column prop="roleKey" label="标识" />
      <el-table-column prop="roleSort" label="排序" width="80" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:role:edit')" link type="primary" @click="edit(row)">修改</el-button>
          <el-button v-if="hasPerm('system:role:remove')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog :model-value="form != null" :title="form?.roleId == null ? '新增角色' : '修改角色'" width="560px" @close="form = null">
      <el-form v-if="form" label-width="88px">
        <el-form-item label="角色名称">
          <el-input v-model="form.roleName" />
        </el-form-item>
        <el-form-item label="角色标识">
          <el-input v-model="form.roleKey" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.roleSort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="正常" value="0" />
            <el-option label="停用" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
        <el-form-item label="菜单权限">
          <el-checkbox-group v-model="form.menuIds" class="menu-checks">
            <el-checkbox
              v-for="menu in flatMenus"
              :key="menu.menuId"
              :value="menu.menuId"
              :style="{ paddingLeft: `${menu.depth * 16}px` }"
            >
              {{ menu.menuName }}
              <el-text type="info" size="small">{{ typeName(menu.menuType) }}</el-text>
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="form = null">取消</el-button>
        <el-button type="primary" :loading="pending" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>
