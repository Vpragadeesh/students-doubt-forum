export interface User {
  id: number
  name: string
  email: string
  reputation: number
}

/** Public author shape in question/answer payloads (no email). */
export interface PublicUser {
  id: number
  name: string
  reputation: number
}

export interface Tag {
  id: number
  name: string
  slug: string
}

export interface AnswerResponse {
  id: number
  bodyMd: string
  author: PublicUser
  questionId: number
  parentAnswerId: number | null
  upvoteCount: number
  isAccepted: boolean
  upvotedByMe: boolean
  replies: AnswerResponse[]
  createdAt: string
}

export interface QuestionListItem {
  id: number
  title: string
  bodyMd: string
  author: PublicUser
  tags: Tag[]
  answerCount: number
  acceptedAnswerId: number | null
  answers: AnswerResponse[]
  createdAt: string
  updatedAt: string
}

/** Detail view of a question; `answers` is populated by GET /api/questions/{id}. */
export type QuestionDetail = QuestionListItem

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface AuthResponse {
  token: string
  user: User
}

export interface LeaderboardEntry {
  rank: number
  name: string
  reputation: number
  acceptedAnswerCount: number
}

export interface ApiErrorBody {
  timestamp: string
  status: number
  error: string
  message: string
  fieldErrors: Record<string, string>
}
