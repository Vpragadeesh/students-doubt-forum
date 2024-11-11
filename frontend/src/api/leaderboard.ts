import { apiClient } from './client'
import type { LeaderboardEntry } from './types'

export async function getLeaderboard(limit = 10): Promise<LeaderboardEntry[]> {
  const response = await apiClient.get<LeaderboardEntry[]>('/api/leaderboard', {
    params: { limit },
  })
  return response.data
}
