import { useState } from 'react'
import { Link } from 'react-router-dom'
import type { CommentResponse } from '../../api/types'

interface CommentSectionProps {
  comments: CommentResponse[]
  currentUserId: number | null
  onAdd: (bodyMd: string) => Promise<void>
}

export function CommentSection({ comments, currentUserId, onAdd }: CommentSectionProps) {
  const [open, setOpen] = useState(false)
  const [expanded, setExpanded] = useState(false)
  const [body, setBody] = useState('')
  const visibleComments = expanded ? comments : comments.slice(0, 3)
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!body.trim()) return
    setSubmitting(true)
    try {
      await onAdd(body.trim())
      setBody('')
      setOpen(false)
    } catch {
      // The page shows an error toast; keep the form open.
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mt-4 border-t border-slate-200 pt-3">
      {comments.length > 0 && (
        <ul className="space-y-2">
          {visibleComments.map((comment) => (
            <li key={comment.id} className="text-sm text-slate-700">
              <span className="whitespace-pre-wrap">{comment.bodyMd}</span>{' '}
              <span className="text-slate-500">– </span>
              <Link
                to={`/users/${comment.author.id}`}
                className="font-medium text-blue-700 hover:underline"
              >
                {comment.author.name}
              </Link>
              {comment.author.role === 'TEACHER' && (
                <span className="ml-1 rounded bg-emerald-100 px-1.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                  Teacher
                </span>
              )}{' '}
              <span className="text-xs text-slate-400">
                {new Date(comment.createdAt).toLocaleString()}
              </span>
            </li>
          ))}
        </ul>
      )}
      {!expanded && comments.length > 3 && (
        <button
          type="button"
          onClick={() => setExpanded(true)}
          className="mt-2 text-sm font-medium text-blue-700 hover:underline"
        >
          Show {comments.length - 3} more comments
        </button>
      )}

      {currentUserId !== null ? (
        open ? (
          <form onSubmit={handleSubmit} className="mt-3 space-y-2">
            <textarea
              value={body}
              onChange={(event) => setBody(event.target.value)}
              rows={2}
              maxLength={1000}
              placeholder="Add a comment…"
              aria-label="Add a comment"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
            <div className="flex gap-2">
              <button
                type="submit"
                disabled={submitting || !body.trim()}
                className="rounded-lg bg-blue-600 px-3 py-1.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
              >
                {submitting ? 'Posting…' : 'Add comment'}
              </button>
              <button
                type="button"
                onClick={() => setOpen(false)}
                className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
            </div>
          </form>
        ) : (
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="mt-2 text-sm font-medium text-blue-700 hover:underline"
          >
            Add a comment
          </button>
        )
      ) : comments.length === 0 ? (
        <p className="mt-1 text-sm text-slate-400">
          <Link to="/login" className="text-blue-700 hover:underline">Login</Link> to comment.
        </p>
      ) : null}
    </div>
  )
}
