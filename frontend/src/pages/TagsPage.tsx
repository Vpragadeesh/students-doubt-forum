import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { getTags } from '../api/tags'
import type { Tag } from '../api/types'
import { useToast } from '../context/ToastContext'

const SORT_TABS = [
  { key: 'popular', label: 'Popular' },
  { key: 'name', label: 'Name' },
  { key: 'new', label: 'New' },
] as const

function activityText(tag: Tag): string {
  const parts: string[] = []
  if (tag.questionsToday > 0) parts.push(`${tag.questionsToday} asked today`)
  if (tag.questionsThisWeek > 0) parts.push(`${tag.questionsThisWeek} this week`)
  if (tag.questionsThisMonth > 0) parts.push(`${tag.questionsThisMonth} this month`)
  if (tag.questionsThisYear > 0) parts.push(`${tag.questionsThisYear} this year`)
  return parts.join(' · ')
}

export function TagsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { showToast } = useToast()
  const sort = searchParams.get('sort') ?? 'popular'

  const [tags, setTags] = useState<Tag[]>([])
  const [loading, setLoading] = useState(true)
  const [filter, setFilter] = useState('')

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    getTags(sort)
      .then((data) => {
        if (!cancelled) setTags(data)
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load tags'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sort])

  const visible = tags.filter((tag) =>
    `${tag.name} ${tag.slug} ${tag.description ?? ''}`.toLowerCase().includes(filter.trim().toLowerCase()),
  )

  return (
    <div>
      <h1 className="text-2xl font-bold text-slate-900">Tags</h1>
      <p className="mt-1 max-w-2xl text-sm text-slate-500">
        A tag is a label for a subject or topic, like DSA or DBMS. Tagging your doubt
        well helps classmates who are stuck on the same topic find it — and helps
        the right people answer it.
      </p>

      <div className="mt-4 flex flex-wrap items-center gap-3">
        <input
          value={filter}
          onChange={(event) => setFilter(event.target.value)}
          placeholder="Filter by tag name…"
          aria-label="Filter by tag name"
          className="w-full max-w-md rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
        />
        <div className="flex gap-1" role="tablist" aria-label="Sort tags">
          {SORT_TABS.map((tab) => (
            <button
              key={tab.key}
              type="button"
              role="tab"
              aria-selected={sort === tab.key}
              onClick={() =>
                setSearchParams(tab.key === 'popular' ? {} : { sort: tab.key })
              }
              className={
                sort === tab.key
                  ? 'rounded-md bg-slate-900 px-3 py-1.5 text-sm font-semibold text-white'
                  : 'rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-600 hover:border-slate-400'
              }
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {loading && tags.length === 0 ? (
        <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {[0, 1, 2].map((index) => (
            <div key={index} className="h-32 animate-pulse rounded-lg bg-slate-200" />
          ))}
        </div>
      ) : visible.length === 0 ? (
        <p className="mt-6 text-sm text-slate-500">No tags match your filter.</p>
      ) : (
        <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {visible.map((tag) => (
            <div key={tag.id} className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
              <Link
                to={`/?tags=${encodeURIComponent(tag.slug)}`}
                className="inline-block rounded bg-sky-100 px-2 py-1 text-sm font-semibold text-sky-900 hover:bg-sky-200"
              >
                {tag.name}
              </Link>
              <p className="mt-2 min-h-10 text-sm text-slate-600">
                {tag.description ?? 'Student questions tagged with this subject.'}
              </p>
              <p className="mt-2 text-xs text-slate-400">
                {tag.questionCount.toLocaleString()}{' '}
                {tag.questionCount === 1 ? 'question' : 'questions'}
                {activityText(tag) && (
                  <>
                    {' · '}
                    <Link
                      to={`/?tags=${encodeURIComponent(tag.slug)}`}
                      className="text-blue-700 hover:underline"
                    >
                      {activityText(tag)}
                    </Link>
                  </>
                )}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
