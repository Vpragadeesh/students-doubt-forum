import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getLeaderboard } from '../../api/leaderboard'
import type { LeaderboardEntry } from '../../api/types'

export function LeaderboardWidget() {
  const [entries, setEntries] = useState<LeaderboardEntry[]>([])
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let cancelled = false
    getLeaderboard(5)
      .then((data) => {
        if (!cancelled) {
          setEntries(data)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setFailed(true)
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <h3 className="text-sm font-bold tracking-wide text-slate-900 uppercase">
        Top contributors
      </h3>
      {failed ? (
        <p className="mt-3 text-sm text-slate-500">Leaderboard unavailable right now.</p>
      ) : entries.length === 0 ? (
        <p className="mt-3 text-sm text-slate-500">No contributors yet.</p>
      ) : (
        <ol className="mt-3 space-y-2">
          {entries.map((entry) => (
            <li key={entry.rank} className="flex items-center justify-between text-sm">
              <span className="text-slate-700">
                <span className="mr-2 font-semibold text-slate-400">#{entry.rank}</span>
                <Link to={`/users/${entry.id}`} className="text-blue-800 hover:underline">
                  {entry.name}
                </Link>
              </span>
              <span className="font-medium text-slate-900">{entry.reputation} rep</span>
            </li>
          ))}
        </ol>
      )}
      <Link to="/leaderboard" className="mt-3 inline-block text-sm font-medium text-blue-600 hover:underline">
        View full leaderboard
      </Link>
    </div>
  )
}
