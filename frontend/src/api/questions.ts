import { apiClient } from './client'
import type { Page, QuestionDetail, QuestionListItem } from './types'

export interface ListQuestionsParams {
  tags?: string[]
  q?: string
  course?: string
  semester?: string
  unanswered?: boolean
  sort?: string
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
  if (params.course) {
    search.set('course', params.course)
  }
  if (params.semester) {
    search.set('semester', params.semester)
  }
  if (params.unanswered) {
    search.set('unanswered', 'true')
  }
  if (params.sort) {
    search.set('sort', params.sort)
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

export interface QuestionPayload {
  title: string
  bodyMd: string
  tags: string[]
  courseCode?: string
  semester?: string
}

export async function createQuestion(payload: QuestionPayload): Promise<QuestionListItem> {
  const response = await apiClient.post<QuestionListItem>('/api/questions', payload)
  return response.data
}

export async function updateQuestion(id: number, payload: QuestionPayload): Promise<QuestionListItem> {
  const response = await apiClient.put<QuestionListItem>(`/api/questions/${id}`, payload)
  return response.data
}

export async function getQuestion(id: number): Promise<QuestionDetail> {
  const response = await apiClient.get<QuestionDetail>(`/api/questions/${id}`)
  return response.data
}

export async function voteQuestion(questionId: number, value: 1 | -1): Promise<QuestionListItem> {
  const response = await apiClient.post<QuestionListItem>(
    `/api/questions/${questionId}/vote`,
    { value },
  )
  return response.data
}

export async function toggleBookmark(questionId: number): Promise<boolean> {
  const response = await apiClient.post<{ bookmarked: boolean }>(
    `/api/questions/${questionId}/bookmark`,
  )
  return response.data.bookmarked
}
