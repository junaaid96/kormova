/** Wire types mirroring the Kormova API (see /v3/api-docs). */
export type Role = 'CANDIDATE' | 'EMPLOYER' | 'ADMIN';
export type Category =
  | 'ENGINEERING' | 'DATA_AI' | 'DESIGN' | 'PRODUCT' | 'MARKETING' | 'SALES' | 'CUSTOMER_SUCCESS' | 'FINANCE' | 'PEOPLE' | 'OPERATIONS';
export type EmploymentType = 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP';
export type WorkMode = 'ONSITE' | 'HYBRID' | 'REMOTE';
export type Level = 'ENTRY' | 'MID' | 'SENIOR' | 'LEAD';
export type JobStatus = 'DRAFT' | 'PENDING_REVIEW' | 'PUBLISHED' | 'CLOSED' | 'REJECTED';
export type Stage = 'APPLIED' | 'SCREENING' | 'INTERVIEW' | 'OFFER' | 'HIRED' | 'REJECTED' | 'WITHDRAWN';
export type InterviewMode = 'VIDEO' | 'PHONE' | 'ONSITE';
export type InterviewStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED';

export interface ProblemDetail { type?: string; title?: string; status?: number; detail?: string; errors?: Record<string, string>; }
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }
export interface LabelValue { key: string; label: string; value: number; }
export interface Point { date: string; value: number; }

export interface UserView {
  id: number; email: string; fullName: string; role: Role; headline?: string; location?: string; avatarColor?: string;
  companyId?: number; companyName?: string; companySlug?: string;
}
export interface AuthResponse { token: string; user: UserView; }

export interface CompanyRef { id: number; slug: string; name: string; brandColor: string; verified: boolean; industry: string; }
export interface JobCard {
  id: number; slug: string; title: string; summary: string; company: CompanyRef; category: Category; categoryLabel: string;
  employmentType: EmploymentType; workMode: WorkMode; level: Level; location: string; salaryMin?: number; salaryMax?: number;
  currency: string; skills: string[]; featured: boolean; publishedAt: string; matchScore?: number; saved: boolean; applied: boolean;
}
export interface Responsiveness { avgResponseDays?: number; responseRate?: number; sampleSize: number; label: string; }
export interface SalaryComparison { marketMedian?: number; jobMidpoint?: number; percentDiff?: number; sampleSize: number; label: string; }
export interface JobDetail extends Omit<JobCard, 'matchScore'> {
  description: string; responsibilities: string; requirements: string; benefits: string; companyTagline?: string; companySize?: string;
  companyHeadquarters?: string; openings: number; status: JobStatus; expiresAt?: string; viewCount: number; applicants: number;
  responsiveness: Responsiveness; salary?: SalaryComparison;
}
export interface FacetValue { value: string; label: string; count: number; }
export interface Facets { category: FacetValue[]; employmentType: FacetValue[]; workMode: FacetValue[]; level: FacetValue[]; }
export interface SearchResult { page: Page<JobCard>; facets: Facets; semantic: boolean; personalized: boolean; }
export interface Option { value: string; label: string; icon?: string; count?: number; }
export interface Taxonomy { categories: Option[]; employmentTypes: Option[]; workModes: Option[]; levels: Option[]; }
export interface Stats { openJobs: number; companies: number; candidates: number; hires: number; }

export interface CompanySummary {
  id: number; slug: string; name: string; tagline: string; industry: string; sizeRange: string; headquarters: string;
  brandColor: string; verified: boolean; openJobs: number; responsiveness: string;
}
export interface CompanyDetail {
  id: number; slug: string; name: string; tagline: string; description: string; industry: string; sizeRange: string; website: string;
  headquarters: string; foundedYear?: number; brandColor: string; perks: string[]; verified: boolean; openJobs: JobCard[];
  responsiveness: Responsiveness; hires: number;
}
export type CompanyForm = Omit<CompanyDetail, 'id' | 'slug' | 'verified' | 'openJobs' | 'responsiveness' | 'hires'>;

export interface Band { key: string; label: string; count: number; p25: number; median: number; p75: number; }
export interface SalaryInsights {
  category?: Category; level?: Level; workMode?: WorkMode; sampleSize: number; min?: number; p25?: number; median?: number; p75?: number;
  max?: number; byLevel: Band[]; byWorkMode: Band[]; byCategory: Band[]; topSkills: { skill: string; jobs: number; median: number }[];
  remotePremiumPercent?: number; jobsWithoutSalary: number; highlights: string[];
}

