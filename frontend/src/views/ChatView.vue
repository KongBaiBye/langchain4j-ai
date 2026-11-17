<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createSession, listMessages, listSessions } from '../api/chat'
import { streamQuestion } from '../api/client'
import type { ChatSession } from '../api/types'
import { loadProfile, profile } from '../auth/session'
import { token } from '../auth/token'
import { errorText, formatShortTime } from '../lib/text'

interface Turn {
  role: 'user' | 'assistant'
  text: string
}

const router = useRouter()
const displayName = computed(() => profile.value?.nickName || profile.value?.userName || '')
const message = ref('')
const activeId = ref('')
const pending = ref(false)
const creating = ref(false)
const sessions = ref<ChatSession[]>([])
const turns = ref<Turn[]>([])
const scroller = ref<HTMLElement | null>(null)
let loadSeq = 0

onMounted(() => {
  if (!token.value) {
    return
  }
  void loadSessionList()
  if (!profile.value) {
    void loadProfile().catch((exception: unknown) => {
      ElMessage.error(errorText(exception, '用户信息加载失败'))
    })
  }
})

function enterAdmin() {
  void router.push(token.value ? '/admin/console' : { path: '/login', query: { redirect: '/admin/console' } })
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
      ElMessage.error(errorText(exception, '历史消息加载失败'))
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
              <button
                type="button"
                class="session-item"
                :class="{ active: session.memoryId === activeId }"
                @click="openSession(session.memoryId)"
              >
                <svg class="side-icon" viewBox="0 0 16 16" aria-hidden="true">
                  <path d="M3 3.5h10v7H6.2L3 12.8z" />
                </svg>
                <span class="session-copy">
                  <strong>{{ session.title }}</strong>
                  <span>{{ formatShortTime(session.updateTime) }}</span>
                </span>
              </button>
            </li>
          </ul>
        </div>
      </template>
      <div v-else class="session-guest">
        <p>登录后可以新建会话，并在这里看到历史记录。</p>
      </div>
      <footer class="session-foot">
        <button type="button" class="side-link" @click="enterAdmin">进入后台</button>
        <div v-if="token && displayName" class="session-user">
          <span class="avatar">{{ displayName.slice(0, 1) }}</span>
          <strong>{{ displayName }}</strong>
        </div>
        <button v-else-if="!token" type="button" class="side-link" @click="goLogin">登录</button>
      </footer>
    </aside>
    <section class="chat-stage">
      <div ref="scroller" class="transcript">
        <div class="transcript-inner">
          <div v-if="turns.length === 0" class="welcome">
            <h1>有什么想问的</h1>
            <p v-if="token">新建会话后提问，这条会话会留在左侧。</p>
            <p v-else>登录后可以新建会话，并接着上次的内容聊。</p>
          </div>
          <article v-for="(turn, index) in turns" :key="index" class="turn" :class="turn.role">
            <span v-if="turn.role === 'assistant'" class="turn-mark">KB</span>
            <p class="bubble">
              {{ turn.text }}<span v-if="pending && index === turns.length - 1 && turn.role === 'assistant'" class="caret"></span>
            </p>
            <span v-if="turn.role === 'user'" class="turn-mark">{{ displayName.slice(0, 1) || '我' }}</span>
          </article>
        </div>
      </div>
      <div class="composer-bar">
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
      </div>
    </section>
  </div>
</template>
