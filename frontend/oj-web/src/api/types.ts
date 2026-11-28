export type SubmissionStatus =
  | 'PENDING'
  | 'JUDGING'
  | 'ACCEPTED'
  | 'WRONG_ANSWER'
  | 'TIME_LIMIT_EXCEEDED'
  | 'MEMORY_LIMIT_EXCEEDED'
  | 'RUNTIME_ERROR'
  | 'COMPILATION_ERROR'
  | 'PRESENTATION_ERROR'
  | 'SYSTEM_ERROR'

export type CaseStatus = 'AC' | 'WA' | 'TLE' | 'MLE' | 'RE' | 'PE'

export interface UserView {
  id: number
  username: string
  realName: string
  studentNo: string
  email: string
  role: string
  status: string
}

export interface AuthResponse {
  token: string
  user: UserView
}

export interface ProblemCase {
  order: number
  input: string
  output: string
  hidden?: boolean
}

export interface ProblemView {
  id: number
  problemCode: string
  title: string
  sourceType?: string
  difficulty: string
  timeLimitMs: number
  memoryLimitMb: number
  descriptionMd: string
  inputDesc: string
  outputDesc: string
  hintMd?: string
  tags?: string[]
  visible?: boolean
  favorite?: boolean
  solveStatus?: 'UNTOUCHED' | 'ATTEMPTED' | 'SOLVED'
  submissionCount?: number
  acceptedCount?: number
  samples: ProblemCase[]
  testcases: ProblemCase[]
  createdAt: string
}

export interface TestCaseResultView {
  caseOrder: number
  status: CaseStatus
  executionTime: number
  memoryUsed: number
  input?: string | null
  expectedOutput?: string | null
  actualOutput?: string | null
  hidden: boolean
  message: string
}

export interface SubmissionView {
  id: number
  submissionNo: string
  contestId?: number | null
  problemId: number
  problemTitle: string
  userId: number
  username: string
  language: string
  status: SubmissionStatus
  verdict: SubmissionStatus
  score: number
  executionTime?: number | null
  memoryUsed?: number | null
  compileErrorMessage?: string | null
  runtimeErrorMessage?: string | null
  code?: string | null
  testCaseResults: TestCaseResultView[]
  submittedAt: string
  startedAt?: string | null
  finishedAt?: string | null
}

export interface UserStatsView {
  totalProblems: number
  visibleProblems: number
  hiddenProblems: number
  favoriteCount: number
  solvedCount: number
  attemptedCount: number
  acceptanceRate: number
  byDifficulty: Array<{ name: string; count: number }>
  byTag: Array<{ name: string; count: number }>
}

export interface RankingView {
  range: string
  entries: Array<{
    rank: number
    userId: number
    username: string
    realName: string
    acceptedProblems: number
    attemptedProblems: number
    submissionCount: number
    acceptanceRate: number
  }>
}

export interface ContestView {
  id: number
  contestCode: string
  title: string
  descriptionMd: string
  startTime?: string | null
  endTime?: string | null
  freezeAt?: string | null
  contestType: string
  status: string
  createdBy?: number | null
  memberCount: number
  joined: boolean
  frozen: boolean
  problems: Array<{
    problemId: number
    problemCode: string
    title: string
    score: number
    sortOrder: number
  }>
  createdAt: string
}

export interface ContestRankingView {
  contestId: number
  contestCode: string
  title: string
  contestType: string
  frozen: boolean
  freezeAt?: string | null
  entries: Array<{
    rank: number
    userId: number
    username: string
    realName: string
    totalScore: number
    acceptedProblems: number
    attemptedProblems: number
    submissionCount: number
    penaltyMinutes: number
    acceptanceRate: number
  }>
}

export interface ProblemSolutionCommentView {
  id: number
  userId: number
  username: string
  contentMd: string
  createdAt: string
}

export interface ProblemSolutionView {
  id: number
  problemId: number
  contestId?: number | null
  userId: number
  username: string
  title: string
  contentMd: string
  sourceCode?: string | null
  language?: string | null
  official: boolean
  comments: ProblemSolutionCommentView[]
  createdAt: string
}

export interface ContestAnnouncementView {
  id: number
  contestId: number
  title: string
  contentMd: string
  pinned: boolean
  visible: boolean
  publishedBy: number
  publisherName: string
  createdAt: string
}
