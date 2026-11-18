<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { logout, menus, profile } from '../../auth/session'
import type { MenuNode } from '../../api/types'
import MenuTree from './MenuTree.vue'

const route = useRoute()
const router = useRouter()
const opened = computed(() => directoryIds(menus.value))
const displayName = computed(() => profile.value?.nickName || profile.value?.userName || '管理员')
const pageTitle = computed(() => route.meta.title || findTitle(menus.value, route.path) || '控制台')

function directoryIds(nodes: MenuNode[]): string[] {
  return nodes.flatMap((node) =>
    node.menuType === 'M' ? [`dir-${node.menuId}`, ...directoryIds(node.children ?? [])] : [],
  )
}

function findTitle(nodes: MenuNode[], path: string): string {
  for (const node of nodes) {
    if (node.menuType === 'C' && `/admin/${node.path}` === path) {
      return node.menuName
    }
    const nested = findTitle(node.children ?? [], path)
    if (nested) {
      return nested
    }
  }
  return ''
}

function onAccountCommand(command: string) {
  if (command === 'front') {
    void router.push('/chat')
    return
  }
  if (command === 'logout') {
    void logout()
  }
}
</script>

<template>
  <el-container class="admin-shell">
    <el-aside class="admin-aside" width="232px">
      <div class="admin-logo">
        <span class="mark">KB</span>
        <span>管理后台</span>
      </div>
      <el-menu router :default-active="route.path" :default-openeds="opened">
        <MenuTree :nodes="menus" />
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="admin-header">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item>后台</el-breadcrumb-item>
          <el-breadcrumb-item>{{ pageTitle }}</el-breadcrumb-item>
        </el-breadcrumb>
        <el-dropdown
          class="admin-account"
          trigger="click"
          placement="bottom-end"
          popper-class="admin-popper"
          @command="onAccountCommand"
        >
          <button type="button" class="admin-user">
            <span class="avatar">{{ displayName.slice(0, 1) }}</span>
            <span>{{ displayName }}</span>
            <svg class="side-icon" viewBox="0 0 16 16" aria-hidden="true">
              <path d="M4 6 8 10l4-4" />
            </svg>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="front">进入前台</el-dropdown-item>
              <el-dropdown-item command="logout">退出</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="admin-main">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>
