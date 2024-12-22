import { apiClient } from './client'
import type { Tag } from './types'

export async function getTags(sort = 'popular'): Promise<Tag[]> {
  const response = await apiClient.get<Tag[]>('/api/tags', { params: { sort } })
  return response.data
}
