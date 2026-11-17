export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export async function streamQuestion(
  message: string,
  memoryId: string,
  onToken: (token: string) => void,
) {
  const response = await fetch('/api/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    },
    body: JSON.stringify({ message, memoryId }),
  })
  if (!response.ok || !response.body) {
    throw new Error(await readError(response))
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) {
      break
    }
    buffer += decoder.decode(value, { stream: true })
    const chunks = buffer.split('\n\n')
    buffer = chunks.pop() ?? ''
    for (const chunk of chunks) {
      const token = readEventData(chunk)
      if (token) {
        onToken(token)
      }
    }
  }
  const tail = readEventData(buffer)
  if (tail) {
    onToken(tail)
  }
}

function readEventData(chunk: string) {
  const data = chunk
    .split('\n')
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).replace(/^ /, ''))
    .join('\n')
  return data === '[DONE]' ? '' : data
}

async function readError(response: Response) {
  try {
    const body = (await response.json()) as ApiResponse<unknown>
    return body.message || '请求失败'
  } catch {
    return '请求失败'
  }
}
