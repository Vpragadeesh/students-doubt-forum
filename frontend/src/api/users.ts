import { apiClient } from './client'
import type { AnswerResponse, Page, QuestionListItem, UserProfile } from './types'

export async function getUsers(params: {
  q?: string
  sort?: string
  role?: string
  page?: number
  size?: number
} = {}): Promise<Page<UserProfile>> {
  const response = await apiClient.get<Page<UserProfile>>('/api/users', { params })
  return response.data
}

export async function getUserProfile(id: number): Promise<UserProfile> {
  const response = await apiClient.get<UserProfile>(`/api/users/${id}`)
  return response.data
}

export async function getUserQuestions(id: number): Promise<Page<QuestionListItem>> {
  const response = await apiClient.get<Page<QuestionListItem>>(`/api/users/${id}/questions`)
  return response.data
}

export async function getUserAnswers(id: number): Promise<AnswerResponse[]> {
  const response = await apiClient.get<AnswerResponse[]>(`/api/users/${id}/answers`)
  return response.data
}

export async function getBookmarks(page = 0, size = 10): Promise<Page<QuestionListItem>> {
  const response = await apiClient.get<Page<QuestionListItem>>('/api/users/me/bookmarks', {
    params: { page, size },
  })
  return response.data
}
