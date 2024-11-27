import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { getBookmarks } from '../api/users'
import type { Page, QuestionListItem } from '../api/types'
import { QuestionCard } from '../components/forum/QuestionCard'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

export function BookmarksPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const { showToast } = useToast()
  const page = Math.max(0, Number.parseInt(searchParams.get('page') ?? '0', 10) || 0)

  const [bookmarksPage, setBookmarksPage] = useState<Page<QuestionListItem> | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user) {
      navigate('/login', { replace: true })
    }
  }, [user, navigate])

  useEffect(() => {
    if (!user) return
    let cancelled = false
    setLoading(true)
    getBookmarks(page, 10)
      .then((data) => {
        if (!cancelled) setBookmarksPage(data)
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load your bookmarks'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user, page])

  if (!user) {
    return null
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-slate-900">Your bookmarks</h1>
      <p className="mt-1 text-sm text-slate-500">Questions you saved for revision.</p>

      {loading && !bookmarksPage ? (
        <div className="mt-5 space-y-3">
          {[0, 1].map((index) => (
            <div key={index} className="h-24 animate-pulse rounded-lg bg-slate-200" />
          ))}
        </div>
      ) : bookmarksPage && bookmarksPage.totalElements === 0 ? (
        <div className="mt-5 rounded-lg border border-dashed border-slate-300 bg-white p-8 text-center">
          <p className="font-medium text-slate-800">No bookmarks yet</p>
          <p className="mt-1 text-sm text-slate-500">
            Use the Save button on any question to keep it here for revision.
          </p>
        </div>
      ) : (
        <div className="mt-5 rounded-lg border border-slate-200 bg-white px-2 shadow-sm">
          {bookmarksPage?.content.map((question) => (
            <QuestionCard key={question.id} question={question} />
          ))}
        </div>
      )}

      {bookmarksPage && bookmarksPage.totalPages > 1 && (
        <div className="mt-5 flex items-center justify-between">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setSearchParams({ page: String(page - 1) })}
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
          >
            Previous
          </button>
          <span className="text-sm text-slate-600">
            Page {page + 1} of {bookmarksPage.totalPages}
          </span>
          <button
            type="button"
            disabled={page >= bookmarksPage.totalPages - 1}
            onClick={() => setSearchParams({ page: String(page + 1) })}
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
