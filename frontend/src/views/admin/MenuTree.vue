<script setup lang="ts">
import type { MenuNode } from '../../api/types'

defineProps<{
  nodes: MenuNode[]
}>()

const icons: Record<string, string> = {
  console: 'M2.5 2.5h4.2v4.2H2.5zM9.3 2.5h4.2v4.2H9.3zM2.5 9.3h4.2v4.2H2.5zM9.3 9.3h4.2v4.2H9.3z',
  system: 'M2.5 4h11M2.5 8h11M2.5 12h11M5.5 2.8v2.4M10.5 6.8v2.4M7 10.8v2.4',
  user: 'M8 8.4a2.3 2.3 0 1 0 0-4.6 2.3 2.3 0 0 0 0 4.6zM3.6 13.4c.7-2.1 2.4-3.2 4.4-3.2s3.7 1.1 4.4 3.2',
  role: 'M8 2.4 12.5 4v4.2c0 2.6-1.8 4.4-4.5 5.4C5.3 12.6 3.5 10.8 3.5 8.2V4z',
  menu: 'M2.5 4.2h11M2.5 8h11M2.5 11.8h7',
  oss: 'M4 2.4h5.2L12.6 6v7.6H4zM9 2.6V6h3.4',
  rag: 'M3 3.2h3.8c.7 0 1.2.6 1.2 1.3V13c0-.7-.5-1.1-1.2-1.1H3zM13 3.2H9.2c-.7 0-1.2.6-1.2 1.3V13c0-.7.5-1.1 1.2-1.1H13z',
  default: 'M3.2 3.2h9.6v9.6H3.2z',
}

function iconPath(node: MenuNode) {
  return icons[node.path] || icons.default
}
</script>

<template>
  <template v-for="node in nodes" :key="node.menuId">
    <el-sub-menu v-if="node.menuType === 'M'" :index="'dir-' + node.menuId">
      <template #title>
        <span class="menu-entry">
          <svg class="menu-icon" viewBox="0 0 16 16" aria-hidden="true">
            <path :d="iconPath(node)" />
          </svg>
          <span>{{ node.menuName }}</span>
        </span>
      </template>
      <MenuTree :nodes="node.children" />
    </el-sub-menu>
    <el-menu-item v-else-if="node.menuType === 'C'" :index="'/admin/' + node.path">
      <span class="menu-entry">
        <svg class="menu-icon" viewBox="0 0 16 16" aria-hidden="true">
          <path :d="iconPath(node)" />
        </svg>
        <span>{{ node.menuName }}</span>
      </span>
    </el-menu-item>
  </template>
</template>
