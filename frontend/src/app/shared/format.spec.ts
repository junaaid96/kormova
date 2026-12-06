import { describe, expect, it } from 'vitest';
import { initials, label, lines, matchTone, money, relativeTime, salaryRange } from './format';

describe('money', () => {
  it('abbreviates thousands and millions with the currency symbol', () => {
    expect(money(950)).toBe('$950');
    expect(money(3500)).toBe('$3.5k');
    expect(money(4000)).toBe('$4k');
    expect(money(1_250_000, 'EUR')).toBe('€1.3M');
    expect(money(120_000, 'BDT')).toBe('৳120k');
    expect(money(null)).toBe('—');
  });
});

describe('salaryRange', () => {
  it('formats monthly ranges and open ends', () => {
    expect(salaryRange(3000, 4500)).toBe('$3k – $4.5k/mo');
    expect(salaryRange(3000, 3000)).toBe('$3k/mo');
    expect(salaryRange(2000, null)).toBe('From $2k/mo');
    expect(salaryRange(null, 5000)).toBe('Up to $5k/mo');
    expect(salaryRange(null, null)).toBe('Salary not disclosed');
  });
});

describe('relativeTime', () => {
  const now = Date.parse('2026-12-06T12:00:00Z');
  it('describes past and future moments', () => {
    expect(relativeTime('2026-12-06T11:59:30Z', now)).toBe('just now');
    expect(relativeTime('2026-12-06T09:00:00Z', now)).toBe('3 hours ago');
    expect(relativeTime('2026-12-05T12:00:00Z', now)).toBe('yesterday');
    expect(relativeTime('2026-12-09T12:00:00Z', now)).toBe('in 3 days');
    expect(relativeTime(null, now)).toBe('');
  });
});

describe('small helpers', () => {
  it('initials, labels, tones and bullet lines', () => {
    expect(initials('Ayesha  Rahman Khan')).toBe('AR');
    expect(initials(null)).toBe('?');
    expect(label('FULL_TIME')).toBe('Full time');
    expect(matchTone(82)).toBe('green');
    expect(matchTone(60)).toBe('amber');
    expect(matchTone(undefined)).toBe('slate');
    expect(lines('- Build APIs\n• Mentor\n\n* Ship')).toEqual(['Build APIs', 'Mentor', 'Ship']);
  });
});
