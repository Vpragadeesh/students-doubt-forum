import { useState } from 'react'

interface VoteButtonsProps {
  score: number
  userVote: number | null
  onVote: (value: 1 | -1) => Promise<void>
  disabled?: boolean
}

export function VoteButtons({ score, userVote, onVote, disabled }: VoteButtonsProps) {
  const [pending, setPending] = useState(false)

  const handleVote = async (value: 1 | -1) => {
    if (pending || disabled) return
    setPending(true)
    try {
      await onVote(value)
    } finally {
      setPending(false)
    }
  }

  const buttonClass = (active: boolean) =>
    active
      ? 'rounded-md px-2 py-1 text-lg leading-none text-orange-600 disabled:opacity-50'
      : 'rounded-md px-2 py-1 text-lg leading-none text-slate-500 hover:bg-slate-100 hover:text-orange-600 disabled:opacity-50'

  return (
    <div className="flex shrink-0 flex-col items-center gap-0.5" aria-label={`Score ${score}`}>
      <button
        type="button"
        aria-label="Upvote"
        aria-pressed={userVote === 1}
        disabled={pending || disabled}
        onClick={() => void handleVote(1)}
        className={buttonClass(userVote === 1)}
      >
        ▲
      </button>
      <span className="min-w-8 text-center text-base font-bold text-slate-900">{score}</span>
      <button
        type="button"
        aria-label="Downvote"
        aria-pressed={userVote === -1}
        disabled={pending || disabled}
        onClick={() => void handleVote(-1)}
        className={buttonClass(userVote === -1)}
      >
        ▼
      </button>
    </div>
  )
}
