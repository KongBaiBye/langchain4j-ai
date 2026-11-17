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
</script>

<template>
  <el-container class="admin-shell">
    <el-aside class="admin-aside" width="220px">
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
        <div class="admin-user">
          <el-button link @click="router.push('/chat')">进入前台</el-button>
          <span class="avatar">{{ displayName.slice(0, 1) }}</span>
          <span>{{ displayName }}</span>
          <el-button link @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="admin-main">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>
