import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ReportsPage from './ReportsPage.jsx';
import { reportsApi } from './reportsApi.js';

vi.mock('./reportsApi.js', () => ({
  reportsApi: { status: vi.fn(), burndown: vi.fn(), planFact: vi.fn() },
}));

function renderPage() {
  render(
    <MemoryRouter initialEntries={['/projects/5/reports']}>
      <Routes>
        <Route path="/projects/:projectId/reports" element={<ReportsPage />} />
      </Routes>
    </MemoryRouter>
  );
}

describe('ReportsPage (задачи 19, 20, 21, 22)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    reportsApi.status.mockResolvedValue({
      counts: { BACKLOG: 1, TODO: 0, IN_PROGRESS: 2, IN_REVIEW: 0, DONE: 3 },
      total: 6,
      donePercent: 50,
      overdue: 1,
    });
    reportsApi.burndown.mockResolvedValue({
      points: [
        { date: '2026-11-02', ideal: 8, actual: 8 },
        { date: '2026-11-03', ideal: 0, actual: 4 },
      ],
    });
    reportsApi.planFact.mockResolvedValue({
      rows: [
        { taskId: 1, title: 'Вход', estimate: 4, spent: 6, difference: 2, overrun: true },
        { taskId: 2, title: 'Интерфейс', estimate: 5, spent: 3, difference: -2, overrun: false },
      ],
      totalEstimate: 9,
      totalSpent: 9,
    });
  });

  it('показывает число задач в каждом статусе и долю выполненных', async () => {
    renderPage();

    const section = await screen.findByRole('region', { name: 'Состояние задач' });
    expect(await within(section).findByText(/Всего задач: 6/)).toBeInTheDocument();
    expect(within(section).getByText(/Выполнено: 50%/)).toBeInTheDocument();
    expect(within(section).getByText(/Просрочено: 1/)).toBeInTheDocument();
    const doneRow = within(section).getByText('Done').closest('tr');
    expect(within(doneRow).getByText('3')).toBeInTheDocument();
  });

  it('рисует диаграмму сгорания и запрашивает данные за выбранный период', async () => {
    renderPage();
    expect(await screen.findByRole('img', { name: 'Диаграмма сгорания' })).toBeInTheDocument();

    const [fromInput] = screen.getAllByLabelText('С');
    await userEvent.clear(fromInput);
    await userEvent.type(fromInput, '2026-11-01');
    await userEvent.click(screen.getByRole('button', { name: 'Обновить' }));

    expect(reportsApi.burndown).toHaveBeenLastCalledWith('5', '2026-11-01', expect.any(String));
  });

  it('в отчёте план/факт выделяет задачи с превышением оценки', async () => {
    renderPage();

    const overrunRow = (await screen.findByText('Вход')).closest('tr');
    const normalRow = screen.getByText('Интерфейс').closest('tr');
    expect(overrunRow).toHaveClass('overrun');
    expect(normalRow).not.toHaveClass('overrun');
    expect(screen.getByText('Итого')).toBeInTheDocument();
  });

  it('показывает сообщение об ошибке сервера', async () => {
    reportsApi.status.mockRejectedValue(new Error('Нет доступа к проекту'));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Нет доступа к проекту');
  });
});
