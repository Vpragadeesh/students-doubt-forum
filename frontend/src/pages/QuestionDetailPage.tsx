import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { acceptAnswer, createAnswer, voteAnswer } from '../api/answers'
import { createAnswerComment, createQuestionComment } from '../api/comments'
import { getErrorMessage } from '../api/client'
import { getQuestion, toggleBookmark, voteQuestion } from '../api/questions'
import type { AnswerResponse, QuestionDetail } from '../api/types'
import { AnswerCard } from '../components/forum/AnswerCard'
import { AskQuestionModal } from '../components/forum/AskQuestionModal'
import { CommentSection } from '../components/forum/CommentSection'
import { MarkdownEditor } from '../components/forum/MarkdownEditor'
import { MarkdownRenderer } from '../components/forum/MarkdownRenderer'
import { TagPill } from '../components/forum/TagPill'
import { VoteButtons } from '../components/forum/VoteButtons'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

function contribution(value: number | null): number {
  if (value === 1) return 5
  if (value === -1) return -2
  return 0
}

function findAnswer(answers: AnswerResponse[], answerId: number): AnswerResponse | null {
  for (const answer of answers) {
    if (answer.id === answerId) return answer
  }
  return null
}

function replaceAnswer(answers: AnswerResponse[], updated: AnswerResponse): AnswerResponse[] {
  return answers.map((answer) =>
    answer.id === updated.id ? { ...updated, comments: answer.comments } : answer,
  )
}

function applyOptimisticAnswerVote(
  answers: AnswerResponse[],
  answerId: number,
  value: 1 | -1,
): AnswerResponse[] {
  return answers.map((answer) => {
    if (answer.id !== answerId) return answer
    const oldValue = answer.userVote ?? 0
    const newValue: number | null = oldValue === value ? null : value
    const scoreDelta = (newValue ?? 0) - oldValue
    return {
      ...answer,
      userVote: newValue,
      upvotedByMe: newValue === 1,
      upvoteCount: answer.upvoteCount + scoreDelta,
      author: {
        ...answer.author,
        reputation: answer.author.reputation + contribution(newValue) - contribution(oldValue),
      },
    }
  })
}

