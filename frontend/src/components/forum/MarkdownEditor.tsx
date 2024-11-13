import { useState } from 'react'
import { MarkdownRenderer } from './MarkdownRenderer'

interface MarkdownEditorProps {
  value: string
  onChange: (value: string) => void
  label?: string
}

export function MarkdownEditor({ value, onChange, label }: MarkdownEditorProps) {
  const [tab, setTab] = useState<'write' | 'preview'>('write')

  const tabClass = (active: boolean) =>
    active
      ? 'rounded-t-lg bg-white px-3 py-1.5 text-sm font-semibold text-slate-900'
      : 'rounded-t-lg px-3 py-1.5 text-sm font-medium text-slate-500 hover:text-slate-800'

  return (
    <div>
      {label && <span className="mb-1 block text-sm font-medium text-slate-700">{label}</span>}
      <div className="flex gap-1 border-b border-slate-300 bg-slate-100 px-2 pt-2">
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
      {tab === 'write' ? (
        <textarea
          value={value}
          onChange={(event) => onChange(event.target.value)}
          rows={8}
          placeholder={'Write in Markdown…\n\n```java\n// your code\n```'}
          className="w-full rounded-b-lg border border-t-0 border-slate-300 bg-white px-3 py-2 font-mono text-sm outline-none focus:border-blue-500"
        />
      ) : (
        <div className="min-h-32 rounded-b-lg border border-t-0 border-slate-300 bg-white px-3 py-2">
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
