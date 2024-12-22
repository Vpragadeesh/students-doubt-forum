import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { listQuestions } from '../api/questions'
import { getTags } from '../api/tags'
import type { Page, QuestionListItem, Tag } from '../api/types'
import { AskQuestionModal } from '../components/forum/AskQuestionModal'
import { HotQuestionsWidget } from '../components/forum/HotQuestionsWidget'
import { LeaderboardWidget } from '../components/forum/LeaderboardWidget'
import { QuestionCard } from '../components/forum/QuestionCard'
import { TagFilterBar } from '../components/forum/TagFilterBar'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

const TABS = [
  { key: 'newest', label: 'Newest' },
  { key: 'active', label: 'Active' },
  { key: 'votes', label: 'Most voted' },
  { key: 'unanswered', label: 'Unanswered' },
] as const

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
  const course = searchParams.get('course') ?? ''
  const semester = searchParams.get('semester') ?? ''
  const sort = searchParams.get('sort') ?? 'newest'
  const unanswered = searchParams.get('unanswered') === 'true'
  const page = Math.max(0, Number.parseInt(searchParams.get('page') ?? '0', 10) || 0)

  const [questionsPage, setQuestionsPage] = useState<Page<QuestionListItem> | null>(null)
  const [tags, setTags] = useState<Tag[]>([])
  const [loading, setLoading] = useState(true)
  const [searchInput, setSearchInput] = useState(keyword)
  const [courseInput, setCourseInput] = useState(course)
  const [semesterInput, setSemesterInput] = useState(semester)
  const [askOpen, setAskOpen] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    setSearchInput(keyword)
  }, [keyword])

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
    listQuestions({
      tags: selectedTags,
      q: keyword || undefined,
      course: course || undefined,
      semester: semester || undefined,
      unanswered,
      sort,
      page,
      size: 10,
    })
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
  }, [selectedTags.join(','), keyword, course, semester, unanswered, sort, page, refreshKey])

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
    updateParams({
      q: searchInput.trim() || null,
      course: courseInput.trim() || null,
      semester: semesterInput.trim() || null,
      page: null,
    })
  }

  const handleTab = (key: (typeof TABS)[number]['key']) => {
    if (key === 'unanswered') {
      updateParams({ unanswered: 'true', sort: null, page: null })
    } else {
      updateParams({ unanswered: null, sort: key === 'newest' ? null : key, page: null })
    }
  }

  const handleAsk = () => {
    if (!user) {
      navigate('/login')
    } else {
      setAskOpen(true)
    }
  }

  const hasFilters =
    selectedTags.length > 0 || keyword !== '' || course !== '' || semester !== '' || unanswered

  const activeTab = unanswered ? 'unanswered' : sort

  return (
    <div className="flex flex-col gap-6 lg:flex-row">
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h1 className="text-2xl font-bold text-slate-900">
            {unanswered ? 'Unanswered questions' : 'All questions'}
            {questionsPage && (
              <span className="ml-2 text-base font-normal text-slate-500">
                ({questionsPage.totalElements})
              </span>
            )}
          </h1>
          <button
            type="button"
            onClick={handleAsk}
            className="rounded-md bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700"
          >
            Ask Question
          </button>
        </div>

        <form onSubmit={handleSearch} className="mt-4 grid gap-2 sm:grid-cols-[1fr_140px_120px_auto]">
          <input
            value={searchInput}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search questions…"
            aria-label="Search questions"
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
          <input
            value={courseInput}
            onChange={(event) => setCourseInput(event.target.value)}
            placeholder="Course e.g. CS301"
            aria-label="Course code"
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
          <input
            value={semesterInput}
            onChange={(event) => setSemesterInput(event.target.value)}
            placeholder="Semester e.g. Sem 5"
            aria-label="Semester"
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
          <button
            type="submit"
            className="shrink-0 rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:border-blue-400"
          >
            Search
          </button>
        </form>
        <p className="mt-2 text-xs text-slate-400">
          Tip: filter with <span className="font-mono">tag:dsa</span>,{' '}
          <span className="font-mono">score:&gt;=5</span>,{' '}
          <span className="font-mono">answers:0</span> or{' '}
          <span className="font-mono">isaccepted:yes</span> in the search box.
        </p>

        <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200">
          <div className="flex gap-1" role="tablist" aria-label="Sort questions">
            {TABS.map((tab) => (
              <button
                key={tab.key}
                type="button"
                role="tab"
                aria-selected={activeTab === tab.key}
                onClick={() => handleTab(tab.key)}
                className={
                  activeTab === tab.key
                    ? 'border-b-2 border-orange-600 px-3 py-2 text-sm font-semibold text-slate-900'
                    : 'px-3 py-2 text-sm font-medium text-slate-500 hover:text-slate-800'
                }
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-3">
          <TagFilterBar tags={tags} selected={selectedTags} onChange={handleTagsChange} />
        </div>

        <div className="mt-2 rounded-lg border border-slate-200 bg-white px-2 shadow-sm">
          {loading && !questionsPage ? (
            <div className="space-y-3 py-4">
              {[0, 1, 2].map((index) => (
                <div key={index} className="h-24 animate-pulse rounded-lg bg-slate-200" />
              ))}
            </div>
          ) : questionsPage && questionsPage.totalElements === 0 ? (
            <div className="p-8 text-center">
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
                    setCourseInput('')
                    setSemesterInput('')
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

      <aside className="w-full shrink-0 space-y-4 lg:w-80">
        <LeaderboardWidget />
        <HotQuestionsWidget />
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
