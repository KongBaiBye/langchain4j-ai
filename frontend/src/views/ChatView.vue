<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createSession, deleteSession, listGuestMessages, listMessages, listSessions } from '../api/chat'
import { streamQuestion } from '../api/client'
import type { ChatSession } from '../api/types'
import { safePath } from '../auth/path'
import { loadProfile, login, logout, profile } from '../auth/session'
import { token } from '../auth/token'
import { renderMarkdown } from '../lib/markdown'
import { groupSources, parseSourcesToken, splitSources, type ChatSource } from '../lib/sources'
import { errorText } from '../lib/text'

interface Turn {
  role: 'user' | 'assistant'
  text: string
  sources?: ChatSource[]
}

const GUEST_KEY = 'guest-chat-id'
const GUEST_ID = /^guest-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

const router = useRouter()
const route = useRoute()
const displayName = computed(() => profile.value?.nickName || profile.value?.userName || '')
const message = ref('')
const activeId = ref('')
const pending = ref(false)
const creating = ref(false)
const loginOpen = ref(false)
const loggingIn = ref(false)
const userName = ref('admin')
const password = ref('admin123')
const sessions = ref<ChatSession[]>([])
const turns = ref<Turn[]>([])
const scroller = ref<HTMLElement | null>(null)
const historyReady = ref(Boolean(token.value))
const suggestions = ['Java 命名规范是什么', 'JDK 最低版本要求', '如何配置知识库检索', '这条会话会留在哪里']
let loadSeq = 0
let loginRedirect = ''

const isEmpty = computed(() => turns.value.length === 0)

function useSuggestion(text: string) {
  if (!activeId.value || pending.value || !historyReady.value) {
    return
  }
  message.value = text
  void send()
}

onMounted(() => {
  if (route.query.login === '1' && !token.value) {
    loginOpen.value = true
  }
  if (!token.value) {
    activeId.value = browserGuestId()
    void loadGuestTurns()
    return
  }
  const next = route.query.login === '1' ? safePath(route.query.redirect, '') : ''
  if (route.query.login === '1') {
    void router.replace(next.startsWith('/admin') ? next : { path: '/chat' })
  }
  void loadSessionList()
  if (!profile.value) {
    void loadProfile().catch((exception: unknown) => {
      ElMessage.error(errorText(exception, '用户信息加载失败'))
    })
  }
})

function enterAdmin() {
  void router.push('/admin/console')
}

function onAccountCommand(command: string) {
  if (command === 'admin') {
    enterAdmin()
    return
  }
  if (command === 'logout') {
    void logout()
  }
}

function goLogin() {
  loginOpen.value = true
}

function onLoginClosed() {
  password.value = 'admin123'
  const next = loginRedirect
  loginRedirect = ''
  if (next.startsWith('/admin')) {
    void router.push(next)
    return
  }
  if (route.query.login === '1') {
    void router.replace({ path: '/chat' })
  }
}

async function submitLogin() {
  if (loggingIn.value || !userName.value.trim() || !password.value) {
    return
  }
  loggingIn.value = true
  try {
    await login(userName.value.trim(), password.value)
  } catch (exception) {
    ElMessage.error(errorText(exception, '登录失败'))
    return
  } finally {
    loggingIn.value = false
  }
  loginRedirect = safePath(route.query.redirect, '')
  loginOpen.value = false
  try {
    await loadProfile()
  } catch (exception) {
    ElMessage.error(errorText(exception, '用户信息加载失败'))
  }
  activeId.value = ''
  turns.value = []
  loadSeq += 1
  historyReady.value = true
  await loadSessionList()
}

function browserGuestId() {
  const saved = localStorage.getItem(GUEST_KEY)
  if (saved && GUEST_ID.test(saved)) {
    return saved
  }
  const created = `guest-${crypto.randomUUID()}`
  localStorage.setItem(GUEST_KEY, created)
  return created
}

async function loadGuestTurns() {
  const memoryId = activeId.value
  const seq = ++loadSeq
  try {
    const history = await listGuestMessages(memoryId)
    if (seq !== loadSeq) {
      return
    }
    turns.value = history.map((item) => toTurn(item.role, item.text))
    await scrollToEnd()
  } catch (exception) {
    if (seq === loadSeq) {
      ElMessage.error(errorText(exception, '历史消息加载失败'))
    }
  } finally {
    if (seq === loadSeq) {
      historyReady.value = true
    }
  }
}

async function loadSessionList() {
  try {
    sessions.value = await listSessions()
    if (!activeId.value && sessions.value.length > 0) {
      await openSession(sessions.value[0].memoryId)
    }
  } catch (exception) {
    ElMessage.error(errorText(exception, '会话加载失败'))
  }
}

