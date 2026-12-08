import DOMPurify from 'dompurify'
import { marked } from 'marked'

marked.setOptions({
  gfm: true,
  breaks: true,
})

/** 把模型常出的松散写法整理成 marked 能识别的块级 Markdown */
export function normalizeMarkdown(text: string) {
  let source = text.replace(/\r\n/g, '\n').replace(/\r/g, '\n')
  // 标题粘在上一句末尾时拆开（前一字符不能是 #，避免把 ## 拆坏）
  source = source.replace(/([^\n#])(#{1,6}\s+)/g, '$1\n\n$2')
  // #标题 / 1.内容 / -内容 补空格
  source = source.replace(/^(#{1,6})([^\s#])/gm, '$1 $2')
  source = source.replace(/^(\d+)\.(\S)/gm, '$1. $2')
  source = source.replace(/^([-*+])(\S)/gm, '$1 $2')
  return source
}

/** 把助手回复里的 Markdown 转成可安全插入页面的 HTML */
export function renderMarkdown(text: string) {
  const source = text?.trim() ? normalizeMarkdown(text) : ''
  const html = marked.parse(source, { async: false }) as string
  return DOMPurify.sanitize(html, {
    USE_PROFILES: { html: true },
  })
}
