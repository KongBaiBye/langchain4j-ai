<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import type { MenuNode } from '../../../api/types'
import { menus, profile } from '../../../auth/session'

const route = useRoute()
const name = computed(() => profile.value?.nickName || profile.value?.userName || '管理员')
const entries = computed(() => pages(menus.value).filter((item) => route.path !== `/admin/${item.path}`))

function pages(nodes: MenuNode[]): MenuNode[] {
  return nodes.flatMap((node) => {
    if (node.menuType === 'C' && node.path) {
      return [node]
    }
    return pages(node.children ?? [])
  })
}
</script>

<template>
  <section class="console-home">
    <h1>{{ name }}</h1>
    <p v-if="entries.length === 0">当前账号还没有可打开的菜单。</p>
    <template v-else>
      <p>选择要处理的内容。</p>
      <ul class="console-links">
        <li v-for="item in entries" :key="item.menuId">
          <RouterLink :to="`/admin/${item.path}`">{{ item.menuName }}</RouterLink>
        </li>
      </ul>
    </template>
  </section>
</template>
