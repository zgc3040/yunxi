import DOMPurify from 'dompurify';
import hljs from 'highlight.js/lib/core';
import bash from 'highlight.js/lib/languages/bash';
import css from 'highlight.js/lib/languages/css';
import java from 'highlight.js/lib/languages/java';
import javascript from 'highlight.js/lib/languages/javascript';
import json from 'highlight.js/lib/languages/json';
import markdown from 'highlight.js/lib/languages/markdown';
import python from 'highlight.js/lib/languages/python';
import sql from 'highlight.js/lib/languages/sql';
import typescript from 'highlight.js/lib/languages/typescript';
import xml from 'highlight.js/lib/languages/xml';
import { marked, Renderer } from 'marked';
import 'highlight.js/styles/github.css';

function escapeHtml(value: string) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

const renderer = new Renderer();

hljs.registerLanguage('bash', bash);
hljs.registerLanguage('css', css);
hljs.registerLanguage('html', xml);
hljs.registerLanguage('java', java);
hljs.registerLanguage('javascript', javascript);
hljs.registerLanguage('js', javascript);
hljs.registerLanguage('json', json);
hljs.registerLanguage('markdown', markdown);
hljs.registerLanguage('md', markdown);
hljs.registerLanguage('python', python);
hljs.registerLanguage('py', python);
hljs.registerLanguage('sql', sql);
hljs.registerLanguage('typescript', typescript);
hljs.registerLanguage('ts', typescript);
hljs.registerLanguage('vue', xml);
hljs.registerLanguage('xml', xml);

// 改造点：代码块在 Markdown 解析阶段接入 highlight.js，再交给 DOMPurify 做安全过滤。
renderer.code = ({ text, lang }) => {
  const language = String(lang || '').trim();
  const hasLanguage = language && hljs.getLanguage(language);
  const highlighted = hasLanguage
    ? hljs.highlight(text, { language }).value
    : hljs.highlightAuto(text).value;
  const className = hasLanguage ? ` class="language-${escapeHtml(language)}"` : '';
  return `<pre><code${className}>${highlighted}</code></pre>`;
};

marked.use({
  gfm: true,
  breaks: true,
  renderer
});

function parseAndSanitizeMarkdown(source: string) {
  const unsafeHtml = marked.parse(source, { async: false }) as string;
  // 改造点：所有 v-html 内容必须先经过 DOMPurify，避免 XSS 注入。
  return DOMPurify.sanitize(unsafeHtml, {
    USE_PROFILES: { html: true }
  });
}

export function renderMarkdown(content?: string | null) {
  const source = content || '';
  if (!source.trim()) {
    return '';
  }
  return parseAndSanitizeMarkdown(source);
}

export function markdownToPlainText(content?: string | null) {
  const container = document.createElement('div');
  container.innerHTML = renderMarkdown(content);
  return container.innerText.trim();
}
