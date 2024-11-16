import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { listQuestions } from '../api/questions'
import { getTags } from '../api/tags'
import type { Page, QuestionListItem, Tag } from '../api/types'
import { AskQuestionModal } from '../components/forum/AskQuestionModal'
import { LeaderboardWidget } from '../components/forum/LeaderboardWidget'
import { QuestionCard } from '../components/forum/QuestionCard'
import { TagFilterBar } from '../components/forum/TagFilterBar'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

export function FeedPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const { showToast } = useToast()

  const selectedTags = (searchParams.get('tags') ?? '')
    .split(',')
    .map((tag) => tag.trim())
    .filter(Boolean)
  const keyword = searchParams.get('q') ?? ''
  const page = Math.max(0, Number.parseInt(searchParams.get('page') ?? '0', 10) || 0)

  const [questionsPage, setQuestionsPage] = useState<Page<QuestionListItem> | null>(null)
  const [tags, setTags] = useState<Tag[]>([])
  const [loading, setLoading] = useState(true)
  const [searchInput, setSearchInput] = useState(keyword)
  const [askOpen, setAskOpen] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    getTags()
      .then((data) => {
        if (!cancelled) setTags(data)
      })
      .catch(() => {
        if (!cancelled) showToast('Could not load subject tags', 'error')
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    listQuestions({ tags: selectedTags, q: keyword || undefined, page, size: 10 })
      .then((data) => {
        if (!cancelled) setQuestionsPage(data)
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load questions'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // selectedTags is a fresh array each render; depend on its joined value.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedTags.join(','), keyword, page, refreshKey])

  const updateParams = (updates: Record<string, string | null>) => {
    const next = new URLSearchParams(searchParams)
    for (const [key, value] of Object.entries(updates)) {
      if (value === null || value === '') {
        next.delete(key)
      } else {
        next.set(key, value)
      }
    }
    setSearchParams(next)
  }

  const handleTagsChange = (nextTags: string[]) => {
    updateParams({ tags: nextTags.length ? nextTags.join(',') : null, page: null })
  }

  const handleSearch = (event: React.FormEvent) => {
    event.preventDefault()
    updateParams({ q: searchInput.trim() || null, page: null })
  }

  const handleAsk = () => {
    if (!user) {
      navigate('/login')
    } else {
      setAskOpen(true)
    }
  }

  const hasFilters = selectedTags.length > 0 || keyword !== ''

  return (
    <div className="flex flex-col gap-6 lg:flex-row">
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-xl font-bold text-slate-900">Questions</h2>
          <button
            type="button"
            onClick={handleAsk}
            className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700"
          >
            Ask a question
          </button>
        </div>

        <form onSubmit={handleSearch} className="mt-4 flex gap-2">
          <input
            value={searchInput}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search questions…"
            className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
          <button
            type="submit"
            className="shrink-0 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:border-blue-400"
          >
            Search
          </button>
        </form>

        <div className="mt-3">
          <TagFilterBar tags={tags} selected={selectedTags} onChange={handleTagsChange} />
        </div>

        <div className="mt-5 space-y-3">
          {loading && !questionsPage ? (
            <>
              {[0, 1, 2].map((index) => (
                <div key={index} className="h-28 animate-pulse rounded-xl bg-slate-200" />
              ))}
            </>
          ) : questionsPage && questionsPage.totalElements === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center">
              <p className="font-medium text-slate-800">No questions found</p>
              <p className="mt-1 text-sm text-slate-500">
                {hasFilters
                  ? 'Try a different search or clear the filters.'
                  : 'Be the first to ask a doubt for your subject.'}
              </p>
              {hasFilters && (
                <button
                  type="button"
                  onClick={() => {
                    setSearchInput('')
                    setSearchParams({})
                  }}
                  className="mt-3 rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700"
                >
                  Clear filters
                </button>
              )}
            </div>
          ) : (
            questionsPage?.content.map((question) => (
              <QuestionCard key={question.id} question={question} />
            ))
          )}
        </div>

        {questionsPage && questionsPage.totalPages > 1 && (
          <div className="mt-5 flex items-center justify-between">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => updateParams({ page: String(page - 1) })}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
            >
              Previous
            </button>
            <span className="text-sm text-slate-600">
              Page {page + 1} of {questionsPage.totalPages}
            </span>
            <button
              type="button"
              disabled={page >= questionsPage.totalPages - 1}
              onClick={() => updateParams({ page: String(page + 1) })}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
            >
              Next
            </button>
          </div>
        )}
      </div>

      <aside className="w-full shrink-0 lg:w-80">
        <LeaderboardWidget />
      </aside>

      <AskQuestionModal
        isOpen={askOpen}
        onClose={() => setAskOpen(false)}
        onSaved={() => {
          setAskOpen(false)
          setRefreshKey((key) => key + 1)
          showToast('Question posted', 'success')
        }}
      />
    </div>
  )
}
