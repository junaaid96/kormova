import { describe, expect, it } from 'vitest';
import { isoDate } from './profile.page';

describe('isoDate (normalises dates the resume parser returns)', () => {
  it('accepts full dates, months, years and month names', () => {
    expect(isoDate('2021-03-15')).toBe('2021-03-15');
    expect(isoDate('2021-03')).toBe('2021-03-01');
    expect(isoDate('2019')).toBe('2019-01-01');
    expect(isoDate('Mar 2020')).toBe('2020-03-01');
  });

  it('returns undefined for blanks and nonsense', () => {
    expect(isoDate(undefined)).toBeUndefined();
    expect(isoDate('Present')).toBeUndefined();
  });
});
