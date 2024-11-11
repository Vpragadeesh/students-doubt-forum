import type { Tag } from '../../api/types'

interface TagFilterBarProps {
  tags: Tag[]
  selected: string[]
  onChange: (next: string[]) => void
}

export function TagFilterBar({ tags, selected, onChange }: TagFilterBarProps) {
  const toggle = (slug: string) => {
    if (selected.includes(slug)) {
      onChange(selected.filter((item) => item !== slug))
    } else {
      onChange([...selected, slug])
    }
  }

  return (
    <div className="flex flex-wrap items-center gap-2">
      {tags.map((tag) => {
        const active = selected.includes(tag.slug)
        return (
          <button
            key={tag.id}
            type="button"
            onClick={() => toggle(tag.slug)}
            className={
              active
                ? 'rounded-full bg-blue-600 px-3 py-1 text-sm font-medium text-white'
                : 'rounded-full border border-slate-300 bg-white px-3 py-1 text-sm text-slate-700 hover:border-blue-400 hover:text-blue-700'
            }
          >
            {tag.name}
          </button>
        )
      })}
      {selected.length > 0 && (
        <button
          type="button"
          onClick={() => onChange([])}
          className="rounded-full px-3 py-1 text-sm font-medium text-red-600 hover:bg-red-50"
        >
          Clear
        </button>
      )}
    </div>
  )
}