export interface Completeness { percent: number; tips: string[]; }
export interface ExperienceDto { id?: number; title: string; company: string; startDate?: string; endDate?: string; current: boolean; description?: string; }
export interface EducationDto { id?: number; school: string; degree?: string; field?: string; startYear?: number; endYear?: number; }
export interface ResumeView { id: number; fileName: string; contentType: string; sizeBytes: number; uploadedAt: string; isDefault: boolean; textLength: number; }
export interface ProfileView {
  userId: number; fullName: string; email: string; headline?: string; location?: string; phone?: string; avatarColor?: string; summary?: string;
  yearsExperience?: number; experienceLevel?: Level; skills: string[]; desiredTitle?: string; desiredSalary?: number;
  preferredWorkMode?: WorkMode; openToWork: boolean; linkedinUrl?: string; githubUrl?: string; portfolioUrl?: string;
  experiences: ExperienceDto[]; educations: EducationDto[]; resumes: ResumeView[]; completeness: Completeness;
}
export type ProfileForm = Omit<ProfileView, 'userId' | 'email' | 'avatarColor' | 'experienceLevel' | 'resumes' | 'completeness'>;

export interface TimelineItem { fromStage?: Stage; toStage: Stage; label: string; note?: string; createdAt: string; byEmployer: boolean; }
export interface InterviewBrief { id: number; title: string; scheduledAt: string; durationMinutes: number; mode: string; location?: string; status: string; }
export interface CandidateApplication {
  id: number; job: JobCard; stage: Stage; stageLabel: string; matchScore?: number; createdAt: string; stageChangedAt: string;
  timeline: TimelineItem[]; nextInterview?: InterviewBrief; unreadMessages: number; canWithdraw: boolean; coverLetter?: string;
}
export interface CandidateDashboard {
  applications: number; active: number; interviews: number; offers: number; saved: number; alerts: number; completeness: Completeness;
  byStage: LabelValue[]; recommended: JobCard[]; recentApplications: CandidateApplication[];
}
export interface AlertForm { name: string; keywords?: string; category?: Category | null; workMode?: WorkMode | null; experienceLevel?: Level | null; location?: string; minSalary?: number | null; active: boolean; }
export interface AlertView extends AlertForm { id: number; matchCount: number; lastMatchedAt?: string; currentMatches: number; }

export interface InterviewView {
  id: number; applicationId: number; title: string; scheduledAt: string; durationMinutes: number; mode: InterviewMode; location?: string;
  notes?: string; status: InterviewStatus; candidateName: string; jobTitle: string; jobSlug: string; companyName: string; brandColor: string;
}
export interface ScheduleRequest { applicationId: number; title: string; scheduledAt: string; durationMinutes: number; mode: InterviewMode; location?: string; notes?: string; }

export interface FactorView { key: string; label: string; weight: number; score: number; }
export interface MatchResult { score: number; label: string; matchedSkills: string[]; missingSkills: string[]; factors: FactorView[]; reasons: { positive: boolean; text: string }[]; semantic: boolean; }
export interface MatchExplanation { match: MatchResult; summary?: string; source: string; }

export interface EmployerJobRow {
  id: number; slug: string; title: string; status: JobStatus; location: string; workMode: WorkMode; createdAt: string; publishedAt?: string;
  expiresAt?: string; applicants: number; newApplicants: number; views: number; moderationNote?: string;
}
export interface JobForm {
  title: string; summary: string; description: string; responsibilities: string; requirements: string; benefits: string; skills: string[];
  category: Category; employmentType: EmploymentType; workMode: WorkMode; level: Level; location: string; salaryMin?: number | null;
  salaryMax?: number | null; openings: number; expiresAt?: string | null; publish: boolean;
}
export interface EmployerJobView extends JobForm { id: number; slug: string; status: JobStatus; moderationNote?: string; }
export interface PipelineCard {
  id: number; candidateId: number; candidateName: string; avatarColor: string; headline?: string; location?: string; matchScore?: number;
  rating?: number; stage: Stage; appliedAt: string; stageChangedAt: string; topSkills: string[]; hasResume: boolean; unreadMessages: number;
  nextInterviewAt?: string; daysInStage: number;
}
export interface PipelineColumn { stage: Stage; label: string; cards: PipelineCard[]; }
export interface Pipeline { jobId: number; jobTitle: string; jobSlug: string; jobStatus: string; total: number; columns: PipelineColumn[]; }
export interface ApplicantDetail {
  id: number; jobId: number; jobTitle: string; stage: Stage; matchScore?: number; match?: MatchResult; rating?: number; notes?: string;
  coverLetter?: string; appliedAt: string; candidate: ProfileView; resume?: ResumeView; timeline: TimelineItem[]; interviews: InterviewBrief[];
  allowedMoves: Stage[];
}
export interface TalentCard {
  candidateId: number; name: string; avatarColor: string; headline?: string; location?: string; yearsExperience?: number; skills: string[];
  matchScore: number; matchLabel: string; matchedSkills: string[]; alreadyApplied: boolean;
}
export interface JobPerformance { jobId: number; title: string; status: string; views: number; applicants: number; conversion: number; avgMatch?: number; hired: number; }
export interface EmployerAnalytics {
  openJobs: number; totalApplicants: number; newThisWeek: number; upcomingInterviews: number; hires: number; avgMatchScore?: number;
  avgDaysToHire?: number; responsiveness: Responsiveness; funnel: LabelValue[]; applicationsPerDay: Point[]; jobs: JobPerformance[];
  topApplicantSkills: LabelValue[]; pendingReview: number;
}

