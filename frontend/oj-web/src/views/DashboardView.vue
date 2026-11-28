<script setup lang="ts">
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.css'
import { computed, onMounted, ref, watch } from 'vue'
import { Refresh, Star, StarFilled, UploadFilled, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { get, http, post } from '../api/http'
import CodeEditor from '../components/CodeEditor.vue'
import MarkdownRender from '../components/MarkdownRender.vue'
import type {
  ContestAnnouncementView,
  ContestRankingView,
  ContestView,
  ProblemView,
  ProblemSolutionView,
  RankingView,
  SubmissionStatus,
  SubmissionView,
  UserStatsView
} from '../api/types'
import { useAuthStore } from '../stores/auth'

type ProblemSort = 'NEWEST' | 'TITLE' | 'SUBMISSIONS' | 'ACCEPTED' | 'DIFFICULTY'

const auth = useAuthStore()
const loading = ref(false)
const problems = ref<ProblemView[]>([])
const adminProblems = ref<ProblemView[]>([])
const submissions = ref<SubmissionView[]>([])
const favoriteIds = ref<number[]>([])
const stats = ref<UserStatsView | null>(null)
const ranking = ref<RankingView | null>(null)
const contests = ref<ContestView[]>([])
const contestDetail = ref<ContestView | null>(null)
const contestRanking = ref<ContestRankingView | null>(null)
const contestSubmissions = ref<SubmissionView[]>([])
const contestAnnouncements = ref<ContestAnnouncementView[]>([])
const problemSolutions = ref<ProblemSolutionView[]>([])
const selectedProblemId = ref<number>()
const detail = ref<SubmissionView | null>(null)
const activeTab = ref<'submit' | 'submissions' | 'solutions' | 'admin' | 'contest'>('submit')
const showOnlyErrors = ref(false)
const selectedContestId = ref<number | null>(null)
const contestProblemIds = ref<number[]>([])
const submissionContestId = ref<number | null>(null)
const contestSubmitMode = ref(false)
const solutionCommentDrafts = ref<Record<number, string>>({})

const loginForm = ref({ username: 'admin', password: 'Admin123456', realName: 'Competitive User' })
const filters = ref({
  keyword: '',
  difficulty: '',
  tag: '',
  solveStatus: '',
  favoritesOnly: false,
  sort: 'NEWEST' as ProblemSort
})
const defaultTemplates = {
  cpp: `#include <bits/stdc++.h>
using namespace std;
int main() {
  ios::sync_with_stdio(false);
  cin.tie(nullptr);
  long long a, b;
  cin >> a >> b;
  cout << a + b << '\\n';
  return 0;
}
`,
  java: `import java.util.*;
public class Main {
  public static void main(String[] args) {
    Scanner scanner = new Scanner(System.in);
    long a = scanner.nextLong();
    long b = scanner.nextLong();
    System.out.println(a + b);
  }
}
`,
  python: `a, b = map(int, input().split())
print(a + b)
`
}

const submitForm = ref({
  language: 'cpp',
  code: defaultTemplates.cpp
})

const adminEditId = ref<number | null>(null)
const adminImportJson = ref('')
const adminCaseRows = ref<Array<{ input: string; output: string; hidden: boolean }>>([
  { input: '1 2\n', output: '3\n', hidden: true }
])
const adminForm = ref({
  problemCode: '',
  title: '',
  sourceType: 'LOCAL',
  difficulty: 'BEGINNER',
  timeLimitMs: 1000,
  memoryLimitMb: 256,
  descriptionMd: '',
  inputDesc: '',
  outputDesc: '',
  hintMd: '',
  visible: true,
  tagsText: '数组,字符串',
  sampleInput: '1 2\n',
  sampleOutput: '3\n'
})
const contestForm = ref({
  contestCode: '',
  title: '',
  descriptionMd: '',
  startTime: '',
  endTime: '',
  freezeAt: '',
  contestType: 'ACM',
  status: 'DRAFT',
  problemIds: [] as number[]
})
const solutionForm = ref({
  title: '',
  contentMd: '',
  sourceCode: '',
  language: 'cpp',
  official: false
})
const announcementForm = ref({
  title: '',
  contentMd: '',
  pinned: false
})

const selectedProblem = computed(() => problems.value.find((item) => item.id === selectedProblemId.value) || null)
const isAdmin = computed(() => auth.isAdmin)
const adminStats = computed(() => {
  const total = adminProblems.value.length
  const visible = adminProblems.value.filter((item) => item.visible).length
  return {
    total,
    visible,
    hidden: total - visible
  }
})
const currentFavorite = computed(() => favoriteIds.value.includes(selectedProblemId.value || -1))
const visibleCaseResults = computed(() => {
  const results = detail.value?.testCaseResults ?? []
  return showOnlyErrors.value ? results.filter((item) => item.status !== 'AC') : results
})
const compileHtml = computed(() => hljs.highlightAuto(detail.value?.compileErrorMessage || '').value)
const runtimeHtml = computed(() => hljs.highlightAuto(detail.value?.runtimeErrorMessage || '').value)

watch(
  () => submitForm.value.language,
  (lang) => {
    submitForm.value.code = defaultTemplates[lang as keyof typeof defaultTemplates]
  }
)

watch(
  () => selectedProblemId.value,
  async () => {
    await refreshProblemSolutions()
  }
)

onMounted(async () => {
  await auth.loadMe()
  await refreshAll()
})

function problemQuery() {
  return {
    keyword: filters.value.keyword || undefined,
    difficulty: filters.value.difficulty || undefined,
    tag: filters.value.tag || undefined,
    solveStatus: filters.value.solveStatus || undefined,
    favoritesOnly: filters.value.favoritesOnly || undefined,
    sort: filters.value.sort
  }
}

async function refreshAll() {
  loading.value = true
  try {
    problems.value = await get<ProblemView[]>('/problems', problemQuery())
    contests.value = await get<ContestView[]>('/contests')
    if (!selectedContestId.value && contests.value.length > 0) {
      selectedContestId.value = contests.value[0].id
    }
    if (selectedContestId.value) {
      await refreshContestDetail(selectedContestId.value)
    } else {
      contestDetail.value = null
      contestRanking.value = null
    }
    if (!selectedProblemId.value && problems.value.length > 0) {
      const preferred = problems.value.find((item) => item.problemCode === 'A_PLUS_B')
      selectedProblemId.value = preferred?.id || problems.value[0].id
    }
    await refreshProblemSolutions()
    if (auth.loggedIn) {
      submissions.value = await get<SubmissionView[]>('/submissions')
      favoriteIds.value = await get<number[]>('/favorites')
      stats.value = await get<UserStatsView>('/me/stats')
      ranking.value = await get<RankingView>('/rankings', { range: 'all' })
      if (isAdmin.value) {
        adminProblems.value = await get<ProblemView[]>('/admin/problems', {
          keyword: filters.value.keyword || undefined,
          difficulty: filters.value.difficulty || undefined,
          tag: filters.value.tag || undefined,
          sort: filters.value.sort
        })
      }
    } else {
      submissions.value = []
      favoriteIds.value = []
      stats.value = null
      ranking.value = null
      adminProblems.value = []
    }
  } finally {
    loading.value = false
  }
}

async function refreshContestDetail(id: number) {
  contestDetail.value = await get<ContestView>(`/contests/${id}`)
  contestRanking.value = await get<ContestRankingView>(`/contests/${id}/ranking`)
  contestProblemIds.value = contestDetail.value?.problems.map((item) => item.problemId) ?? []
  contestSubmissions.value = auth.loggedIn ? await get<SubmissionView[]>(`/contests/${id}/submissions`) : []
  contestAnnouncements.value = await get<ContestAnnouncementView[]>(`/contests/${id}/announcements`)
}

async function refreshProblemSolutions() {
  if (!selectedProblemId.value) {
    problemSolutions.value = []
    return
  }
  problemSolutions.value = await get<ProblemSolutionView[]>(`/problems/${selectedProblemId.value}/solutions`)
}

async function login() {
  await auth.login(loginForm.value.username, loginForm.value.password)
  ElMessage.success('登录成功')
  await refreshAll()
}

async function register() {
  await auth.register(loginForm.value.username, loginForm.value.password, loginForm.value.realName)
  ElMessage.success('注册成功')
  await refreshAll()
}

async function submitCode() {
  if (!selectedProblemId.value) return
  const result = await post<SubmissionView>('/submissions', {
    contestId: contestSubmitMode.value ? submissionContestId.value || undefined : undefined,
    problemId: selectedProblemId.value,
    language: submitForm.value.language,
    code: submitForm.value.code
  })
  ElMessage.success(`已提交 ${result.submissionNo}`)
  contestSubmitMode.value = false
  submissionContestId.value = null
  await openSubmission(result.id)
  activeTab.value = 'submissions'
  await refreshSubmissions()
}

async function refreshSubmissions() {
  submissions.value = auth.loggedIn ? await get<SubmissionView[]>('/submissions') : []
}

async function openSubmission(id: number) {
  detail.value = await get<SubmissionView>(`/submissions/${id}`)
}

async function selectContest(id: number) {
  selectedContestId.value = id
  await refreshContestDetail(id)
}

async function joinContest(id: number) {
  if (!auth.loggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  await post(`/contests/${id}/join`)
  ElMessage.success('已报名竞赛')
  await refreshAll()
}

function openContestProblem(problemId: number) {
  selectedProblemId.value = problemId
  submissionContestId.value = selectedContestId.value
  contestSubmitMode.value = true
  activeTab.value = 'submit'
}

function contestRuleLabel(value?: string | null) {
  return value === 'IOI' ? 'IOI' : 'ACM'
}

function resetSolutionForm() {
  solutionForm.value = {
    title: '',
    contentMd: '',
    sourceCode: '',
    language: 'cpp',
    official: false
  }
}

function resetAnnouncementForm() {
  announcementForm.value = {
    title: '',
    contentMd: '',
    pinned: false
  }
}

async function createSolution() {
  if (!auth.loggedIn || !selectedProblemId.value) {
    ElMessage.warning('请先登录并选择题目')
    return
  }
  await post(`/problems/${selectedProblemId.value}/solutions`, {
    title: solutionForm.value.title,
    contentMd: solutionForm.value.contentMd,
    sourceCode: solutionForm.value.sourceCode,
    language: solutionForm.value.language,
    official: solutionForm.value.official,
    contestId: selectedContestId.value || undefined
  })
  ElMessage.success('题解已发布')
  resetSolutionForm()
  await refreshProblemSolutions()
}

async function replySolution(solutionId: number) {
  if (!auth.loggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  const contentMd = solutionCommentDrafts.value[solutionId] || ''
  if (!contentMd.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  const updated = await post<ProblemSolutionView>(`/problems/solutions/${solutionId}/comments`, { contentMd })
  solutionCommentDrafts.value[solutionId] = ''
  problemSolutions.value = problemSolutions.value.map((item) => (item.id === updated.id ? updated : item))
}

async function createAnnouncement() {
  if (!isAdmin.value || !selectedContestId.value) {
    ElMessage.warning('请先选择竞赛')
    return
  }
  await post(`/admin/contests/${selectedContestId.value}/announcements`, {
    title: announcementForm.value.title,
    contentMd: announcementForm.value.contentMd,
    pinned: announcementForm.value.pinned
  })
  ElMessage.success('公告已发布')
  resetAnnouncementForm()
  await refreshContestDetail(selectedContestId.value)
}

function resetContestForm() {
  contestForm.value = {
    contestCode: '',
    title: '',
    descriptionMd: '',
    startTime: '',
    endTime: '',
    freezeAt: '',
    contestType: 'ACM',
    status: 'DRAFT',
    problemIds: []
  }
}

async function saveContest() {
  const payload = {
    contestCode: contestForm.value.contestCode,
    title: contestForm.value.title,
    descriptionMd: contestForm.value.descriptionMd,
    startTime: contestForm.value.startTime || null,
    endTime: contestForm.value.endTime || null,
    freezeAt: contestForm.value.freezeAt || null,
    contestType: contestForm.value.contestType,
    status: contestForm.value.status,
    problemIds: contestForm.value.problemIds,
    problems: contestForm.value.problemIds.map((problemId, index) => ({
      problemId,
      score: 100,
      sortOrder: index + 1
    }))
  }
  await post('/admin/contests', payload)
  ElMessage.success('竞赛已创建')
  resetContestForm()
  await refreshAll()
}

async function toggleFavorite(problemId: number) {
  if (!auth.loggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  if (favoriteIds.value.includes(problemId)) {
    await http.delete(`/favorites/${problemId}`)
    favoriteIds.value = favoriteIds.value.filter((id) => id !== problemId)
  } else {
    await http.post(`/favorites/${problemId}`)
    favoriteIds.value = [...favoriteIds.value, problemId]
  }
}

function labelDifficulty(value: string) {
  return (
    {
      BEGINNER: '入门',
      EASY: '简单',
      MEDIUM: '中等',
      HARD: '困难',
      EPIC: '史诗'
    }[value] || value
  )
}

function statusTag(status: SubmissionStatus) {
  switch (status) {
    case 'ACCEPTED':
      return 'success'
    case 'PENDING':
      return 'info'
    case 'JUDGING':
      return 'warning'
    default:
      return 'danger'
  }
}

function caseTag(status: string) {
  switch (status) {
    case 'AC':
      return 'success'
    case 'PE':
      return 'warning'
    default:
      return 'danger'
  }
}

function runtimeLabel(message?: string | null) {
  if (!message) return '运行时错误'
  if (message.includes('Segmentation Fault')) return '段错误'
  if (message.includes('Floating Point Exception')) return '浮点异常'
  return '运行时错误'
}

function formatCaseText(value?: string | null) {
  return value == null || value === '' ? '隐藏' : value
}

function resetAdminForm() {
  adminEditId.value = null
  adminForm.value = {
    problemCode: '',
    title: '',
    sourceType: 'LOCAL',
    difficulty: 'BEGINNER',
    timeLimitMs: 1000,
    memoryLimitMb: 256,
    descriptionMd: '',
    inputDesc: '',
    outputDesc: '',
    hintMd: '',
    visible: true,
    tagsText: '数组,字符串',
    sampleInput: '1 2\n',
    sampleOutput: '3\n'
  }
  adminCaseRows.value = [{ input: '1 2\n', output: '3\n', hidden: true }]
}

function editAdminProblem(problem: ProblemView) {
  adminEditId.value = problem.id
  adminForm.value = {
    problemCode: problem.problemCode,
    title: problem.title,
    sourceType: problem.sourceType || 'LOCAL',
    difficulty: problem.difficulty,
    timeLimitMs: problem.timeLimitMs,
    memoryLimitMb: problem.memoryLimitMb,
    descriptionMd: problem.descriptionMd,
    inputDesc: problem.inputDesc,
    outputDesc: problem.outputDesc,
    hintMd: problem.hintMd || '',
    visible: problem.visible ?? true,
    tagsText: (problem.tags || []).join(','),
    sampleInput: problem.samples?.[0]?.input || '',
    sampleOutput: problem.samples?.[0]?.output || ''
  }
  adminCaseRows.value = (problem.testcases || []).map((item) => ({
    input: item.input || '',
    output: item.output || '',
    hidden: item.hidden ?? true
  }))
  if (adminCaseRows.value.length === 0) {
    adminCaseRows.value = [{ input: '', output: '', hidden: true }]
  }
}

function adminPayload() {
  return {
    problemCode: adminForm.value.problemCode,
    title: adminForm.value.title,
    sourceType: adminForm.value.sourceType,
    difficulty: adminForm.value.difficulty,
    timeLimitMs: adminForm.value.timeLimitMs,
    memoryLimitMb: adminForm.value.memoryLimitMb,
    descriptionMd: adminForm.value.descriptionMd,
    inputDesc: adminForm.value.inputDesc,
    outputDesc: adminForm.value.outputDesc,
    hintMd: adminForm.value.hintMd,
    visible: adminForm.value.visible,
    tags: adminForm.value.tagsText.split(',').map((item) => item.trim()).filter(Boolean),
    samples: [{ input: adminForm.value.sampleInput, output: adminForm.value.sampleOutput, hidden: false }],
    testcases: adminCaseRows.value.map((item) => ({ input: item.input, output: item.output, hidden: item.hidden }))
  }
}

async function saveAdminProblem() {
  const payload = adminPayload()
  if (adminEditId.value) {
    await http.put(`/admin/problems/${adminEditId.value}`, payload)
    ElMessage.success('题目已更新')
  } else {
    await post('/admin/problems', payload)
    ElMessage.success('题目已创建')
  }
  resetAdminForm()
  await refreshAll()
}

async function deleteAdminProblem(id: number) {
  await http.delete(`/admin/problems/${id}`)
  ElMessage.success('题目已删除')
  await refreshAll()
}

async function exportAdminProblems() {
  const response = await http.get('/admin/problems/export')
  const blob = new Blob([JSON.stringify(response.data.data, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'problems.json'
  a.click()
  URL.revokeObjectURL(url)
}

async function importAdminProblems() {
  await post('/admin/problems/import', { payload: adminImportJson.value })
  ElMessage.success('题库导入完成')
  adminImportJson.value = ''
  await refreshAll()
}

</script>

<template>
  <div class="page">
    <div class="page-bg" aria-hidden="true"></div>
    <div class="page-overlay" aria-hidden="true"></div>
    <header class="topbar">
      <div>
        <h1>竞赛刷题 OJ</h1>
        <p>题库、提交、判题、统计、排行榜</p>
      </div>
      <div class="account">
        <el-tag v-if="auth.user" type="success">{{ auth.user.realName || auth.user.username }} · {{ auth.user.role }}</el-tag>
        <el-button v-if="auth.user" @click="auth.logout()">退出</el-button>
      </div>
    </header>

    <main class="layout">
      <aside class="side">
        <section class="panel compact">
          <div class="panel-head">
            <h2>账号</h2>
            <el-icon><User /></el-icon>
          </div>
          <el-form v-if="!auth.loggedIn" label-position="top">
            <el-form-item label="用户名">
              <el-input v-model="loginForm.username" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="loginForm.password" type="password" show-password />
            </el-form-item>
            <el-button type="primary" @click="login">登录</el-button>
            <el-button @click="register">注册</el-button>
          </el-form>
          <div v-else class="account-card">
            <strong>{{ auth.user?.realName || auth.user?.username }}</strong>
            <span>{{ auth.user?.username }}</span>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h2>筛选</h2>
            <el-button :icon="Refresh" circle @click="refreshAll" />
          </div>
          <div class="filter-stack">
            <el-input v-model="filters.keyword" placeholder="搜索题目 / 描述 / 标签" clearable @change="refreshAll" />
            <div class="grid-2">
              <el-select v-model="filters.difficulty" placeholder="难度" clearable @change="refreshAll">
                <el-option label="入门" value="BEGINNER" />
                <el-option label="简单" value="EASY" />
                <el-option label="中等" value="MEDIUM" />
                <el-option label="困难" value="HARD" />
                <el-option label="史诗" value="EPIC" />
              </el-select>
              <el-input v-model="filters.tag" placeholder="标签" clearable @change="refreshAll" />
            </div>
            <div class="grid-2">
              <el-select v-model="filters.solveStatus" placeholder="做题状态" clearable @change="refreshAll">
                <el-option label="未做" value="UNTOUCHED" />
                <el-option label="尝试过" value="ATTEMPTED" />
                <el-option label="已通过" value="SOLVED" />
              </el-select>
              <el-select v-model="filters.sort" placeholder="排序" @change="refreshAll">
                <el-option label="最新" value="NEWEST" />
                <el-option label="题目名" value="TITLE" />
                <el-option label="提交数" value="SUBMISSIONS" />
                <el-option label="通过数" value="ACCEPTED" />
                <el-option label="难度" value="DIFFICULTY" />
              </el-select>
            </div>
            <el-switch v-model="filters.favoritesOnly" inline-prompt active-text="只看收藏" inactive-text="全部题目" @change="refreshAll" />
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h2>排行榜</h2>
            <el-tag>{{ ranking?.range || 'all' }}</el-tag>
          </div>
          <el-table v-if="ranking" :data="ranking.entries" size="small" height="260">
            <el-table-column prop="rank" label="#" width="60" />
            <el-table-column prop="username" label="用户" />
            <el-table-column prop="acceptedProblems" label="AC" width="70" />
            <el-table-column prop="submissionCount" label="提交" width="80" />
            <el-table-column prop="acceptanceRate" label="通过率" width="90">
              <template #default="{ row }">{{ Math.round((row.acceptanceRate || 0) * 100) }}%</template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="stats" class="panel">
          <div class="panel-head">
            <h2>做题统计</h2>
          </div>
          <p>通过 {{ stats.solvedCount }} 题，尝试 {{ stats.attemptedCount }} 题，收藏 {{ stats.favoriteCount }} 题</p>
          <p>通过率 {{ Math.round((stats.acceptanceRate || 0) * 100) }}%</p>
          <el-divider />
          <p>难度分布</p>
          <div class="mini-tags">
            <el-tag v-for="item in stats.byDifficulty" :key="item.name">{{ labelDifficulty(item.name) }}: {{ item.count }}</el-tag>
          </div>
        </section>
      </aside>

      <section class="work">
        <article v-if="selectedProblem" class="statement">
          <div class="statement-title">
            <div>
              <h2>{{ selectedProblem.title }}</h2>
              <p>{{ selectedProblem.problemCode }} · {{ labelDifficulty(selectedProblem.difficulty) }}</p>
            </div>
            <div class="problem-actions">
              <el-button text @click="toggleFavorite(selectedProblem.id)">
                <el-icon>
                  <StarFilled v-if="currentFavorite" />
                  <Star v-else />
                </el-icon>
                {{ currentFavorite ? '已收藏' : '收藏' }}
              </el-button>
              <el-tag>{{ selectedProblem.timeLimitMs }}ms / {{ selectedProblem.memoryLimitMb }}MB</el-tag>
            </div>
          </div>
          <MarkdownRender :content="selectedProblem.descriptionMd" />
          <h3>输入格式</h3>
          <MarkdownRender :content="selectedProblem.inputDesc" />
          <h3>输出格式</h3>
          <MarkdownRender :content="selectedProblem.outputDesc" />
          <h3>样例</h3>
          <div class="sample-grid">
            <div v-for="sample in selectedProblem.samples" :key="sample.order" class="sample-card">
              <label>样例 {{ sample.order }}</label>
              <el-divider content-position="left">输入</el-divider>
              <pre>{{ sample.input }}</pre>
              <el-divider content-position="left">输出</el-divider>
              <pre>{{ sample.output }}</pre>
            </div>
          </div>
        </article>

        <el-tabs v-model="activeTab" class="tabs">
          <el-tab-pane label="提交" name="submit">
            <el-alert v-if="!auth.loggedIn" title="请先登录后再提交" type="warning" show-icon />
            <div v-else class="submit-grid">
              <el-select v-model="submitForm.language">
                <el-option label="C++17" value="cpp" />
                <el-option label="Java 17" value="java" />
                <el-option label="Python 3" value="python" />
              </el-select>
              <el-button type="primary" :icon="UploadFilled" @click="submitCode">提交</el-button>
              <div class="code-editor-shell">
                <CodeEditor v-model="submitForm.code" :language="submitForm.language" height="520px" />
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="提交记录" name="submissions">
            <div class="panel-head">
              <h2>最近提交</h2>
              <el-button :icon="Refresh" @click="refreshSubmissions">刷新</el-button>
            </div>
            <p class="panel-subtitle">
              耗时 = 内核报告的真实 CPU 时间（user + sys），不含容器启动开销；内存 = 进程峰值 RSS。
              小程序显示 0 ms 是正常的——它确实没跑满一毫秒。
            </p>
            <el-table :data="submissions" highlight-current-row @row-click="(row: SubmissionView) => openSubmission(row.id)">
              <el-table-column prop="submissionNo" label="#" width="150" show-overflow-tooltip />
              <el-table-column prop="problemTitle" label="题目" min-width="120" show-overflow-tooltip />
              <el-table-column prop="language" label="语言" width="80" />
              <el-table-column prop="status" label="状态" width="150">
                <template #default="{ row }">
                  <el-tag :type="statusTag(row.status)">{{ row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="score" label="分数" width="70" />
              <el-table-column label="耗时" width="90">
                <template #default="{ row }">{{ row.executionTime ?? 0 }} ms</template>
              </el-table-column>
              <el-table-column label="内存" width="100">
                <template #default="{ row }">{{ row.memoryUsed ?? 0 }} KB</template>
              </el-table-column>
            </el-table>

            <section v-if="detail" class="statement detail-panel">
              <div class="statement-title">
                <div>
                  <h2>{{ detail.problemTitle }}</h2>
                  <p>{{ detail.submissionNo }} · {{ detail.language }}</p>
                </div>
                <el-tag :type="statusTag(detail.status)">{{ detail.status }}</el-tag>
              </div>

              <el-descriptions :column="3" border>
                <el-descriptions-item label="分数">{{ detail.score }}</el-descriptions-item>
                <el-descriptions-item label="运行时间">{{ detail.executionTime ?? 0 }} ms</el-descriptions-item>
                <el-descriptions-item label="内存">{{ detail.memoryUsed ?? 0 }} KB</el-descriptions-item>
                <el-descriptions-item label="提交时间">{{ detail.submittedAt }}</el-descriptions-item>
                <el-descriptions-item label="开始时间">{{ detail.startedAt || '-' }}</el-descriptions-item>
                <el-descriptions-item label="结束时间">{{ detail.finishedAt || '-' }}</el-descriptions-item>
              </el-descriptions>

              <template v-if="detail.status === 'COMPILATION_ERROR'">
                <h3>编译错误</h3>
                <pre class="error-code" v-html="compileHtml"></pre>
              </template>

              <template v-else-if="detail.status === 'RUNTIME_ERROR'">
                <h3>{{ runtimeLabel(detail.runtimeErrorMessage) }}</h3>
                <pre class="error-code" v-html="runtimeHtml"></pre>
              </template>

              <template v-else-if="detail.status === 'SYSTEM_ERROR'">
                <h3>系统错误</h3>
                <pre class="error-code">{{ detail.runtimeErrorMessage || '系统错误' }}</pre>
              </template>

              <template v-else-if="detail.status === 'PRESENTATION_ERROR'">
                <h3>格式错误</h3>
                <pre class="error-code">{{ detail.runtimeErrorMessage || '输出格式不符合要求' }}</pre>
              </template>

              <h3>提交代码</h3>
              <pre class="source-code">{{ detail.code || '（无代码记录）' }}</pre>

              <h3>测试用例详情</h3>
              <div class="toolbar">
                <el-switch v-model="showOnlyErrors" inline-prompt active-text="只看错误" inactive-text="看全部" />
              </div>
              <el-table :data="visibleCaseResults" row-key="caseOrder" border>
                <el-table-column type="expand">
                  <template #default="{ row }">
                    <div class="case-expand">
                      <div>
                        <strong>输入</strong>
                        <pre>{{ formatCaseText(row.input) }}</pre>
                      </div>
                      <div>
                        <strong>期望输出</strong>
                        <pre>{{ formatCaseText(row.expectedOutput) }}</pre>
                      </div>
                      <div>
                        <strong>实际输出</strong>
                        <pre>{{ formatCaseText(row.actualOutput) }}</pre>
                      </div>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="caseOrder" label="#" width="70" />
                <el-table-column prop="status" label="状态" width="100">
                  <template #default="{ row }">
                    <el-tag :type="caseTag(row.status)">{{ row.status }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="executionTime" label="时间 (ms)" width="120" />
                <el-table-column prop="memoryUsed" label="内存 (KB)" width="120" />
                <el-table-column prop="message" label="说明" />
              </el-table>
            </section>
          </el-tab-pane>

          <el-tab-pane label="题解" name="solutions">
            <div class="solution-layout">
              <section class="panel solution-list-panel">
                <div class="panel-head">
                  <h2>{{ selectedProblem?.title || '请选择题目' }} 的题解</h2>
                  <el-button :icon="Refresh" circle @click="refreshProblemSolutions" />
                </div>
                <p class="panel-subtitle">公开题解、官方题解和讨论回复会集中展示在这里。</p>
                <div class="solution-summary">
                  <el-tag type="info">共 {{ problemSolutions.length }} 条</el-tag>
                  <el-tag type="success">{{ selectedProblem?.problemCode || '未选题' }}</el-tag>
                </div>
                <div v-if="auth.loggedIn" class="solution-editor">
                  <el-input v-model="solutionForm.title" placeholder="题解标题" />
                  <div class="grid-2">
                    <el-select v-model="solutionForm.language">
                      <el-option label="C++" value="cpp" />
                      <el-option label="Java" value="java" />
                      <el-option label="Python" value="python" />
                    </el-select>
                    <el-switch v-model="solutionForm.official" inline-prompt active-text="官方" inactive-text="普通" />
                  </div>
                  <MarkdownRender :content="solutionForm.contentMd || '题解内容预览'" />
                  <el-input v-model="solutionForm.contentMd" type="textarea" :rows="6" placeholder="题解内容（Markdown）" />
                  <el-input v-model="solutionForm.sourceCode" type="textarea" :rows="5" placeholder="代码（可选）" />
                  <div class="admin-actions admin-toolbar">
                    <el-button type="primary" @click="createSolution">发布题解</el-button>
                    <el-button @click="resetSolutionForm">重置</el-button>
                  </div>
                </div>
                <div v-else class="solution-empty">
                  请先登录后再发布题解。
                </div>
                <div v-for="solution in problemSolutions" :key="solution.id" class="solution-card">
                  <div class="solution-card-head">
                    <div>
                      <strong>{{ solution.title }}</strong>
                      <p>{{ solution.username }} · {{ solution.language || 'Markdown' }} · {{ solution.createdAt }}</p>
                    </div>
                    <el-tag :type="solution.official ? 'success' : 'info'">{{ solution.official ? '官方题解' : '题解' }}</el-tag>
                  </div>
                  <MarkdownRender :content="solution.contentMd" />
                  <pre v-if="solution.sourceCode" class="source-code">{{ solution.sourceCode }}</pre>
                  <div class="solution-comments">
                    <div class="solution-comment-title">
                      <span>评论 {{ solution.comments.length }}</span>
                    </div>
                    <div v-for="comment in solution.comments" :key="comment.id" class="solution-comment">
                      <strong>{{ comment.username }}</strong>
                      <span>{{ comment.createdAt }}</span>
                      <p>{{ comment.contentMd }}</p>
                    </div>
                    <div v-if="auth.loggedIn" class="solution-comment-editor">
                      <el-input
                        v-model="solutionCommentDrafts[solution.id]"
                        type="textarea"
                        :rows="3"
                        placeholder="写下你的评论"
                      />
                      <el-button type="primary" @click="replySolution(solution.id)">回复</el-button>
                    </div>
                  </div>
                </div>
              </section>
            </div>
          </el-tab-pane>

          <el-tab-pane label="竞赛" name="contest">
            <div class="contest-layout">
              <section class="panel contest-list-panel">
                <div class="panel-head">
                  <h2>竞赛列表</h2>
                  <el-button :icon="Refresh" circle @click="refreshAll" />
                </div>
                <p class="panel-subtitle">查看竞赛、报名并进入题目，提交会自动带上竞赛编号。</p>
                <div class="contest-summary">
                  <el-tag type="info">总计 {{ contests.length }}</el-tag>
                  <el-tag type="success">{{ contestDetail?.status || '未选择' }}</el-tag>
                </div>
                <button
                  v-for="contest in contests"
                  :key="contest.id"
                  class="contest-row"
                  :class="{ active: selectedContestId === contest.id }"
                  @click="selectContest(contest.id)"
                >
                  <strong>{{ contest.title }}</strong>
                  <span>{{ contest.contestCode }} · {{ contest.memberCount }} 人</span>
                  <small>{{ contest.status }}</small>
                </button>
              </section>

              <section class="panel contest-detail-panel" v-if="contestDetail">
                <div class="panel-head">
                  <h2>{{ contestDetail.title }}</h2>
                  <div class="problem-actions">
                    <el-tag>{{ contestRuleLabel(contestDetail.contestType) }}</el-tag>
                    <el-tag :type="contestDetail.frozen ? 'warning' : 'info'">{{ contestDetail.frozen ? '封榜中' : contestDetail.status }}</el-tag>
                    <el-button v-if="auth.loggedIn && !contestDetail.joined" type="primary" @click="joinContest(contestDetail.id)">
                      报名竞赛
                    </el-button>
                    <el-tag v-else type="success">已报名</el-tag>
                  </div>
                </div>
                <p class="panel-subtitle">
                  {{ contestDetail.contestCode }} · {{ contestDetail.memberCount }} 人 · {{ contestRuleLabel(contestDetail.contestType) }} ·
                  {{ contestDetail.startTime || '未设置开始时间' }} ~ {{ contestDetail.endTime || '未设置结束时间' }}
                </p>
                <MarkdownRender :content="contestDetail.descriptionMd" />

                <div class="contest-problem-head">
                  <h3>赛后公告</h3>
                  <span>{{ contestAnnouncements.length }} 条</span>
                </div>
                <div class="announcement-list">
                  <div v-for="item in contestAnnouncements" :key="item.id" class="announcement-card">
                    <div class="announcement-card-head">
                      <strong>{{ item.title }}</strong>
                      <el-tag :type="item.pinned ? 'warning' : 'info'">{{ item.pinned ? '置顶' : '普通' }}</el-tag>
                    </div>
                    <p class="panel-subtitle">{{ item.publisherName }} · {{ item.createdAt }}</p>
                    <MarkdownRender :content="item.contentMd" />
                  </div>
                </div>

                <div class="contest-problem-head">
                  <h3>竞赛题目</h3>
                  <span>{{ contestDetail.problems.length }} 题</span>
                </div>
                <div class="contest-problem-list">
                  <button
                    v-for="problem in contestDetail.problems"
                    :key="problem.problemId"
                    class="problem-row contest-problem-row"
                    @click="openContestProblem(problem.problemId)"
                  >
                    <strong>{{ problem.problemCode }}</strong>
                    <span>{{ problem.title }}</span>
                    <small>{{ problem.score }} 分 · #{{ problem.sortOrder }}</small>
                  </button>
                </div>

                <div class="contest-problem-head">
                  <h3>实时排行榜</h3>
                  <span>{{ contestRanking?.entries.length || 0 }} 人</span>
                </div>
                <el-table v-if="contestRanking" :data="contestRanking.entries" size="small" height="280">
                  <el-table-column prop="rank" label="#" width="60" />
                  <el-table-column prop="username" label="用户" />
                  <el-table-column prop="totalScore" label="得分" width="80" />
                  <el-table-column prop="acceptedProblems" label="AC" width="70" />
                  <el-table-column prop="attemptedProblems" label="尝试" width="80" />
                  <el-table-column prop="submissionCount" label="提交" width="80" />
                  <el-table-column prop="penaltyMinutes" label="罚时" width="80" />
                  <el-table-column prop="acceptanceRate" label="通过率" width="90">
                    <template #default="{ row }">{{ Math.round((row.acceptanceRate || 0) * 100) }}%</template>
                  </el-table-column>
                </el-table>

                <div class="contest-problem-head">
                  <h3>竞赛提交</h3>
                  <span>{{ contestSubmissions.length }} 条</span>
                </div>
                <el-table :data="contestSubmissions" size="small" height="260">
                  <el-table-column prop="submissionNo" label="#" width="180" />
                  <el-table-column prop="problemTitle" label="题目" />
                  <el-table-column prop="language" label="语言" width="100" />
                  <el-table-column prop="status" label="状态" width="140">
                    <template #default="{ row }">
                      <el-tag :type="statusTag(row.status)">{{ row.status }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="score" label="分数" width="80" />
                  <el-table-column prop="submittedAt" label="时间" width="180" />
                </el-table>
              </section>

              <section v-if="isAdmin" class="panel contest-admin-panel">
                <div class="panel-head">
                  <h2>竞赛管理</h2>
                </div>
                <p class="panel-subtitle">创建竞赛并绑定当前题库中的题目。</p>
                <div class="admin-form-grid contest-form-grid">
                  <el-input v-model="contestForm.contestCode" placeholder="竞赛编号" />
                  <el-input v-model="contestForm.title" placeholder="竞赛标题" />
                  <el-input v-model="contestForm.startTime" placeholder="开始时间 (YYYY-MM-DD HH:mm:ss)" />
                  <el-input v-model="contestForm.endTime" placeholder="结束时间 (YYYY-MM-DD HH:mm:ss)" />
                  <el-input v-model="contestForm.freezeAt" placeholder="封榜时间 (可选)" />
                  <el-select v-model="contestForm.contestType">
                    <el-option label="ACM" value="ACM" />
                    <el-option label="IOI" value="IOI" />
                  </el-select>
                  <el-select v-model="contestForm.status">
                    <el-option label="草稿" value="DRAFT" />
                    <el-option label="已发布" value="PUBLISHED" />
                    <el-option label="进行中" value="RUNNING" />
                    <el-option label="已结束" value="FINISHED" />
                  </el-select>
                </div>
                <el-select v-model="contestForm.problemIds" multiple filterable placeholder="选择竞赛题目">
                  <el-option
                    v-for="problem in problems"
                    :key="problem.id"
                    :label="`${problem.problemCode} · ${problem.title}`"
                    :value="problem.id"
                  />
                </el-select>
                <el-input v-model="contestForm.descriptionMd" type="textarea" :rows="5" placeholder="竞赛说明" />
                <div class="admin-actions admin-toolbar">
                  <el-button type="primary" @click="saveContest">创建竞赛</el-button>
                  <el-button @click="resetContestForm">重置</el-button>
                </div>
                <el-divider>赛后公告</el-divider>
                <el-input v-model="announcementForm.title" placeholder="公告标题" />
                <el-input v-model="announcementForm.contentMd" type="textarea" :rows="6" placeholder="公告内容（Markdown）" />
                <el-switch v-model="announcementForm.pinned" inline-prompt active-text="置顶" inactive-text="普通" />
                <div class="admin-actions admin-toolbar">
                  <el-button type="success" @click="createAnnouncement">发布公告</el-button>
                  <el-button @click="resetAnnouncementForm">重置公告</el-button>
                </div>
              </section>
            </div>
          </el-tab-pane>

          <el-tab-pane v-if="isAdmin" label="题库管理" name="admin">
            <div class="admin-layout">
              <section class="panel admin-panel admin-list-panel">
                <div class="panel-head">
                  <h2>题目列表</h2>
                  <el-button :icon="Refresh" circle @click="refreshAll" />
                </div>
                <p class="panel-subtitle">维护题库、导入导出、控制公开状态</p>
                <div class="admin-summary">
                  <el-tag type="info">总计 {{ adminStats.total }}</el-tag>
                  <el-tag type="success">公开 {{ adminStats.visible }}</el-tag>
                  <el-tag type="danger">私有 {{ adminStats.hidden }}</el-tag>
                </div>
                <div class="admin-actions admin-toolbar">
                  <el-button type="primary" @click="resetAdminForm">新建题目</el-button>
                  <el-button @click="exportAdminProblems">导出 JSON</el-button>
                </div>
                <el-table :data="adminProblems" height="520" @row-click="(row: ProblemView) => editAdminProblem(row)">
                  <el-table-column prop="problemCode" label="题号" width="140" />
                  <el-table-column prop="title" label="标题" />
                  <el-table-column prop="difficulty" label="难度" width="110">
                    <template #default="{ row }">{{ labelDifficulty(row.difficulty) }}</template>
                  </el-table-column>
                  <el-table-column prop="visible" label="公开" width="80">
                    <template #default="{ row }">
                      <el-tag :type="row.visible ? 'success' : 'info'">{{ row.visible ? '公开' : '私有' }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="标签">
                    <template #default="{ row }">
                      {{ (row.tags || []).join(', ') }}
                    </template>
                  </el-table-column>
                  <el-table-column width="110" label="操作">
                    <template #default="{ row }">
                      <el-button text type="danger" @click.stop="deleteAdminProblem(row.id)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </section>

              <section class="panel admin-panel admin-editor-panel">
                <div class="panel-head">
                  <h2>{{ adminEditId ? '编辑题目' : '新建题目' }}</h2>
                </div>
                <p class="panel-subtitle">基础信息、题面与测试用例分区展示，编辑时更容易扫描。</p>
                <div class="admin-form-grid">
                  <el-input v-model="adminForm.problemCode" placeholder="题号" />
                  <el-input v-model="adminForm.title" placeholder="标题" />
                  <el-input v-model="adminForm.sourceType" placeholder="来源" />
                  <el-select v-model="adminForm.difficulty">
                    <el-option label="入门" value="BEGINNER" />
                    <el-option label="简单" value="EASY" />
                    <el-option label="中等" value="MEDIUM" />
                    <el-option label="困难" value="HARD" />
                    <el-option label="史诗" value="EPIC" />
                  </el-select>
                  <el-input-number v-model="adminForm.timeLimitMs" :min="100" :max="10000" />
                  <el-input-number v-model="adminForm.memoryLimitMb" :min="32" :max="2048" />
                  <el-switch v-model="adminForm.visible" inline-prompt active-text="公开" inactive-text="私有" />
                  <el-input v-model="adminForm.tagsText" placeholder="标签，逗号分隔" />
                </div>
                <el-input v-model="adminForm.descriptionMd" type="textarea" :rows="5" placeholder="题目描述" />
                <div class="grid-2">
                  <el-input v-model="adminForm.inputDesc" type="textarea" :rows="3" placeholder="输入格式" />
                  <el-input v-model="adminForm.outputDesc" type="textarea" :rows="3" placeholder="输出格式" />
                </div>
                <el-input v-model="adminForm.hintMd" type="textarea" :rows="3" placeholder="提示" />
                <el-divider>样例</el-divider>
                <div class="grid-2">
                  <el-input v-model="adminForm.sampleInput" type="textarea" :rows="3" placeholder="样例输入" />
                  <el-input v-model="adminForm.sampleOutput" type="textarea" :rows="3" placeholder="样例输出" />
                </div>
                <el-divider>测试用例</el-divider>
                <div class="admin-actions admin-toolbar">
                  <el-button @click="adminCaseRows.push({ input: '', output: '', hidden: true })">新增测试用例</el-button>
                </div>
                <div v-for="(row, index) in adminCaseRows" :key="index" class="case-row">
                  <el-input v-model="row.input" type="textarea" :rows="3" placeholder="输入" />
                  <el-input v-model="row.output" type="textarea" :rows="3" placeholder="输出" />
                  <el-switch v-model="row.hidden" inline-prompt active-text="隐藏" inactive-text="公开" />
                  <el-button text type="danger" @click="adminCaseRows.splice(index, 1)">删除</el-button>
                </div>
                <div class="admin-actions admin-toolbar">
                  <el-button type="primary" @click="saveAdminProblem">{{ adminEditId ? '保存修改' : '创建题目' }}</el-button>
                  <el-button @click="resetAdminForm">重置</el-button>
                </div>
                <el-divider>导入 JSON</el-divider>
                <el-input v-model="adminImportJson" type="textarea" :rows="8" placeholder="粘贴题库 JSON" />
                <div class="admin-actions admin-toolbar">
                  <el-button type="warning" @click="importAdminProblems">导入题库</el-button>
                </div>
              </section>
            </div>
          </el-tab-pane>
        </el-tabs>
      </section>
    </main>
  </div>
</template>
