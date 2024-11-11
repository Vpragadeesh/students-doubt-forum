import { Link } from 'react-router-dom'
import type { QuestionListItem } from '../../api/types'

export function QuestionCard({ question }: { question: QuestionListItem }) {
  return (
    <Link
      to={`/questions/${question.id}`}
      className="block rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition hover:border-blue-300 hover:shadow"
    >
      <div className="flex items-start justify-between gap-3">
        <h3 className="text-base font-semibold text-slate-900">{question.title}</h3>
        {question.acceptedAnswerId !== null && (
          <span className="shrink-0 rounded-full bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-700">
            Solved
          </span>
        )}
      </div>
      <p className="mt-1 line-clamp-2 text-sm text-slate-600">{question.bodyMd}</p>
      <div className="mt-3 flex flex-wrap items-center gap-2">
        {question.tags.map((tag) => (
          <span
            key={tag.id}
            className="rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700"
          >
            {tag.name}
          </span>
        ))}
      </div>
      <div className="mt-3 flex items-center justify-between text-xs text-slate-500">
        <span>
          {question.author.name} · {question.author.reputation} rep
        </span>
        <span>
          {question.answerCount} {question.answerCount === 1 ? 'answer' : 'answers'}
        </span>
      </div>
    </Link>
  )
}
