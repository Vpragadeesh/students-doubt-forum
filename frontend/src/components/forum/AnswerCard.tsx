import { useState } from 'react'
import type { AnswerResponse } from '../../api/types'
import { MarkdownEditor } from './MarkdownEditor'
import { MarkdownRenderer } from './MarkdownRenderer'

interface AnswerCardProps {
  answer: AnswerResponse
  questionAuthorId: number
  currentUserId: number | null
  onUpvote: (answer: AnswerResponse) => void
  onAccept: (answer: AnswerResponse) => void
  onReply: (parent: AnswerResponse, bodyMd: string) => Promise<void>
  depth: number
}

export function AnswerCard({
  answer,
  questionAuthorId,
  currentUserId,
  onUpvote,
  onAccept,
  onReply,
  depth,
}: AnswerCardProps) {
  const [showReply, setShowReply] = useState(false)
  const [replyBody, setReplyBody] = useState('')
  const [replySubmitting, setReplySubmitting] = useState(false)
  const [upvotePending, setUpvotePending] = useState(false)
  const [acceptPending, setAcceptPending] = useState(false)

  const isOwnAnswer = currentUserId !== null && currentUserId === answer.author.id
  const canUpvote = currentUserId !== null && !isOwnAnswer
  const canAccept =
    currentUserId !== null &&
    currentUserId === questionAuthorId &&
    currentUserId !== answer.author.id &&
    !answer.parentAnswerId &&
    !answer.isAccepted

  const handleUpvoteClick = async () => {
    if (upvotePending) return
    setUpvotePending(true)
    try {
      await onUpvote(answer)
    } finally {
      setUpvotePending(false)
    }
  }

  const handleAcceptClick = async () => {
    if (acceptPending) return
    setAcceptPending(true)
    try {
      await onAccept(answer)
    } finally {
      setAcceptPending(false)
    }
  }

  const handleReplySubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!replyBody.trim()) return
    setReplySubmitting(true)
    try {
      await onReply(answer, replyBody.trim())
      setReplyBody('')
      setShowReply(false)
    } catch {
      // The page shows an error toast; keep the reply box open.
    } finally {
      setReplySubmitting(false)
    }
  }

  return (
    <article
      className={
        answer.isAccepted
          ? 'rounded-xl border border-emerald-300 bg-emerald-50 p-4 shadow-sm'
          : 'rounded-xl border border-slate-200 bg-white p-4 shadow-sm'
      }
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="text-sm text-slate-600">
          <span className="font-semibold text-slate-900">{answer.author.name}</span>
          {' · '}
          {answer.author.reputation} rep
          {' · '}
          {new Date(answer.createdAt).toLocaleString()}
        </div>
        {answer.isAccepted && (
          <span className="rounded-full bg-emerald-600 px-2.5 py-0.5 text-xs font-semibold text-white">
            Accepted solution
          </span>
        )}
      </div>

      <div className="mt-2">
        <MarkdownRenderer content={answer.bodyMd} />
      </div>

      <div className="mt-3 flex flex-wrap items-center gap-2">
        {canUpvote ? (
          <button
            type="button"
            disabled={upvotePending}
            onClick={handleUpvoteClick}
            className={
              answer.upvotedByMe
                ? 'rounded-lg bg-blue-600 px-3 py-1.5 text-sm font-semibold text-white hover:bg-blue-700'
                : 'rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:border-blue-400'
            }
          >
            ▲ {answer.upvoteCount}
          </button>
        ) : (
          <span className="rounded-lg bg-slate-100 px-3 py-1.5 text-sm font-medium text-slate-600">
            ▲ {answer.upvoteCount}
          </span>
        )}
        {canAccept && (
          <button
            type="button"
            disabled={acceptPending}
            onClick={handleAcceptClick}
            className="rounded-lg bg-emerald-600 px-3 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            {acceptPending ? 'Accepting…' : 'Mark as Accepted'}
          </button>
        )}
        {depth === 0 && currentUserId !== null && (
          <button
            type="button"
            onClick={() => setShowReply((open) => !open)}
            className="rounded-lg px-3 py-1.5 text-sm font-medium text-blue-700 hover:bg-blue-50"
          >
            Reply
          </button>
        )}
      </div>

      {showReply && (
        <form onSubmit={handleReplySubmit} className="mt-3 space-y-2">
          <MarkdownEditor value={replyBody} onChange={setReplyBody} label="Your reply" />
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={replySubmitting || !replyBody.trim()}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {replySubmitting ? 'Posting…' : 'Post reply'}
            </button>
            <button
              type="button"
              onClick={() => setShowReply(false)}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
          </div>
        </form>
      )}

      {answer.replies.length > 0 && (
        <div className="mt-4 space-y-3 border-l-2 border-slate-200 pl-4">
          {answer.replies.map((reply) => (
            <AnswerCard
              key={reply.id}
              answer={reply}
              questionAuthorId={questionAuthorId}
              currentUserId={currentUserId}
              onUpvote={onUpvote}
              onAccept={onAccept}
              onReply={onReply}
              depth={depth + 1}
            />
          ))}
        </div>
      )}
    </article>
  )
}
