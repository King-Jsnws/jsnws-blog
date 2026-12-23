import { Marked } from 'marked'
import DOMPurify from 'dompurify'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import typescript from 'highlight.js/lib/languages/typescript'
import java from 'highlight.js/lib/languages/java'
import sql from 'highlight.js/lib/languages/sql'
import bash from 'highlight.js/lib/languages/bash'
import nginx from 'highlight.js/lib/languages/nginx'
import xml from 'highlight.js/lib/languages/xml'
import css from 'highlight.js/lib/languages/css'
import json from 'highlight.js/lib/languages/json'
import yaml from 'highlight.js/lib/languages/yaml'
import python from 'highlight.js/lib/languages/python'
import plaintext from 'highlight.js/lib/languages/plaintext'
import 'highlight.js/styles/github-dark.css'

const LANGUAGES = {
  javascript,
  typescript,
  java,
  sql,
  bash,
  nginx,
  xml,
  css,
  json,
  yaml,
  python,
  plaintext
}

Object.entries(LANGUAGES).forEach(([name, definition]) => hljs.registerLanguage(name, definition))

const escapeHtml = (value) =>
  String(value).replace(/[&<>"']/g, (char) => {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char]
  })

const marked = new Marked({
  gfm: true,
  breaks: true,
  renderer: {
    code(code, infostring) {
      const requestLang = (infostring || '').trim().split(/\s+/)[0] || 'text'
      const language = hljs.getLanguage(requestLang) ? requestLang : 'plaintext'
      const highlighted = language === 'plaintext'
        ? escapeHtml(code)
        : hljs.highlight(code, { language }).value

      return `<div class="md-code">
  <div class="md-code__bar">
    <span class="md-code__lang">${escapeHtml(requestLang)}</span>
    <button type="button" class="md-code__copy">复制</button>
  </div>
  <pre><code class="hljs language-${language}">${highlighted}</code></pre>
</div>`
    },
    link(href, title, text) {
      return `<a href="${escapeHtml(href)}" target="_blank" rel="noopener noreferrer"${
        title ? ` title="${escapeHtml(title)}"` : ''
      }>${text}</a>`
    },
    image(href, title, text) {
      return `<img src="${escapeHtml(href)}" alt="${escapeHtml(text || '')}" loading="lazy"${
        title ? ` title="${escapeHtml(title)}"` : ''
      } />`
    }
  }
})

export function highlightCode(code, lang) {
  const requestLang = (lang || 'text').trim()
  const language = hljs.getLanguage(requestLang) ? requestLang : 'plaintext'
  return {
    language,
    html: language === 'plaintext' ? escapeHtml(code || '') : hljs.highlight(code || '', { language }).value
  }
}

export function renderMarkdown(source) {
  const html = marked.parse(source || '')
  return DOMPurify.sanitize(html, {
    ADD_ATTR: ['target', 'rel', 'loading']
  })
}
