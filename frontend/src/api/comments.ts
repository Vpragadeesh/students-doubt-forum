import { apiClient } from './client'
import type { CommentResponse } from './types'

export async function createQuestionComment(
  questionId: number,
  bodyMd: string,
): Promise<CommentResponse> {
  const response = await apiClient.post<CommentResponse>(
    `/api/questions/${questionId}/comments`,
    { bodyMd },
  )
  return response.data
}

export async function createAnswerComment(
  answerId: number,
  bodyMd: string,
): Promise<CommentResponse> {
  const response = await apiClient.post<CommentResponse>(
    `/api/answers/${answerId}/comments`,
    { bodyMd },
  )
  return response.data
}
