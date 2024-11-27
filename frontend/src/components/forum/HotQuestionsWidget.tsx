import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { listQuestions } from '../../api/questions'
import type { QuestionListItem } from '../../api/types'

export function HotQuestionsWidget() {
  const [questions, setQuestions] = useState<QuestionListItem[]>([])

  useEffect(() => {
    let cancelled = false
    listQuestions({ sort: 'votes', size: 5 })
      .then((page) => {
        if (!cancelled) setQuestions(page.content)
      })
      .catch(() => {
        if (!cancelled) setQuestions([])
      })
    return () => {
      cancelled = true
    }
  }, [])

  if (questions.length === 0) {
    return null
  }

  return (
    <div className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
      <h3 className="text-sm font-bold tracking-wide text-slate-900 uppercase">Hot questions</h3>
      <ul className="mt-3 space-y-2.5">
        {questions.map((question) => (
          <li key={question.id} className="flex items-start gap-2 text-sm">
            <span className="mt-0.5 shrink-0 rounded bg-orange-100 px-1.5 py-0.5 text-xs font-bold text-orange-700">
              {question.voteScore}
            </span>
            <Link to={`/questions/${question.id}`} className="text-blue-800 hover:underline">
              {question.title}
            </Link>
          </li>
        ))}
      </ul>
    </div>
  )
}
