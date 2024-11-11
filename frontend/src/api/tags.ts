import { apiClient } from './client'
import type { Tag } from './types'

export async function getTags(): Promise<Tag[]> {
  const response = await apiClient.get<Tag[]>('/api/tags')
  return response.data
}
