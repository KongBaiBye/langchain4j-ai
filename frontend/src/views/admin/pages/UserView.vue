<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, deleteUser, kickUser, listRoleOptions, listUsers, resetPassword, updateUser } from '../../../api/system'
import type { RoleOption, UserItem } from '../../../api/types'
import { hasPerm } from '../../../auth/session'
import { errorText, statusName } from '../../../lib/text'

interface UserForm {
  userId: string | null
  userName: string
  nickName: string
  password: string
  status: string
  remark: string
  roleIds: string[]
}

const users = ref<UserItem[]>([])
const roles = ref<RoleOption[]>([])
const form = ref<UserForm | null>(null)
const pending = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

function blankForm(): UserForm {
  return { userId: null, userName: '', nickName: '', password: '', status: '0', remark: '', roleIds: [] }
}

async function load() {
  const [result, roleList] = await Promise.all([listUsers(page.value, size.value), listRoleOptions()])
  users.value = result.records
  total.value = result.total
  roles.value = roleList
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

function edit(user: UserItem) {
  form.value = {
    userId: user.userId,
    userName: user.userName,
    nickName: user.nickName,
    password: '',
    status: user.status,
    remark: user.remark ?? '',
    roleIds: [...user.roleIds],
  }
}

async function save() {
  if (!form.value) {
    return
  }
  pending.value = true
  const current = form.value
  const payload = {
    userName: current.userName,
    nickName: current.nickName,
    status: current.status,
    remark: current.remark,
    roleIds: current.roleIds,
  }
  try {
    if (current.userId == null) {
      await createUser({ ...payload, password: current.password })
    } else {
      await updateUser(current.userId, payload)
      if (current.password.trim()) {
        await resetPassword(current.userId, current.password)
      }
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

async function remove(user: UserItem) {
  try {
    await ElMessageBox.confirm(`删除用户 ${user.userName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteUser(user.userId)
    ElMessage.success('已删除')
    await load()
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

async function kick(user: UserItem) {
  try {
    await ElMessageBox.confirm(`强制下线用户 ${user.userName}？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await kickUser(user.userId)
    ElMessage.success('已下线')
  } catch (exception) {
    ElMessage.error(errorText(exception, '下线失败'))
  }
}

onMounted(() => {
  void reload()
})
</script>

<template>
  <el-card shadow="never">
    <div class="page-bar">
      <h1>用户管理</h1>
      <el-button v-if="hasPerm('system:user:add')" type="primary" @click="form = blankForm()">新增</el-button>
    </div>
    <el-table :data="users" row-key="userId" empty-text="还没有用户" max-height="calc(100vh - 360px)">
      <el-table-column prop="userName" label="账号" />
      <el-table-column prop="nickName" label="昵称" />
      <el-table-column label="角色">
        <template #default="{ row }">{{ row.roleNames.join('、') }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ statusName(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button v-if="hasPerm('system:user:edit')" link type="primary" @click="edit(row)">修改</el-button>
          <el-button v-if="hasPerm('system:user:kick')" link type="warning" @click="kick(row)">下线</el-button>
          <el-button v-if="hasPerm('system:user:remove')" link type="danger" @click="remove(row)">删除</el-button>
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
    <el-dialog :model-value="form != null" :title="form?.userId == null ? '新增用户' : '修改用户'" width="480px" @close="form = null">
      <el-form v-if="form" label-width="72px">
        <el-form-item label="账号">
          <el-input v-model="form.userName" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickName" />
        </el-form-item>
        <el-form-item v-if="form.userId == null || hasPerm('system:user:resetPwd')" :label="form.userId == null ? '密码' : '新密码'">
          <el-input v-model="form.password" type="password" show-password :placeholder="form.userId == null ? '' : '不修改请留空'" />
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
        <el-form-item label="角色">
          <el-checkbox-group v-model="form.roleIds">
            <el-checkbox v-for="role in roles" :key="role.roleId" :value="role.roleId">{{ role.roleName }}</el-checkbox>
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
