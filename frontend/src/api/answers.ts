import { apiClient } from './client'
import type { AnswerResponse } from './types'

export async function createAnswer(questionId: number, bodyMd: string): Promise<AnswerResponse> {
  const response = await apiClient.post<AnswerResponse>(
    `/api/questions/${questionId}/answers`,
    { bodyMd },
  )
  return response.data
}

export async function voteAnswer(answerId: number, value: 1 | -1): Promise<AnswerResponse> {
  const response = await apiClient.post<AnswerResponse>(`/api/answers/${answerId}/vote`, { value })
  return response.data
}

export async function acceptAnswer(questionId: number, answerId: number): Promise<AnswerResponse> {
  const response = await apiClient.patch<AnswerResponse>(
    `/api/questions/${questionId}/accept/${answerId}`,
  )
  return response.data
}
