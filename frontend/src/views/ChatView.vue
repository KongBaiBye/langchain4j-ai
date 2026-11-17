<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { streamQuestion } from '../api/client'

interface Turn {
  role: 'user' | 'assistant'
  text: string
}

const message = ref('')
const memoryId = crypto.randomUUID()
const pending = ref(false)
const error = ref('')
const turns = ref<Turn[]>([])
const scroller = ref<HTMLElement | null>(null)

async function send() {
  const text = message.value.trim()
  if (!text || pending.value) {
    return
  }
  turns.value.push({ role: 'user', text })
  const answer: Turn = { role: 'assistant', text: '' }
  turns.value.push(answer)
  message.value = ''
  error.value = ''
  pending.value = true
  await scrollToEnd()
  try {
    await streamQuestion(text, memoryId, (token) => {
      answer.text += token
      void scrollToEnd()
    })
  } catch (exception) {
    error.value = exception instanceof Error ? exception.message : '发送失败'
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
  <section class="panel chat">
    <div ref="scroller" class="transcript">
      <p v-if="turns.length === 0" class="empty">
        在这里提问。回答会逐段返回，同一页面里的对话会记住上下文。
      </p>
      <article v-for="(turn, index) in turns" :key="index" :class="turn.role">
        <p>{{ turn.text }}</p>
      </article>
    </div>
    <p v-if="error" class="error">{{ error }}</p>
    <form class="composer" @submit.prevent="send">
      <textarea
        v-model="message"
        rows="3"
        placeholder="输入问题，Enter 发送，Shift + Enter 换行"
        @keydown="onKeydown"
      />
      <button type="submit" :disabled="pending || !message.trim()">
        {{ pending ? '思考中' : '发送' }}
      </button>
    </form>
  </section>
</template>
