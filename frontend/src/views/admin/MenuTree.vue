<script setup lang="ts">
import type { MenuNode } from '../../api/types'

defineProps<{
  nodes: MenuNode[]
}>()
</script>

<template>
  <template v-for="node in nodes" :key="node.menuId">
    <el-sub-menu v-if="node.menuType === 'M'" :index="'dir-' + node.menuId">
      <template #title>{{ node.menuName }}</template>
      <MenuTree :nodes="node.children" />
    </el-sub-menu>
    <el-menu-item v-else-if="node.menuType === 'C'" :index="'/admin/' + node.path">
      {{ node.menuName }}
    </el-menu-item>
  </template>
</template>
