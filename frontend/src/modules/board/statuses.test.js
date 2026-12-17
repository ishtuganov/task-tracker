import { describe, expect, it } from 'vitest';
import { STATUSES } from './statuses.js';

describe('STATUSES', () => {
  it('совпадают со статусами сервера и идут в порядке рабочего процесса', () => {
    expect(STATUSES.map((status) => status.key)).toEqual([
      'BACKLOG',
      'TODO',
      'IN_PROGRESS',
      'IN_REVIEW',
      'DONE',
    ]);
  });
});
