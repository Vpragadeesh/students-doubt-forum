import { Link } from 'react-router-dom'
import type { QuestionListItem } from '../../api/types'
import { TagPill } from './TagPill'

function Stat({ value, label, highlight }: { value: number; label: string; highlight?: boolean }) {
  return (
    <div
      className={
        highlight
          ? 'flex w-16 flex-col items-center rounded-md border border-emerald-500 px-1 py-1.5 text-emerald-700'
          : 'flex w-16 flex-col items-center px-1 py-1.5 text-slate-600'
      }
    >
      <span className="text-sm font-bold">{value}</span>
      <span className="text-[11px]">{label}</span>
    </div>
  )
}

export function QuestionCard({ question }: { question: QuestionListItem }) {
  return (
    <article className="flex gap-3 border-b border-slate-200 bg-white px-2 py-4 sm:gap-4 sm:px-3">
      <div className="flex shrink-0 flex-col items-center gap-1 sm:flex-row sm:items-start">
        <Stat value={question.voteScore} label="votes" />
        <Stat
          value={question.answerCount}
          label={question.answerCount === 1 ? 'answer' : 'answers'}
          highlight={question.acceptedAnswerId !== null}
        />
        <div className="hidden w-16 flex-col items-center px-1 py-1.5 text-slate-500 sm:flex">
          <span className="text-sm font-bold">{question.viewCount}</span>
          <span className="text-[11px]">views</span>
        </div>
      </div>

      <div className="min-w-0 flex-1">
        <h3 className="text-base font-medium">
          <Link to={`/questions/${question.id}`} className="text-blue-800 hover:underline">
            {question.title}
          </Link>
        </h3>
        <p className="mt-0.5 line-clamp-2 text-sm text-slate-600">{question.bodyMd}</p>
        <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-1.5">
            {question.tags.map((tag) => (
              <TagPill key={tag.id} tag={tag} />
            ))}
            {question.courseCode && (
              <span className="rounded bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700">
                {question.courseCode}
              </span>
            )}
            {question.semester && (
              <span className="rounded bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700">
                {question.semester}
              </span>
            )}
          </div>
          <div className="text-xs text-slate-500">
            asked{' '}
            <Link to={`/users/${question.author.id}`} className="font-medium text-blue-700 hover:underline">
              {question.author.name}
            </Link>{' '}
            <span className="font-semibold text-slate-600">{question.author.reputation}</span>{' '}
            <span className="text-slate-400">{new Date(question.createdAt).toLocaleDateString()}</span>
            {question.author.role === 'TEACHER' && (
              <span className="ml-1 rounded bg-emerald-100 px-1.5 py-0.5 font-semibold text-emerald-700">
                Teacher
              </span>
            )}
          </div>
        </div>
      </div>
    </article>
  )
}
