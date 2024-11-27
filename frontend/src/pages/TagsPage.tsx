import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { getTags } from '../api/tags'
import type { Tag } from '../api/types'
import { useToast } from '../context/ToastContext'

export function TagsPage() {
  const { showToast } = useToast()
  const [tags, setTags] = useState<Tag[]>([])
  const [loading, setLoading] = useState(true)
  const [filter, setFilter] = useState('')

  useEffect(() => {
    let cancelled = false
    getTags()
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
  }, [])

  const visible = tags.filter((tag) =>
    `${tag.name} ${tag.slug} ${tag.description ?? ''}`.toLowerCase().includes(filter.trim().toLowerCase()),
  )

  return (
    <div>
      <h1 className="text-2xl font-bold text-slate-900">Tags</h1>
      <p className="mt-1 text-sm text-slate-500">
        Subjects and topics students use to tag their doubts. Pick a tag to see its questions.
      </p>

      <input
        value={filter}
        onChange={(event) => setFilter(event.target.value)}
        placeholder="Filter tags…"
        aria-label="Filter tags"
        className="mt-4 w-full max-w-md rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
      />

      {loading ? (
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
                {tag.questionCount} {tag.questionCount === 1 ? 'question' : 'questions'}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
