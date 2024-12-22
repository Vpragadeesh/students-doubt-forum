import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { getUserAnswers, getUserProfile, getUserQuestions } from '../api/users'
import type { AnswerResponse, QuestionListItem, UserProfile } from '../api/types'
import { QuestionCard } from '../components/forum/QuestionCard'
import { useToast } from '../context/ToastContext'

export function UserProfilePage() {
  const { id } = useParams()
  const userId = Number(id)
  const { showToast } = useToast()

  const [profile, setProfile] = useState<UserProfile | null>(null)
  const [questions, setQuestions] = useState<QuestionListItem[]>([])
  const [answers, setAnswers] = useState<AnswerResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    Promise.all([getUserProfile(userId), getUserQuestions(userId), getUserAnswers(userId)])
      .then(([profileData, questionsPage, answersData]) => {
        if (!cancelled) {
          setProfile(profileData)
          setQuestions(questionsPage.content)
          setAnswers(answersData)
        }
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load this profile'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [userId])

  if (loading && !profile) {
    return <div className="h-36 animate-pulse rounded-lg bg-slate-200" />
  }

  if (!profile) {
    return (
      <div className="rounded-lg border border-slate-200 bg-white p-8 text-center shadow-sm">
        <p className="font-semibold text-slate-900">User not found.</p>
        <Link to="/users" className="mt-3 inline-block text-sm font-medium text-blue-600 hover:underline">
          Browse users
        </Link>
      </div>
    )
  }

  const stats = [
    { label: 'Reputation', value: profile.reputation },
    { label: 'Questions', value: profile.questionCount },
    { label: 'Answers', value: profile.answerCount },
    { label: 'Accepted', value: profile.acceptedCount },
  ]

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex h-16 w-16 items-center justify-center rounded-full bg-sky-100 text-xl font-bold text-sky-800">
          {profile.name.split(' ').map((part) => part[0]).filter(Boolean).slice(0, 2).join('').toUpperCase()}
        </div>
        <div className="min-w-0">
          <h1 className="flex flex-wrap items-center gap-2 text-2xl font-bold text-slate-900">
            {profile.name}
            {profile.role === 'TEACHER' && (
              <span className="rounded bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-700">
                Teacher
              </span>
            )}
            {profile.role === 'MODERATOR' && (
              <span className="rounded bg-violet-100 px-2 py-0.5 text-xs font-semibold text-violet-700">
                Moderator
              </span>
            )}
          </h1>
          <p className="text-sm capitalize text-slate-500">{profile.role.toLowerCase()}</p>
          {profile.createdAt && (
            <p className="text-sm text-slate-500">
              Member since {new Date(profile.createdAt).toLocaleDateString()}
            </p>
          )}
          {profile.badges.length > 0 && (
            <div className="mt-2 flex flex-wrap gap-1.5">
              {profile.badges.map((badge) => (
                <span key={badge} className="rounded-full bg-amber-100 px-2.5 py-1 text-xs font-medium text-amber-800">
                  {badge}
                </span>
              ))}
            </div>
          )}
          {profile.topTags.length > 0 && (
            <div className="mt-2 flex flex-wrap items-center gap-1.5 text-sm text-slate-500">
              <span>Top subjects:</span>
              {profile.topTags.map((tag) => (
                <Link
                  key={tag.slug}
                  to={`/?tags=${encodeURIComponent(tag.slug)}`}
                  className="rounded bg-sky-100 px-2 py-0.5 text-xs font-medium text-sky-900 hover:bg-sky-200"
                >
                  {tag.name}
                </Link>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        {stats.map((stat) => (
          <div key={stat.label} className="rounded-lg border border-slate-200 bg-white p-4 text-center shadow-sm">
            <div className="text-2xl font-bold text-slate-900">{stat.value}</div>
            <div className="text-sm text-slate-500">{stat.label}</div>
          </div>
        ))}
      </div>

      <section>
        <h2 className="text-lg font-bold text-slate-900">Recent questions</h2>
        {questions.length === 0 ? (
          <p className="mt-2 text-sm text-slate-500">No questions yet.</p>
        ) : (
          <div className="mt-3 rounded-lg border border-slate-200 bg-white px-2 shadow-sm">
            {questions.map((question) => (
              <QuestionCard key={question.id} question={question} />
            ))}
          </div>
        )}
      </section>

      <section>
        <h2 className="text-lg font-bold text-slate-900">Recent answers</h2>
        {answers.length === 0 ? (
          <p className="mt-2 text-sm text-slate-500">No answers yet.</p>
        ) : (
          <ul className="mt-3 space-y-2">
            {answers.map((answer) => (
              <li key={answer.id} className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
                <div className="flex items-center gap-2 text-xs text-slate-500">
                  <span className="rounded bg-slate-100 px-1.5 py-0.5 font-semibold text-slate-700">
                    {answer.upvoteCount} votes
                  </span>
                  {answer.isAccepted && (
                    <span className="rounded bg-emerald-100 px-1.5 py-0.5 font-semibold text-emerald-700">
                      Accepted
                    </span>
                  )}
                  {answer.verified && (
                    <span className="rounded bg-emerald-100 px-1.5 py-0.5 font-semibold text-emerald-700">
                      Teacher verified
                    </span>
                  )}
                  <span>{new Date(answer.createdAt).toLocaleDateString()}</span>
                </div>
                <Link
                  to={`/questions/${answer.questionId}`}
                  className="mt-2 line-clamp-2 block text-sm text-blue-800 hover:underline"
                >
                  {answer.bodyMd}
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}
