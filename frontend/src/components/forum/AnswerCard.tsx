import { useState } from 'react'
import { Link } from 'react-router-dom'
import type { AnswerResponse } from '../../api/types'
import { CommentSection } from './CommentSection'
import { MarkdownRenderer } from './MarkdownRenderer'
import { VoteButtons } from './VoteButtons'

interface AnswerCardProps {
  answer: AnswerResponse
  questionAuthorId: number
  currentUserId: number | null
  onVote: (answer: AnswerResponse, value: 1 | -1) => Promise<void>
  onAccept: (answer: AnswerResponse) => Promise<void>
  onAddComment: (answerId: number, bodyMd: string) => Promise<void>
}

export function AnswerCard({
  answer,
  questionAuthorId,
  currentUserId,
  onVote,
  onAccept,
  onAddComment,
}: AnswerCardProps) {
  const [acceptPending, setAcceptPending] = useState(false)
  const isOwnAnswer = currentUserId !== null && currentUserId === answer.author.id
  const canVote = currentUserId !== null && !isOwnAnswer
  const canAccept =
    currentUserId !== null &&
    currentUserId === questionAuthorId &&
    currentUserId !== answer.author.id &&
    !answer.isAccepted

  const handleAcceptClick = async () => {
    if (acceptPending) return
    setAcceptPending(true)
    try {
      await onAccept(answer)
    } finally {
      setAcceptPending(false)
    }
  }

  return (
    <article
      className={
        answer.isAccepted
          ? 'rounded-lg border border-emerald-400 bg-emerald-50/60 p-4'
          : 'rounded-lg border border-slate-200 bg-white p-4'
      }
    >
      <div className="flex gap-3">
        <VoteButtons
          score={answer.upvoteCount}
          userVote={answer.userVote}
          disabled={!canVote}
          onVote={(value) => onVote(answer, value)}
        />
        <div className="min-w-0 flex-1">
          <MarkdownRenderer content={answer.bodyMd} />

          <div className="mt-3 flex flex-wrap items-center gap-2">
            {answer.isAccepted && (
              <span className="inline-flex items-center gap-1 rounded bg-emerald-600 px-2 py-1 text-xs font-semibold text-white">
                ✓ Accepted solution
              </span>
            )}
            {answer.verified && (
              <span className="rounded bg-emerald-100 px-2 py-1 text-xs font-semibold text-emerald-800">
                Verified by teacher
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
          </div>

          <div className="mt-3 flex justify-end">
            <div className="rounded-md bg-sky-50 px-3 py-2 text-sm text-slate-600">
              <div>
                answered{' '}
                <Link to={`/users/${answer.author.id}`} className="font-medium text-blue-700 hover:underline">
                  {answer.author.name}
                </Link>{' '}
                <span className="font-semibold text-slate-700">{answer.author.reputation}</span>
                {answer.author.role === 'TEACHER' && (
                  <span className="ml-1 rounded bg-emerald-100 px-1.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                    Teacher
                  </span>
                )}
              </div>
              <div className="text-xs text-slate-400">{new Date(answer.createdAt).toLocaleString()}</div>
            </div>
          </div>
        </div>
      </div>

      <CommentSection
        comments={answer.comments}
        currentUserId={currentUserId}
        onAdd={(bodyMd) => onAddComment(answer.id, bodyMd)}
      />
    </article>
  )
}
