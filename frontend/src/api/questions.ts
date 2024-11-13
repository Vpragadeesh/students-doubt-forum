import { apiClient } from './client'
import type { Page, QuestionDetail, QuestionListItem } from './types'

export interface ListQuestionsParams {
  tags?: string[]
  q?: string
  page?: number
  size?: number
}

export async function listQuestions(params: ListQuestionsParams = {}): Promise<Page<QuestionListItem>> {
  const search = new URLSearchParams()
  if (params.tags && params.tags.length > 0) {
    search.set('tag', params.tags.join(','))
  }
  if (params.q) {
    search.set('q', params.q)
  }
  if (params.page !== undefined) {
    search.set('page', String(params.page))
  }
  if (params.size !== undefined) {
    search.set('size', String(params.size))
  }
  const query = search.toString()
  const response = await apiClient.get<Page<QuestionListItem>>(
    query ? `/api/questions?${query}` : '/api/questions',
  )
  return response.data
}

export async function getQuestion(id: number): Promise<QuestionDetail> {
  const response = await apiClient.get<QuestionDetail>(`/api/questions/${id}`)
  return response.data
}
