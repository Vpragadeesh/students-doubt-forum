export interface User {
  id: number
  name: string
  email: string
  reputation: number
  role: string
}

/** Public author shape in question/answer payloads (no email). */
export interface PublicUser {
  id: number
  name: string
  reputation: number
  role: string
}

export interface Tag {
  id: number
  name: string
  slug: string
  description: string | null
  questionCount: number
  questionsToday: number
  questionsThisWeek: number
  questionsThisMonth: number
  questionsThisYear: number
}

export interface TopTag {
  name: string
  slug: string
}

export interface CommentResponse {
  id: number
  bodyMd: string
  author: PublicUser
  createdAt: string
}

export interface AnswerResponse {
  id: number
  bodyMd: string
  author: PublicUser
  questionId: number
  upvoteCount: number
  isAccepted: boolean
  upvotedByMe: boolean
  userVote: number | null
  verified: boolean
  comments: CommentResponse[]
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
  comments: CommentResponse[]
  voteScore: number
  userVote: number | null
  viewCount: number
  bookmarked: boolean
  courseCode: string | null
  semester: string | null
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
  id: number
  rank: number
  name: string
  reputation: number
  acceptedAnswerCount: number
}

export interface UserProfile {
  id: number
  name: string
  role: string
  reputation: number
  questionCount: number
  answerCount: number
  acceptedCount: number
  badges: string[]
  topTags: TopTag[]
  createdAt: string | null
}

export interface ApiErrorBody {
  timestamp: string
  status: number
  error: string
  message: string
  fieldErrors: Record<string, string>
}
