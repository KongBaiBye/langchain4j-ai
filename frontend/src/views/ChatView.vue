<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { streamQuestion } from '../api/client'
import { token } from '../auth/token'

interface Turn {
  role: 'user' | 'assistant'
  text: string
}

const router = useRouter()
const message = ref('')
const memoryId = crypto.randomUUID()
const pending = ref(false)
const turns = ref<Turn[]>([])
const scroller = ref<HTMLElement | null>(null)

function enterAdmin() {
  void router.push(token.value ? '/admin/console' : '/login')
}

async function send() {
  const text = message.value.trim()
  if (!text || pending.value) {
    return
  }
  turns.value.push({ role: 'user', text })
  const answer: Turn = { role: 'assistant', text: '' }
  turns.value.push(answer)
  message.value = ''
  pending.value = true
  await scrollToEnd()
  try {
    await streamQuestion(text, memoryId, (tokenPart) => {
      answer.text += tokenPart
      void scrollToEnd()
    })
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '发送失败')
    if (!answer.text) {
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
    <aside class="spine"><span class="mark">KB</span></aside>
    <el-container>
    <el-header class="chat-header">
      <div class="brand-lockup">
        <div>
          <strong>AI 知识库</strong>
          <span>直接提问，这一页会记住上下文</span>
        </div>
      </div>
      <el-button type="primary" @click="enterAdmin">{{ token ? '进入后台' : '登录' }}</el-button>
    </el-header>
    <el-main class="chat-main">
      <section class="chat-column">
        <div ref="scroller" class="transcript">
          <div v-if="turns.length === 0" class="welcome">
            <h1>有什么想问的</h1>
            <p>回答会逐段返回，这一页会记住上下文。</p>
          </div>
          <article v-for="(turn, index) in turns" :key="index" class="turn" :class="turn.role">
            <span class="who">{{ turn.role === 'user' ? '我' : '知识库' }}</span>
            <p class="bubble">{{ turn.text }}</p>
          </article>
        </div>
        <div class="composer">
          <el-input
            v-model="message"
            type="textarea"
            :rows="3"
            resize="none"
            placeholder="输入问题，Enter 发送，Shift + Enter 换行"
            @keydown="onKeydown"
          />
          <el-button type="primary" :loading="pending" :disabled="!message.trim()" @click="send">发送</el-button>
        </div>
      </section>
    </el-main>
    </el-container>
  </div>
</template>
