import { describe, expect, it } from 'vitest';
import { daysAgo, isoDate, priorityTitle } from './format.js';

describe('format', () => {
  it('isoDate форматирует дату как ГГГГ-ММ-ДД', () => {
    expect(isoDate(new Date(2026, 10, 2))).toBe('2026-11-02');
  });

  it('daysAgo возвращает дату в прошлом', () => {
    const diff = new Date().setHours(0, 0, 0, 0) - daysAgo(3).setHours(0, 0, 0, 0);
    expect(Math.round(diff / 86400000)).toBe(3);
  });

  it('priorityTitle возвращает название приоритета', () => {
    expect(priorityTitle('HIGHEST')).toBe('Highest');
    expect(priorityTitle('OTHER')).toBe('OTHER');
  });
});
