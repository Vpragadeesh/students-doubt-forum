import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getLeaderboard } from '../api/leaderboard'
import { getErrorMessage } from '../api/client'
import type { LeaderboardEntry } from '../api/types'
import { useToast } from '../context/ToastContext'

export function LeaderboardPage() {
  const { showToast } = useToast()
  const [entries, setEntries] = useState<LeaderboardEntry[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let cancelled = false
    getLeaderboard(100)
      .then((data) => {
        if (!cancelled) setEntries(data)
      })
      .catch((error) => {
        if (!cancelled) showToast(getErrorMessage(error, 'Could not load the leaderboard'), 'error')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <div className="mx-auto max-w-3xl">
      <h2 className="text-xl font-bold text-slate-900">Contributor leaderboard</h2>
      <p className="mt-1 text-sm text-slate-500">
        Earn reputation when students upvote your answers (+5) and when your answer is accepted (+15).
      </p>

      <div className="mt-5 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        {loading ? (
          <div className="space-y-2 p-4">
            {[0, 1, 2, 3].map((index) => (
              <div key={index} className="h-10 animate-pulse rounded-lg bg-slate-200" />
            ))}
          </div>
        ) : entries.length === 0 ? (
          <p className="p-6 text-center text-sm text-slate-500">No contributors yet.</p>
        ) : (
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-slate-500">
              <tr>
                <th className="px-4 py-3 font-semibold">Rank</th>
                <th className="px-4 py-3 font-semibold">Student</th>
                <th className="px-4 py-3 font-semibold">Accepted answers</th>
                <th className="px-4 py-3 text-right font-semibold">Reputation</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((entry) => (
                <tr key={entry.rank} className="border-b border-slate-100 last:border-0">
                  <td className="px-4 py-3 font-semibold text-slate-900">#{entry.rank}</td>
                  <td className="px-4 py-3 text-slate-800">
                    <Link to={`/users/${entry.id}`} className="text-blue-800 hover:underline">
                      {entry.name}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-700">{entry.acceptedAnswerCount}</td>
                  <td className="px-4 py-3 text-right font-semibold text-slate-900">
                    {entry.reputation}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
