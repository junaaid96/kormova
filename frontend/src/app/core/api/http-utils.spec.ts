import { describe, expect, it } from 'vitest';
import { toParams } from './http-utils';

describe('toParams', () => {
  it('drops empty values and expands arrays', () => {
    const p = toParams({ q: 'java', page: 0, remote: false, location: '', level: null, mode: undefined, skills: ['Java', 'SQL'] });
    expect(p.get('q')).toBe('java');
    expect(p.get('page')).toBe('0');
    expect(p.get('remote')).toBe('false');
    expect(p.has('location')).toBe(false);
    expect(p.has('level')).toBe(false);
    expect(p.has('mode')).toBe(false);
    expect(p.getAll('skills')).toEqual(['Java', 'SQL']);
  });
});
