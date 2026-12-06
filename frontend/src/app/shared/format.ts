import { Category, EmploymentType, JobStatus, Level, Stage, WorkMode } from '../core/api/models';

/** Pure formatting helpers (unit-tested; wrapped by pipes for templates). */
export function money(value: number | null | undefined, currency = 'USD'): string {
  if (value === null || value === undefined) return '—';
  const abs = Math.abs(value);
  const symbol = currency === 'USD' ? '$' : currency === 'BDT' ? '৳' : currency === 'EUR' ? '€' : currency === 'GBP' ? '£' : `${currency} `;
  if (abs >= 1_000_000) return `${symbol}${trim(value / 1_000_000)}M`;
  if (abs >= 1_000) return `${symbol}${trim(value / 1_000)}k`;
  return `${symbol}${value}`;
}

function trim(n: number): string {
  return n.toFixed(n >= 100 ? 0 : 1).replace(/\.0$/, '');
}

export function salaryRange(min?: number | null, max?: number | null, currency = 'USD'): string {
  if (!min && !max) return 'Salary not disclosed';
  if (min && max) return min === max ? `${money(min, currency)}/yr` : `${money(min, currency)} – ${money(max, currency)}/yr`;
  return min ? `From ${money(min, currency)}/yr` : `Up to ${money(max, currency)}/yr`;
}

export function relativeTime(iso: string | null | undefined, now = Date.now()): string {
  if (!iso) return '';
  const diff = new Date(iso).getTime() - now;
  const abs = Math.abs(diff);
  const units: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31_536_000_000],
    ['month', 2_592_000_000],
    ['week', 604_800_000],
    ['day', 86_400_000],
    ['hour', 3_600_000],
    ['minute', 60_000],
  ];
  const rtf = new Intl.RelativeTimeFormat('en', { numeric: 'auto' });
  for (const [unit, ms] of units) {
    if (abs >= ms) return rtf.format(Math.round(diff / ms), unit);
  }
  return 'just now';
}

export function initials(name: string | null | undefined): string {
  return (name ?? '?')
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]!.toUpperCase())
    .join('');
}

export const WORK_MODE: Record<WorkMode, string> = { ONSITE: 'On-site', HYBRID: 'Hybrid', REMOTE: 'Remote' };
export const EMPLOYMENT: Record<EmploymentType, string> = {
  FULL_TIME: 'Full-time',
  PART_TIME: 'Part-time',
  CONTRACT: 'Contract',
  INTERNSHIP: 'Internship',
};
export const LEVEL: Record<Level, string> = { ENTRY: 'Entry', MID: 'Mid-level', SENIOR: 'Senior', LEAD: 'Lead' };
export const CATEGORY: Record<Category, string> = {
  ENGINEERING: 'Engineering',
  DATA_AI: 'Data & AI',
  DESIGN: 'Design',
  PRODUCT: 'Product',
  MARKETING: 'Marketing',
  SALES: 'Sales',
  CUSTOMER_SUCCESS: 'Customer success',
  FINANCE: 'Finance',
  PEOPLE: 'People',
  OPERATIONS: 'Operations',
};
export const STAGE: Record<Stage, string> = {
  APPLIED: 'Applied',
  SCREENING: 'Screening',
  INTERVIEW: 'Interview',
  OFFER: 'Offer',
  HIRED: 'Hired',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn',
};
export const STAGE_TONE: Record<Stage, string> = {
  APPLIED: 'slate',
  SCREENING: 'blue',
  INTERVIEW: 'violet',
  OFFER: 'amber',
  HIRED: 'green',
  REJECTED: 'red',
  WITHDRAWN: 'slate',
};
export const JOB_STATUS_TONE: Record<JobStatus, string> = {
  DRAFT: 'slate',
  PENDING_REVIEW: 'amber',
  PUBLISHED: 'green',
  CLOSED: 'blue',
  REJECTED: 'red',
};

/** Colour band for a 0–100 match score. */
export function matchTone(score: number | null | undefined): 'green' | 'amber' | 'slate' {
  if (score === null || score === undefined) return 'slate';
  return score >= 75 ? 'green' : score >= 50 ? 'amber' : 'slate';
}

export function label(value: string | null | undefined): string {
  if (!value) return '';
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ');
}

/** Splits multi-line text into bullet items (backend stores lists as newline-separated text). */
export function lines(text: string | null | undefined): string[] {
  return (text ?? '')
    .split('\n')
    .map((l) => l.replace(/^\s*[-•*]\s*/, '').trim())
    .filter(Boolean);
}