export interface ThreadSummary {
  applicationId: number; jobTitle: string; companyName: string; brandColor: string; counterpartName: string; counterpartColor: string;
  lastMessage?: string; lastAt?: string; unread: number; stage: string;
}
export interface MessageView { id: number; applicationId: number; senderId: number; senderName: string; mine: boolean; body: string; createdAt: string; read: boolean; }
export interface NotificationView { id: number; type: string; title: string; body?: string; link?: string; read: boolean; createdAt: string; }
export interface NotificationFeed { items: NotificationView[]; unread: number; }

export interface AdminDashboard {
  candidates: number; employers: number; companies: number; verifiedCompanies: number; publishedJobs: number; pendingJobs: number;
  applications: number; hires: number; openReports: number; signupsPerDay: Point[]; applicationsPerDay: Point[]; jobsByCategory: LabelValue[];
  jobsByStatus: LabelValue[]; pipeline: LabelValue[]; liveConnections: number; aiChatModel: string; aiEmbeddingModel: string; aiChat: boolean; aiEmbeddings: boolean;
}
export interface PendingJob {
  id: number; slug: string; title: string; companyName: string; companyVerified: boolean; postedBy: string; createdAt: string; location: string;
  summary: string; inclusivityScore: number; inclusivityLabel: string; flags: string[]; salaryPublished: boolean;
}
export interface ReportRow { id: number; jobSlug: string; jobTitle: string; companyName: string; reason: string; details?: string; createdAt: string; jobStatus: string; }
export interface UserRow { user: UserView; active: boolean; createdAt: string; lastLoginAt?: string; }
export interface CompanyRow { id: number; slug: string; name: string; industry: string; headquarters: string; verified: boolean; openJobs: number; team: number; createdAt: string; }

// ---- AI
export interface AiStatus { chat: boolean; embeddings: boolean; chatProvider: string; chatModel: string; embeddingModel: string; indexedJobs: number; }
export interface ParsedResume {
  fullName?: string; email?: string; phone?: string; location?: string; headline?: string; summary?: string; yearsExperience?: number;
  skills: string[]; experiences: { title: string; company: string; start?: string; end?: string; current: boolean; description?: string }[];
  educations: { school: string; degree?: string; field?: string; startYear?: number; endYear?: number }[]; links: string[]; source: string; notes: string[];
}
export interface BiasIssue { phrase: string; category: string; message: string; suggestions: string[]; severity: string; start: number; }
export interface BiasReport {
  score: number; label: string; issues: BiasIssue[]; byCategory: Record<string, number>; words: number; avgSentenceLength: number;
  youCount: number; weCount: number; rewritten?: string;
}
export interface JobDraft { summary: string; description: string; responsibilities: string; requirements: string; benefits: string; skills: string[]; source: string; inclusivity: BiasReport; }
export interface CoverLetter { text: string; tone: string; usedSkills: string[]; source: string; }
export interface InterviewQuestion { question: string; type: string; focus: string; tip: string; }
export interface QuestionSet { jobTitle: string; company: string; questions: InterviewQuestion[]; source: string; }
export interface AnswerFeedback {
  score: number; situation: boolean; task: boolean; action: boolean; result: boolean; metrics: boolean; words: number;
  strengths: string[]; improvements: string[]; coachNote?: string; source: string;
}
export interface SkillDemand { skill: string; demandPercent: number; have: boolean; group: string; resourceTitle?: string; resourceUrl?: string; weeks: number; }
export interface PlanStep { fromWeek: number; toWeek: number; skill: string; resourceTitle?: string; resourceUrl?: string; goal: string; }
export interface SkillGapReport {
  target: string; marketSample: number; readiness: number; skills: SkillDemand[]; strengths: string[]; plan: PlanStep[]; totalWeeks: number;
  coachNote?: string; source: string;
}
