import DOMPurify from 'dompurify'
import { marked } from 'marked'

marked.setOptions({
  gfm: true,
  breaks: true,
})

/** 把助手回复里的 Markdown 转成可安全插入页面的 HTML */
export function renderMarkdown(text: string) {
  const source = text?.trim() ? text : ''
  const html = marked.parse(source, { async: false }) as string
  return DOMPurify.sanitize(html, {
    USE_PROFILES: { html: true },
  })
}
