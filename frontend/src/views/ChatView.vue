<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createSession, listMessages, listSessions } from '../api/chat'
import { streamQuestion } from '../api/client'
import type { ChatSession } from '../api/types'
import { token } from '../auth/token'

interface Turn {
  role: 'user' | 'assistant'
  text: string
}

const router = useRouter()
const message = ref('')
const activeId = ref('')
const pending = ref(false)
const creating = ref(false)
const sessions = ref<ChatSession[]>([])
const turns = ref<Turn[]>([])
const scroller = ref<HTMLElement | null>(null)
let loadSeq = 0

onMounted(() => {
  if (token.value) {
    void loadSessionList()
  }
})

function enterAdmin() {
  void router.push(token.value ? '/admin/console' : { path: '/login', query: { redirect: '/chat' } })
}

function goLogin() {
  void router.push({ path: '/login', query: { redirect: '/chat' } })
}

async function loadSessionList() {
  try {
    sessions.value = await listSessions()
    if (!activeId.value && sessions.value.length > 0) {
      await openSession(sessions.value[0].memoryId)
    }
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '会话加载失败')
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
    ElMessage.error(exception instanceof Error ? exception.message : '新建会话失败')
  } finally {
    creating.value = false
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
    turns.value = history.map((item) => ({ role: item.role, text: item.text }))
    await scrollToEnd()
  } catch (exception) {
    if (seq === loadSeq) {
      ElMessage.error(exception instanceof Error ? exception.message : '历史消息加载失败')
    }
  }
}

async function send() {
  const text = message.value.trim()
  if (!text || pending.value || !activeId.value) {
    return
  }
  const current = sessions.value.find((item) => item.memoryId === activeId.value)
  if (current) {
    if (current.title === '新会话') {
      current.title = text.replace(/\s+/g, ' ').slice(0, 30)
    }
    sessions.value = [current, ...sessions.value.filter((item) => item.memoryId !== current.memoryId)]
  }
  turns.value.push({ role: 'user', text })
  turns.value.push({ role: 'assistant', text: '' })
  const answerIndex = turns.value.length - 1
  message.value = ''
  pending.value = true
  await scrollToEnd()
  try {
    await streamQuestion(text, activeId.value, (tokenPart) => {
      const current = turns.value[answerIndex]
      if (current) {
        current.text += tokenPart
      }
      void scrollToEnd()
    })
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '发送失败')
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

function shownText(text: string) {
  const mark = '\n\n请根据以下资料回答：'
  const cut = text.indexOf(mark)
  return cut >= 0 ? text.slice(0, cut) : text
}

function formatTime(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  const hour = `${date.getHours()}`.padStart(2, '0')
  const minute = `${date.getMinutes()}`.padStart(2, '0')
  return `${month}-${day} ${hour}:${minute}`
}
</script>

<template>
  <div class="chat-shell">
    <aside class="session-pane">
      <div class="session-head">
        <span class="mark">KB</span>
        <strong>会话</strong>
      </div>
      <template v-if="token">
        <el-button class="session-new" :loading="creating" @click="startSession">新建会话</el-button>
        <p v-if="sessions.length === 0" class="session-empty">还没有会话。新建一个再开始提问。</p>
        <ul v-else class="session-list">
          <li v-for="session in sessions" :key="session.memoryId">
            <button
              type="button"
              class="session-item"
              :class="{ active: session.memoryId === activeId }"
              @click="openSession(session.memoryId)"
            >
              <strong>{{ session.title }}</strong>
              <span>{{ formatTime(session.updateTime) }}</span>
            </button>
          </li>
        </ul>
      </template>
      <div v-else class="session-guest">
        <p>登录后可以新建会话，并在这里看到历史记录。</p>
        <el-button type="primary" @click="goLogin">登录</el-button>
      </div>
    </aside>
    <el-container>
      <el-header class="chat-header">
        <div class="brand-lockup">
          <div>
            <strong>AI 知识库</strong>
            <span>左侧是你的会话，点开可以接着聊</span>
          </div>
        </div>
        <el-button type="primary" @click="enterAdmin">{{ token ? '进入后台' : '登录' }}</el-button>
      </el-header>
      <el-main class="chat-main">
        <section class="chat-column">
          <div ref="scroller" class="transcript">
            <div v-if="turns.length === 0" class="welcome">
              <h1>有什么想问的</h1>
              <p v-if="token">新建会话后提问，这条会话会留在左侧。</p>
              <p v-else>登录后可以新建会话，并接着上次的内容聊。</p>
            </div>
            <article v-for="(turn, index) in turns" :key="index" class="turn" :class="turn.role">
              <span class="turn-mark">{{ turn.role === 'user' ? '我' : 'KB' }}</span>
              <p class="bubble">
                {{ shownText(turn.text) }}<span v-if="pending && index === turns.length - 1 && turn.role === 'assistant'" class="caret"></span>
              </p>
            </article>
          </div>
          <div class="composer">
            <el-input
              v-model="message"
              type="textarea"
              :autosize="{ minRows: 1, maxRows: 4 }"
              resize="none"
              :placeholder="activeId ? '输入问题，Enter 发送' : '先新建一个会话'"
              :disabled="!token || !activeId"
              @keydown="onKeydown"
            />
            <el-button type="primary" :loading="pending" :disabled="!token || !activeId || !message.trim()" @click="send">发送</el-button>
          </div>
        </section>
      </el-main>
    </el-container>
  </div>
</template>