export function QuestionDetailPage() {
  const { id } = useParams()
  const questionId = Number(id)
  const { user } = useAuth()
  const { showToast } = useToast()

  const [question, setQuestion] = useState<QuestionDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadFailed, setLoadFailed] = useState(false)
  const [answerBody, setAnswerBody] = useState('')
  const [answerSubmitting, setAnswerSubmitting] = useState(false)
  const [editOpen, setEditOpen] = useState(false)
  const [bookmarkPending, setBookmarkPending] = useState(false)

  const loadQuestion = useCallback(async () => {
    try {
      const data = await getQuestion(questionId)
      setQuestion(data)
      setLoadFailed(false)
      return data
    } catch (error) {
      setLoadFailed(true)
      showToast(getErrorMessage(error, 'Could not load this question'), 'error')
      return null
    } finally {
      setLoading(false)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [questionId])

  useEffect(() => {
    void loadQuestion()
  }, [loadQuestion])

  const handleQuestionVote = async (value: 1 | -1) => {
    if (!question) return
    const snapshot = question
    const oldValue = question.userVote ?? 0
    const newValue: number | null = oldValue === value ? null : value
    setQuestion({
      ...question,
      userVote: newValue,
      voteScore: question.voteScore + (newValue ?? 0) - oldValue,
      author: {
        ...question.author,
        reputation:
          question.author.reputation + contribution(newValue) - contribution(oldValue),
      },
    })
    try {
      const updated = await voteQuestion(questionId, value)
      setQuestion((current) =>
        current
          ? {
              ...current,
              voteScore: updated.voteScore,
              userVote: updated.userVote,
              author: updated.author,
            }
          : current,
      )
    } catch (error) {
      setQuestion(snapshot)
      showToast(getErrorMessage(error, 'Could not update your vote'), 'error')
    }
  }

  const handleToggleBookmark = async () => {
    if (!question || bookmarkPending) return
    setBookmarkPending(true)
    try {
      const bookmarked = await toggleBookmark(questionId)
      setQuestion((current) => (current ? { ...current, bookmarked } : current))
      showToast(bookmarked ? 'Bookmarked for revision' : 'Bookmark removed', 'success')
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not update bookmark'), 'error')
    } finally {
      setBookmarkPending(false)
    }
  }

  const handleShare = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href)
      showToast('Link copied to clipboard', 'success')
    } catch {
      showToast('Copy the URL from your address bar to share', 'info')
    }
  }

  const handleAnswerVote = async (answer: AnswerResponse, value: 1 | -1) => {
    const snapshotAnswer = findAnswer(question?.answers ?? [], answer.id)
    if (question) {
      setQuestion({
        ...question,
        answers: applyOptimisticAnswerVote(question.answers, answer.id, value),
      })
    }
    try {
      const updated = await voteAnswer(answer.id, value)
      setQuestion((current) =>
        current ? { ...current, answers: replaceAnswer(current.answers, updated) } : current,
      )
    } catch (error) {
      if (snapshotAnswer) {
        setQuestion((current) =>
          current
            ? {
                ...current,
                answers: current.answers.map((item) =>
                  item.id === snapshotAnswer.id ? snapshotAnswer : item,
                ),
              }
            : current,
        )
      }
      showToast(getErrorMessage(error, 'Could not update your vote'), 'error')
    }
  }

  const handleAccept = async (answer: AnswerResponse) => {
    try {
      await acceptAnswer(questionId, answer.id)
      showToast('Marked as the accepted solution', 'success')
      await loadQuestion()
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not accept this answer'), 'error')
    }
  }

  const handleQuestionComment = async (bodyMd: string) => {
    try {
      await createQuestionComment(questionId, bodyMd)
      await loadQuestion()
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not post your comment'), 'error')
      throw error
    }
  }

  const handleAnswerComment = async (answerId: number, bodyMd: string) => {
    try {
      await createAnswerComment(answerId, bodyMd)
      await loadQuestion()
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not post your comment'), 'error')
      throw error
    }
  }

  const handleTopAnswerSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!answerBody.trim()) return
    setAnswerSubmitting(true)
    try {
      await createAnswer(questionId, answerBody.trim())
      setAnswerBody('')
      showToast('Answer posted', 'success')
      await loadQuestion()
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not post your answer'), 'error')
    } finally {
      setAnswerSubmitting(false)
    }
  }

  if (loading && !question) {
    return (
      <div className="space-y-3">
        <div className="h-40 animate-pulse rounded-lg bg-slate-200" />
        <div className="h-28 animate-pulse rounded-lg bg-slate-200" />
        <div className="h-28 animate-pulse rounded-lg bg-slate-200" />
      </div>
    )
  }

  if (!question) {
    return (
      <div className="rounded-lg border border-slate-200 bg-white p-8 text-center shadow-sm">
        <p className="font-semibold text-slate-900">
          {loadFailed ? 'This question could not be loaded.' : 'Question not found.'}
        </p>
        <Link to="/" className="mt-3 inline-block text-sm font-medium text-blue-600 hover:underline">
          Back to questions
        </Link>
      </div>
    )
  }

  const isOwnQuestion = user?.id === question.author.id

  return (
    <div className="mx-auto max-w-4xl">
      <div className="border-b border-slate-200 pb-4">
        <h1 className="text-2xl font-bold text-slate-900">{question.title}</h1>
        <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-sm text-slate-500">
          <span>Asked {new Date(question.createdAt).toLocaleString()}</span>
          {question.updatedAt !== question.createdAt && (
            <span>Modified {new Date(question.updatedAt).toLocaleString()}</span>
          )}
          <span>{question.viewCount} views</span>
          <span>{question.answerCount} answers</span>
          {question.courseCode && <span>Course: {question.courseCode}</span>}
          {question.semester && <span>{question.semester}</span>}
        </div>
      </div>

      <div className="mt-5 flex gap-4">
        <div className="flex flex-col items-center gap-3 pt-1">
          <VoteButtons
            score={question.voteScore}
            userVote={question.userVote}
            disabled={user === null || isOwnQuestion}
            onVote={handleQuestionVote}
          />
          <button
            type="button"
            aria-label={question.bookmarked ? 'Remove bookmark' : 'Bookmark this question'}
            aria-pressed={question.bookmarked}
            disabled={user === null || bookmarkPending}
            onClick={handleToggleBookmark}
            className={
              question.bookmarked
                ? 'rounded-md bg-orange-100 px-2 py-1 text-lg text-orange-700 disabled:opacity-50'
                : 'rounded-md px-2 py-1 text-lg text-slate-500 hover:bg-slate-100 disabled:opacity-50'
            }
          >
            {question.bookmarked ? 'Saved' : 'Save'}
          </button>
        </div>

        <div className="min-w-0 flex-1">
          <MarkdownRenderer content={question.bodyMd} />

          <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap gap-1.5">
              {question.tags.map((tag) => (
                <TagPill key={tag.id} tag={tag} />
              ))}
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleShare}
                className="text-sm font-medium text-slate-500 hover:text-slate-800"
              >
                Share
              </button>
              {isOwnQuestion && (
                <button
                  type="button"
                  onClick={() => setEditOpen(true)}
                  className="text-sm font-medium text-slate-500 hover:text-slate-800"
                >
                  Edit
                </button>
              )}
            </div>
          </div>

          <div className="mt-3 flex justify-end">
            <div className="rounded-md bg-sky-50 px-3 py-2 text-sm text-slate-600">
              <div>
                asked by{' '}
                <Link to={`/users/${question.author.id}`} className="font-medium text-blue-700 hover:underline">
                  {question.author.name}
                </Link>{' '}
                <span className="font-semibold text-slate-700">{question.author.reputation}</span>
                {question.author.role === 'TEACHER' && (
                  <span className="ml-1 rounded bg-emerald-100 px-1.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                    Teacher
                  </span>
                )}
              </div>
            </div>
          </div>

          <CommentSection
            comments={question.comments}
            currentUserId={user?.id ?? null}
            onAdd={handleQuestionComment}
          />
        </div>
      </div>

      <h2 className="mt-8 border-t border-slate-200 pt-5 text-lg font-bold text-slate-900">
        {question.answerCount} {question.answerCount === 1 ? 'Answer' : 'Answers'}
      </h2>

      {question.answers.length === 0 ? (
        <div className="mt-3 rounded-lg border border-dashed border-slate-300 bg-white p-6 text-center text-sm text-slate-600">
          No answers yet. Be the first to help.
        </div>
      ) : (
        <div className="mt-3 space-y-3">
          {question.answers.map((answer) => (
            <AnswerCard
              key={answer.id}
              answer={answer}
              questionAuthorId={question.author.id}
              currentUserId={user?.id ?? null}
              onVote={handleAnswerVote}
              onAccept={handleAccept}
              onAddComment={handleAnswerComment}
            />
          ))}
        </div>
      )}

      {user ? (
        <form
          onSubmit={handleTopAnswerSubmit}
          className="mt-6 space-y-3 rounded-lg border border-slate-200 bg-white p-5 shadow-sm"
        >
          <h3 className="font-bold text-slate-900">Your answer</h3>
          <MarkdownEditor value={answerBody} onChange={setAnswerBody} />
          <button
            type="submit"
            disabled={answerSubmitting || !answerBody.trim()}
            className="rounded-md bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700 disabled:opacity-50"
          >
            {answerSubmitting ? 'Posting…' : 'Post your answer'}
          </button>
        </form>
      ) : (
        <div className="mt-6 rounded-lg border border-slate-200 bg-white p-5 text-center shadow-sm">
          <p className="text-sm text-slate-600">
            <Link to="/login" className="font-semibold text-blue-600 hover:underline">
              Login
            </Link>{' '}
            to post an answer.
          </p>
        </div>
      )}

      <AskQuestionModal
        isOpen={editOpen}
        onClose={() => setEditOpen(false)}
        initial={question}
        onSaved={async () => {
          setEditOpen(false)
          showToast('Question updated', 'success')
          await loadQuestion()
        }}
      />
    </div>
  )
}
