import { createRouter, createWebHistory } from 'vue-router'
import ChatView from '../views/ChatView.vue'
import LoginView from '../views/LoginView.vue'
import AdminLayout from '../views/admin/AdminLayout.vue'

declare module 'vue-router' {
  interface RouteMeta {
    dynamic?: boolean
    title?: string
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/chat' },
    { path: '/chat', name: 'chat', component: ChatView },
    { path: '/login', name: 'login', component: LoginView },
    {
      path: '/admin',
      name: 'admin',
      component: AdminLayout,
      redirect: '/admin/console',
      children: [
        {
          path: 'rag/chunks/:docId',
          name: 'rag-chunks',
          component: () => import('../views/admin/pages/RagChunkView.vue'),
          meta: { title: '切片内容' },
        },
      ],
    },
  ],
})

export default router
