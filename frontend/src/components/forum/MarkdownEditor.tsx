import { useRef, useState } from 'react'
import { MarkdownRenderer } from './MarkdownRenderer'

interface MarkdownEditorProps {
  value: string
  onChange: (value: string) => void
  label?: string
}

export function MarkdownEditor({ value, onChange, label }: MarkdownEditorProps) {
  const [tab, setTab] = useState<'write' | 'preview'>('write')
  const textareaRef = useRef<HTMLTextAreaElement>(null)

  const tabClass = (active: boolean) =>
    active
      ? 'rounded-md bg-white px-3 py-1 text-sm font-semibold text-slate-900 shadow-sm'
      : 'rounded-md px-3 py-1 text-sm font-medium text-slate-500 hover:text-slate-800'

  const applyWrap = (before: string, after: string, placeholder: string) => {
    const textarea = textareaRef.current
    if (!textarea) return
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const selected = value.slice(start, end) || placeholder
    const next = value.slice(0, start) + before + selected + after + value.slice(end)
    onChange(next)
    requestAnimationFrame(() => {
      textarea.focus()
      textarea.setSelectionRange(start + before.length, start + before.length + selected.length)
    })
  }

  const insertAtCursor = (text: string) => {
    const textarea = textareaRef.current
    if (!textarea) return
    const start = textarea.selectionStart
    const next = value.slice(0, start) + text + value.slice(start)
    onChange(next)
    requestAnimationFrame(() => {
      textarea.focus()
      textarea.setSelectionRange(start + text.length, start + text.length)
    })
  }

  const toolbarButtonClass =
    'rounded px-2 py-1 text-sm font-semibold text-slate-700 hover:bg-slate-200'

  return (
    <div>
      {label && <span className="mb-1 block text-sm font-medium text-slate-700">{label}</span>}
      <div className="flex flex-wrap items-center gap-1 rounded-t-lg border border-b-0 border-slate-300 bg-slate-100 px-2 py-1.5">
        <div className="flex gap-1">
          <button type="button" className={tabClass(tab === 'write')} onClick={() => setTab('write')}>
            Write
          </button>
          <button
            type="button"
            className={tabClass(tab === 'preview')}
            onClick={() => setTab('preview')}
          >
            Preview
          </button>
        </div>
        <span className="mx-1 hidden h-5 w-px bg-slate-300 sm:block" />
        <div className="flex flex-wrap items-center gap-0.5" aria-label="Formatting">
          <button
            type="button"
            title="Bold"
            className={toolbarButtonClass}
            onClick={() => applyWrap('**', '**', 'bold text')}
          >
            B
          </button>
          <button
            type="button"
            title="Inline code"
            className={toolbarButtonClass}
            onClick={() => applyWrap('`', '`', 'code')}
          >
            {'</>'}
          </button>
          <button
            type="button"
            title="Code block"
            className={toolbarButtonClass}
            onClick={() => insertAtCursor('\n```java\n// your code\n```\n')}
          >
            Code block
          </button>
          <button
            type="button"
            title="Link"
            className={toolbarButtonClass}
            onClick={() => applyWrap('[', '](https://example.com)', 'link text')}
          >
            Link
          </button>
          <button
            type="button"
            title="Bullet list"
            className={toolbarButtonClass}
            onClick={() => insertAtCursor('\n- first point\n- second point\n')}
          >
            List
          </button>
          <button
            type="button"
            title="Heading"
            className={toolbarButtonClass}
            onClick={() => insertAtCursor('\n## Heading\n')}
          >
            H2
          </button>
        </div>
      </div>
      {tab === 'write' ? (
        <textarea
          ref={textareaRef}
          value={value}
          onChange={(event) => onChange(event.target.value)}
          rows={8}
          placeholder={'Write in Markdown…\n\n```java\n// your code\n```'}
          className="w-full rounded-b-lg border border-slate-300 bg-white px-3 py-2 font-mono text-sm outline-none focus:border-blue-500"
        />
      ) : (
        <div className="min-h-32 rounded-b-lg border border-slate-300 bg-white px-3 py-2">
          {value.trim() ? (
            <MarkdownRenderer content={value} />
          ) : (
            <p className="text-sm text-slate-400">Nothing to preview yet.</p>
          )}
        </div>
      )}
    </div>
  )
}
