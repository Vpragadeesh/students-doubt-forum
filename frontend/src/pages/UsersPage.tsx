import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { getUsers } from '../api/users'
import type { Page, UserProfile } from '../api/types'
import { useToast } from '../context/ToastContext'

function initials(name: string): string {
  return name
    .split(' ')
    .map((part) => part[0])
    .filter(Boolean)
    .slice(0, 2)
    .join('')
    .toUpperCase()
}

export function UsersPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { showToast } = useToast()
  const keyword = searchParams.get('q') ?? ''
  const sort = searchParams.get('sort') ?? 'reputation'
  const role = searchParams.get('role') ?? ''
  const page = Math.max(0, Number.parseInt(searchParams.get('page') ?? '0', 10) || 0)

  const [usersPage, setUsersPage] = useState<Page<UserProfile> | null>(null)
  const [loading, setLoading] = useState(true)
  const [searchInput, setSearchInput] = useState(keyword)

  useEffect(() => {
    setSearchInput(keyword)
  }, [keyword])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    getUsers({ q: keyword || undefined, sort, role: role || undefined, page, size: 20 })
      .then((data) => {
        if (!cancelled) setUsersPage(data)
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load users'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [keyword, sort, role, page])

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

  return (
    <div>
      <h1 className="text-2xl font-bold text-slate-900">Users</h1>
      <p className="mt-1 text-sm text-slate-500">
        Students and teachers answering doubts across subjects.
      </p>

      <div className="mt-4 flex flex-wrap items-center gap-2">
        <form
          onSubmit={(event) => {
            event.preventDefault()
            updateParams({ q: searchInput.trim() || null, page: null })
          }}
          className="flex gap-2"
        >
          <input
            value={searchInput}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search by name…"
            aria-label="Search users"
            className="w-64 rounded-md border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
          <button
            type="submit"
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:border-blue-400"
          >
            Search
          </button>
        </form>
        <div className="flex gap-1" role="tablist" aria-label="Sort users">
          {(['reputation', 'newest'] as const).map((key) => (
            <button
              key={key}
              type="button"
              role="tab"
              aria-selected={sort === key}
              onClick={() => updateParams({ sort: key === 'reputation' ? null : key, page: null })}
              className={
                sort === key
                  ? 'rounded-md bg-slate-900 px-3 py-1.5 text-sm font-semibold text-white'
                  : 'rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-600 hover:border-slate-400'
              }
            >
              {key === 'reputation' ? 'Top reputation' : 'Newest'}
            </button>
          ))}
        </div>
        <div className="flex gap-1" role="tablist" aria-label="Filter by role">
          {(
            [
              { key: '', label: 'Everyone' },
              { key: 'STUDENT', label: 'Students' },
              { key: 'TEACHER', label: 'Teachers' },
              { key: 'MODERATOR', label: 'Moderators' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.key || 'all'}
              type="button"
              role="tab"
              aria-selected={role === tab.key}
              onClick={() => updateParams({ role: tab.key || null, page: null })}
              className={
                role === tab.key
                  ? 'rounded-md bg-orange-600 px-3 py-1.5 text-sm font-semibold text-white'
                  : 'rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-600 hover:border-orange-400'
              }
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {loading && !usersPage ? (
        <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {[0, 1, 2].map((index) => (
            <div key={index} className="h-24 animate-pulse rounded-lg bg-slate-200" />
          ))}
        </div>
      ) : usersPage && usersPage.totalElements === 0 ? (
        <p className="mt-6 text-sm text-slate-500">No users match your search.</p>
      ) : (
        <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {usersPage?.content.map((user) => (
            <div key={user.id} className="flex gap-3 rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-sky-100 text-sm font-bold text-sky-800">
                {initials(user.name)}
              </div>
              <div className="min-w-0">
                <Link to={`/users/${user.id}`} className="font-semibold text-blue-800 hover:underline">
                  {user.name}
                </Link>
                {user.role === 'TEACHER' && (
                  <span className="ml-1.5 rounded bg-emerald-100 px-1.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                    Teacher
                  </span>
                )}
                {user.role === 'MODERATOR' && (
                  <span className="ml-1.5 rounded bg-violet-100 px-1.5 py-0.5 text-[11px] font-semibold text-violet-700">
                    Moderator
                  </span>
                )}
                <div className="text-sm text-slate-600">
                  <span className="font-bold text-slate-900">{user.reputation}</span> reputation
                </div>
                <div className="text-xs text-slate-500">
                  {user.questionCount} questions · {user.answerCount} answers · {user.acceptedCount} accepted
                </div>
                {user.badges.length > 0 && (
                  <div className="mt-1.5 flex flex-wrap gap-1">
                    {user.badges.slice(0, 3).map((badge) => (
                      <span key={badge} className="rounded-full bg-amber-100 px-2 py-0.5 text-[11px] font-medium text-amber-800">
                        {badge}
                      </span>
                    ))}
                  </div>
                )}
                {user.topTags.length > 0 && (
                  <div className="mt-1.5 flex flex-wrap gap-1">
                    {user.topTags.map((tag) => (
                      <Link
                        key={tag.slug}
                        to={`/?tags=${encodeURIComponent(tag.slug)}`}
                        className="rounded bg-sky-100 px-1.5 py-0.5 text-[11px] font-medium text-sky-900 hover:bg-sky-200"
                      >
                        {tag.name}
                      </Link>
                    ))}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {usersPage && usersPage.totalPages > 1 && (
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
            Page {page + 1} of {usersPage.totalPages}
          </span>
          <button
            type="button"
            disabled={page >= usersPage.totalPages - 1}
            onClick={() => updateParams({ page: String(page + 1) })}
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
