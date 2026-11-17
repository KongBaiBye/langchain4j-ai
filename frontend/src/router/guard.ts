import type { RouteComponent, Router } from 'vue-router'
import type { MenuNode } from '../api/types'
import { safePath } from '../auth/path'
import { loadSession, menus } from '../auth/session'
import { setToken, token } from '../auth/token'

const pages = import.meta.glob('../views/admin/pages/*.vue')

let ready = false

export function installGuard(router: Router) {
  router.beforeEach(async (to) => {
    if (to.path === '/login') {
      if (token.value) {
        return safePath(to.query.redirect, '/chat')
      }
      const query: Record<string, string> = { login: '1' }
      if (typeof to.query.redirect === 'string') {
        query.redirect = to.query.redirect
      }
      return { path: '/chat', query }
    }
    if (!to.path.startsWith('/admin')) {
      return true
    }
    if (!token.value) {
      return { path: '/chat', query: { login: '1', redirect: to.fullPath } }
    }
    if (!ready) {
      try {
        await loadSession()
        mountMenus(router, menus.value)
        ready = true
      } catch {
        setToken('')
        return { path: '/chat', query: { login: '1', redirect: to.fullPath } }
      }
      return to.fullPath
    }
    return true
  })
}

export async function refreshAccess(router: Router) {
  await loadSession()
  mountMenus(router, menus.value)
  ready = true
}

export function mountMenus(router: Router, nodes: MenuNode[]) {
  for (const route of router.getRoutes()) {
    if (route.meta.dynamic && route.name) {
      router.removeRoute(route.name)
    }
  }
  for (const item of flatten(nodes)) {
    if (item.menuType !== 'C' || !item.path || !item.component) {
      continue
    }
    const route = {
      path: item.path,
      name: `menu-${item.menuId}`,
      component: resolve(item.component),
      meta: { dynamic: true, title: item.menuName },
    }
    router.addRoute('admin', route)
  }
}

function resolve(component: string): RouteComponent {
  const loader = pages[`../views/admin/pages/${component}.vue`]
  if (!loader) {
    return () => import('../views/admin/pages/MissingView.vue')
  }
  return loader as RouteComponent
}

function flatten(nodes: MenuNode[]): MenuNode[] {
  return nodes.flatMap((node) => [node, ...flatten(node.children ?? [])])
}
