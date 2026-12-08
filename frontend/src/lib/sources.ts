/** 单条检索来源 */
export interface ChatSource {
  title: string
  snippet: string
}

/** 同一文档下的多段摘要 */
export interface GroupedSource {
  title: string
  snippets: string[]
}

/** 与后端 SourceMarkers.PREFIX 保持一致 */
const PREFIX = '[[SOURCES]]'

/** 按文档名归并，避免同一 PDF 重复占多行 */
export function groupSources(sources: ChatSource[]): GroupedSource[] {
  const groups: GroupedSource[] = []
  const indexByTitle = new Map<string, number>()
  for (const source of sources) {
    const title = source.title || '知识库资料'
    const existing = indexByTitle.get(title)
    if (existing == null) {
      indexByTitle.set(title, groups.length)
      groups.push({ title, snippets: [source.snippet] })
      continue
    }
    const group = groups[existing]
    if (!group.snippets.includes(source.snippet)) {
      group.snippets.push(source.snippet)
    }
  }
  return groups
}

/** 从流式 token 或历史正文里拆出回答文本与来源 */
export function splitSources(raw: string): { text: string; sources: ChatSource[] } {
  const text = raw ?? ''
  const index = text.indexOf(PREFIX)
  if (index < 0) {
    return { text, sources: [] }
  }
  const body = text.slice(0, index)
  const json = text.slice(index + PREFIX.length).trim()
  return { text: body, sources: parseSourcesJson(json) }
}

/** 识别并解析 SSE 里的来源专用 token；不是来源 token 时返回 null */
export function parseSourcesToken(token: string): ChatSource[] | null {
  if (!token.startsWith(PREFIX)) {
    return null
  }
  return parseSourcesJson(token.slice(PREFIX.length))
}

/** 解析来源 JSON 数组 */
function parseSourcesJson(json: string): ChatSource[] {
  if (!json) {
    return []
  }
  try {
    const rows = JSON.parse(json) as Array<{ title?: string; snippet?: string }>
    if (!Array.isArray(rows)) {
      return []
    }
    return rows
      .map((row) => ({
        title: (row.title || '知识库资料').trim(),
        snippet: (row.snippet || '').trim(),
      }))
      .filter((row) => row.snippet)
  } catch {
    return []
  }
}
