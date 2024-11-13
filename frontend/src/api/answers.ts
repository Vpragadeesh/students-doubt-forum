import { apiClient } from './client'
import type { AnswerResponse } from './types'

export async function createAnswer(
  questionId: number,
  bodyMd: string,
  parentAnswerId?: number | null,
): Promise<AnswerResponse> {
  const response = await apiClient.post<AnswerResponse>(
    `/api/questions/${questionId}/answers`,
    { bodyMd, parentAnswerId: parentAnswerId ?? null },
  )
  return response.data
}

export async function upvoteAnswer(answerId: number): Promise<AnswerResponse> {
  const response = await apiClient.post<AnswerResponse>(`/api/answers/${answerId}/upvote`)
  return response.data
}

export async function acceptAnswer(questionId: number, answerId: number): Promise<AnswerResponse> {
  const response = await apiClient.patch<AnswerResponse>(
    `/api/questions/${questionId}/accept/${answerId}`,
  )
  return response.data
}
