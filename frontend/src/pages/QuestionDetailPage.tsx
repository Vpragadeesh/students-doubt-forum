import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { acceptAnswer, createAnswer, upvoteAnswer } from '../api/answers'
import { getErrorMessage } from '../api/client'
import { getQuestion } from '../api/questions'
import type { AnswerResponse, QuestionDetail } from '../api/types'
import { AnswerCard } from '../components/forum/AnswerCard'
import { AskQuestionModal } from '../components/forum/AskQuestionModal'
import { MarkdownEditor } from '../components/forum/MarkdownEditor'
import { MarkdownRenderer } from '../components/forum/MarkdownRenderer'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

function replaceAnswer(
  answers: AnswerResponse[],
  updated: AnswerResponse,
): AnswerResponse[] {
  return answers.map((answer) => {
    if (answer.id === updated.id) {
      return { ...updated, replies: answer.replies }
    }
    return { ...answer, replies: replaceAnswer(answer.replies, updated) }
  })
}

function toggleAnswerVote(
  answers: AnswerResponse[],
  answerId: number,
): AnswerResponse[] {
  return answers.map((answer) => {
    if (answer.id === answerId) {
      const delta = answer.upvotedByMe ? -1 : 1
      return {
        ...answer,
        upvotedByMe: !answer.upvotedByMe,
        upvoteCount: Math.max(0, answer.upvoteCount + delta),
        author: { ...answer.author, reputation: answer.author.reputation + delta * 5 },
      }
    }
    return { ...answer, replies: toggleAnswerVote(answer.replies, answerId) }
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

  const handleUpvote = async (answer: AnswerResponse) => {
    if (question) {
      setQuestion({ ...question, answers: toggleAnswerVote(question.answers, answer.id) })
    }
    try {
      const updated = await upvoteAnswer(answer.id)
      setQuestion((current) =>
        current ? { ...current, answers: replaceAnswer(current.answers, updated) } : current,
      )
    } catch (error) {
      // Undo only this answer's optimistic toggle instead of restoring a
      // whole-question snapshot that could clobber other answers' updates.
      setQuestion((current) =>
        current
          ? { ...current, answers: toggleAnswerVote(current.answers, answer.id) }
          : current,
      )
      showToast(getErrorMessage(error, 'Could not update your upvote'), 'error')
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

  const postAnswer = async (bodyMd: string, parentAnswerId: number | null) => {
    await createAnswer(questionId, bodyMd, parentAnswerId)
    await loadQuestion()
  }

  const handleReply = async (parent: AnswerResponse, bodyMd: string) => {
    try {
      await postAnswer(bodyMd, parent.id)
      showToast('Reply posted', 'success')
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not post your reply'), 'error')
      throw error
    }
  }

  const handleTopAnswerSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!answerBody.trim()) return
    setAnswerSubmitting(true)
    try {
      await postAnswer(answerBody.trim(), null)
      setAnswerBody('')
      showToast('Answer posted', 'success')
    } catch (error) {
      showToast(getErrorMessage(error, 'Could not post your answer'), 'error')
    } finally {
      setAnswerSubmitting(false)
    }
  }

  if (loading && !question) {
    return (
      <div className="space-y-3">
        <div className="h-40 animate-pulse rounded-xl bg-slate-200" />
        <div className="h-28 animate-pulse rounded-xl bg-slate-200" />
        <div className="h-28 animate-pulse rounded-xl bg-slate-200" />
      </div>
    )
  }

  if (!question) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center shadow-sm">
        <p className="font-semibold text-slate-900">
          {loadFailed ? 'This question could not be loaded.' : 'Question not found.'}
        </p>
        <Link to="/" className="mt-3 inline-block text-sm font-medium text-blue-600 hover:underline">
          Back to questions
        </Link>
      </div>
    )
  }

  return (
    <div className="space-y-5">
      <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <h1 className="text-xl font-bold text-slate-900">{question.title}</h1>
          {question.acceptedAnswerId !== null && (
            <span className="rounded-full bg-emerald-100 px-2.5 py-1 text-xs font-semibold text-emerald-700">
              Solved
            </span>
          )}
          {user?.id === question.author.id && (
            <button
              type="button"
              onClick={() => setEditOpen(true)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:border-blue-400"
            >
              Edit
            </button>
          )}
        </div>
        <div className="mt-2 text-sm text-slate-500">
          Asked by {question.author.name} · {question.author.reputation} rep ·{' '}
          {new Date(question.createdAt).toLocaleString()}
        </div>
        <div className="mt-3 flex flex-wrap gap-2">
          {question.tags.map((tag) => (
            <Link
              key={tag.id}
              to={`/?tags=${tag.slug}`}
              className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-blue-100"
            >
              {tag.name}
            </Link>
          ))}
        </div>
        <div className="mt-4">
          <MarkdownRenderer content={question.bodyMd} />
        </div>
      </div>

      <h2 className="text-base font-bold text-slate-900">
        {question.answerCount} {question.answerCount === 1 ? 'Answer' : 'Answers'}
      </h2>

      {question.answers.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-300 bg-white p-6 text-center text-sm text-slate-600">
          No answers yet. Be the first to help.
        </div>
      ) : (
        <div className="space-y-3">
          {question.answers.map((answer) => (
            <AnswerCard
              key={answer.id}
              answer={answer}
              questionAuthorId={question.author.id}
              currentUserId={user?.id ?? null}
              onUpvote={handleUpvote}
              onAccept={handleAccept}
              onReply={handleReply}
              depth={0}
            />
          ))}
        </div>
      )}

      {user ? (
        <form
          onSubmit={handleTopAnswerSubmit}
          className="space-y-3 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
        >
          <h3 className="font-bold text-slate-900">Your answer</h3>
          <MarkdownEditor value={answerBody} onChange={setAnswerBody} />
          <button
            type="submit"
            disabled={answerSubmitting || !answerBody.trim()}
            className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
          >
            {answerSubmitting ? 'Posting…' : 'Post answer'}
          </button>
        </form>
      ) : (
        <div className="rounded-xl border border-slate-200 bg-white p-5 text-center shadow-sm">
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