async function startSession() {
  if (creating.value || pending.value) {
    return
  }
  creating.value = true
  try {
    const created = await createSession()
    sessions.value = [created, ...sessions.value.filter((item) => item.memoryId !== created.memoryId)]
    activeId.value = created.memoryId
    turns.value = []
    loadSeq += 1
  } catch (exception) {
    ElMessage.error(errorText(exception, '新建会话失败'))
  } finally {
    creating.value = false
  }
}

async function removeSession(session: ChatSession) {
  if (pending.value && session.memoryId === activeId.value) {
    ElMessage.warning('这条会话还在回答，稍后再删')
    return
  }
  try {
    await ElMessageBox.confirm(`删除会话「${session.title}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteSession(session.memoryId)
    const wasActive = session.memoryId === activeId.value
    sessions.value = sessions.value.filter((item) => item.memoryId !== session.memoryId)
    if (!wasActive) {
      return
    }
    loadSeq += 1
    activeId.value = ''
    turns.value = []
    if (sessions.value.length > 0) {
      await openSession(sessions.value[0].memoryId)
    }
  } catch (exception) {
    ElMessage.error(errorText(exception, '删除失败'))
  }
}

async function openSession(memoryId: string) {
  if (pending.value || memoryId === activeId.value) {
    return
  }
  const seq = ++loadSeq
  activeId.value = memoryId
  try {
    const history = await listMessages(memoryId)
    if (seq !== loadSeq) {
      return
    }
    turns.value = history.map((item) => toTurn(item.role, item.text))
    await scrollToEnd()
  } catch (exception) {
    if (seq === loadSeq) {
      ElMessage.error(errorText(exception, '历史消息加载失败'))
    }
  }
}

/** 历史消息转成气泡；助手消息拆出「来源」标记 */
function toTurn(role: 'user' | 'assistant', text: string): Turn {
  if (role !== 'assistant') {
    return { role, text }
  }
  const split = splitSources(text)
  return { role, text: split.text, sources: split.sources }
}

async function send() {
  const text = message.value.trim()
  if (!text || pending.value || !activeId.value) {
    return
  }
  loadSeq += 1
  const current = token.value ? sessions.value.find((item) => item.memoryId === activeId.value) : undefined
  if (current) {
    if (current.title === '新会话') {
      current.title = text.replace(/\s+/g, ' ').slice(0, 30)
    }
    sessions.value = [current, ...sessions.value.filter((item) => item.memoryId !== current.memoryId)]
  }
  turns.value.push({ role: 'user', text })
  turns.value.push({ role: 'assistant', text: '', sources: [] })
  const answerIndex = turns.value.length - 1
  message.value = ''
  pending.value = true
  await scrollToEnd()
  try {
    await streamQuestion(text, activeId.value, (tokenPart) => {
      const current = turns.value[answerIndex]
      if (!current) {
        return
      }
      const sources = parseSourcesToken(tokenPart)
      if (sources) {
        current.sources = sources
      } else {
        current.text += tokenPart
      }
      void scrollToEnd()
    }, token.value ? '/api/chat' : '/api/chat/guest')
  } catch (exception) {
    ElMessage.error(errorText(exception, '发送失败'))
    if (!turns.value[answerIndex]?.text) {
      turns.value.pop()
    }
  } finally {
    pending.value = false
    await scrollToEnd()
  }
}

async function scrollToEnd() {
  await nextTick()
  scroller.value?.scrollTo({ top: scroller.value.scrollHeight })
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    void send()
  }
}

</script>

<template>
  <div class="chat-shell">
    <aside class="session-pane">
      <div class="session-head">
        <span class="mark">KB</span>
        <strong>知识库</strong>
      </div>
      <template v-if="token">
        <button type="button" class="side-link session-new" :disabled="creating || pending" @click="startSession">
          <svg class="side-icon" viewBox="0 0 16 16" aria-hidden="true">
            <path d="M8 2.5v11M2.5 8h11" />
          </svg>
          新建会话
        </button>
        <div class="session-scroll">
          <p v-if="sessions.length === 0" class="session-empty">还没有会话。新建一个再开始提问。</p>
          <ul v-else class="session-list">
            <li v-for="session in sessions" :key="session.memoryId">
              <div class="session-item" :class="{ active: session.memoryId === activeId }">
                <button type="button" class="session-open" @click="openSession(session.memoryId)">
                  <svg class="side-icon" viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M5.5 3h6.2A1.8 1.8 0 0 1 13.5 4.8v3.4A1.8 1.8 0 0 1 11.7 10H11" />
                    <path d="M2.5 5.8h6.2A1.8 1.8 0 0 1 10.5 7.6v3.4A1.8 1.8 0 0 1 8.7 12.8H5.2L2.5 14.8V7.6A1.8 1.8 0 0 1 4.3 5.8Z" />
                  </svg>
                  <span class="session-copy">
                    <strong>{{ session.title }}</strong>
                  </span>
                </button>
                <button type="button" class="session-delete" :aria-label="`删除${session.title}`" @click="removeSession(session)">
                  <svg class="side-icon" viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M4.5 4.5 11.5 11.5M11.5 4.5 4.5 11.5" />
                  </svg>
                </button>
              </div>
            </li>
          </ul>
        </div>
      </template>
      <div v-else class="session-guest">
        <p>未登录也可以临时聊天。记录只留在这个浏览器，1 小时后清除。</p>
      </div>
      <footer class="session-foot">
        <el-dropdown
          v-if="token && displayName"
          class="session-account"
          trigger="click"
          placement="top-start"
          popper-class="account-popper"
          @command="onAccountCommand"
        >
          <button type="button" class="session-user">
            <span class="avatar">{{ displayName.slice(0, 1) }}</span>
            <strong>{{ displayName }}</strong>
            <svg class="side-icon account-caret" viewBox="0 0 16 16" aria-hidden="true">
              <path d="M4 10 8 6l4 4" />
            </svg>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="admin">进入后台</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <button v-else-if="!token" type="button" class="side-link" @click="goLogin">登录</button>
      </footer>
      <el-dialog v-model="loginOpen" class="login-dialog" title="登录" width="400px" align-center append-to-body @closed="onLoginClosed">
        <el-form class="login-box" label-position="top" @submit.prevent="submitLogin">
          <el-form-item label="账号">
            <el-input v-model="userName" size="large" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="password" size="large" type="password" show-password autocomplete="current-password" />
          </el-form-item>
          <el-button class="login-submit" type="primary" size="large" native-type="submit" :loading="loggingIn" :disabled="!userName.trim() || !password">
            登录
          </el-button>
          <p class="login-hint">默认账号 admin，密码 admin123</p>
        </el-form>
      </el-dialog>
    </aside>
    <section class="chat-stage" :class="{ empty: isEmpty }">
      <div ref="scroller" class="transcript">
        <div class="transcript-inner">
          <div v-if="isEmpty" class="welcome">
            <h1>有什么我能帮你的吗？</h1>
            <p v-if="token">新建会话后提问，这条会话会留在左侧。</p>
            <p v-else>可以直接提问。这次聊天只留在这个浏览器里，1 小时后会清除。</p>
          </div>
          <article v-for="(turn, index) in turns" :key="index" class="turn" :class="turn.role">
            <span v-if="turn.role === 'assistant'" class="turn-mark">KB</span>
            <div v-if="turn.role === 'assistant'" class="bubble markdown">
              <div
                v-if="pending && index === turns.length - 1 && !turn.text"
                class="reply-wait"
                aria-live="polite"
              >
                <span class="reply-wait-bars" aria-hidden="true">
                  <i></i>
                  <i></i>
                  <i></i>
                </span>
                <span>正在查阅资料</span>
              </div>
              <template v-else>
                <div class="markdown-body" v-html="renderMarkdown(turn.text)"></div>
                <div v-if="turn.sources?.length" class="chat-sources">
                  <div class="chat-sources-title">来源</div>
                  <details
                    v-for="(source, sourceIndex) in groupSources(turn.sources)"
                    :key="sourceIndex"
                    class="chat-source"
                  >
                    <summary>
                      {{ source.title }}
                      <span v-if="source.snippets.length > 1" class="chat-source-count">
                        {{ source.snippets.length }} 段
                      </span>
                    </summary>
                    <div class="chat-source-snips">
                      <p v-for="(snippet, snippetIndex) in source.snippets" :key="snippetIndex">
                        <span class="chat-source-index">{{ snippetIndex + 1 }}</span>
                        {{ snippet }}
                      </p>
                    </div>
                  </details>
                </div>
              </template>
            </div>
            <p v-else class="bubble">{{ turn.text }}</p>
            <span v-if="turn.role === 'user'" class="turn-mark">{{ displayName.slice(0, 1) || '我' }}</span>
          </article>
        </div>
      </div>
      <div class="composer-bar">
        <div v-if="isEmpty" class="suggest-row">
          <button
            v-for="item in suggestions"
            :key="item"
            type="button"
            class="suggest-chip"
            :disabled="!activeId || !historyReady || pending"
            @click="useSuggestion(item)"
          >
            {{ item }}
          </button>
        </div>
        <div class="composer">
          <el-input
            v-model="message"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            resize="none"
            :placeholder="activeId ? '发送消息，Enter 发送' : '先新建一个会话'"
            :disabled="!activeId || !historyReady"
            @keydown="onKeydown"
          />
          <el-button type="primary" :loading="pending" :disabled="!activeId || !historyReady || !message.trim()" @click="send">发送</el-button>
        </div>
      </div>
    </section>
  </div>
</template>
