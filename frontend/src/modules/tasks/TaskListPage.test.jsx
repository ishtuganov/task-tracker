import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { membersApi } from '../projects/membersApi.js';
import { projectsApi } from '../projects/projectsApi.js';
import TaskListPage from './TaskListPage.jsx';
import { tasksApi } from './tasksApi.js';

vi.mock('../projects/membersApi.js', () => ({ membersApi: { list: vi.fn() } }));
vi.mock('../projects/projectsApi.js', () => ({ projectsApi: { get: vi.fn() } }));
vi.mock('./tasksApi.js', () => ({ tasksApi: { listByProject: vi.fn(), remove: vi.fn() } }));

const tasks = [
  {
    id: 1,
    title: 'Сделать вход',
    status: 'IN_PROGRESS',
    priority: 'HIGH',
    assigneeName: 'Анна',
    estimateHours: 4,
    dueDate: '2026-11-01',
    overdue: true,
    labels: ['auth'],
  },
  { id: 2, title: 'Нарисовать отчёт', status: 'BACKLOG', priority: 'LOW', labels: [] },
];

function renderPage() {
  render(
    <MemoryRouter initialEntries={['/projects/5/list']}>
      <Routes>
        <Route path="/projects/:projectId/list" element={<TaskListPage />} />
      </Routes>
    </MemoryRouter>
  );
}

describe('TaskListPage (задачи 9, 15, 16)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.list.mockResolvedValue([{ userId: 7, name: 'Анна' }]);
    tasksApi.listByProject.mockResolvedValue(tasks);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('показывает задачи с параметрами и подсвечивает просроченные', async () => {
    renderPage();

    const row = (await screen.findByRole('link', { name: 'Сделать вход' })).closest('tr');
    expect(row).toHaveClass('overdue');
    expect(within(row).getByText(/просрочена/)).toBeInTheDocument();
    expect(within(row).getByText('Анна')).toBeInTheDocument();
    expect(within(row).getByText('auth')).toBeInTheDocument();
    const other = screen.getByRole('link', { name: 'Нарисовать отчёт' }).closest('tr');
    expect(other).not.toHaveClass('overdue');
  });

  it('передаёт условия поиска и фильтрации на сервер', async () => {
    renderPage();
    await screen.findByText('Сделать вход');

    await userEvent.type(screen.getByLabelText('Поиск'), 'вход');
    await userEvent.selectOptions(screen.getByLabelText('Статус'), 'BACKLOG');
    await userEvent.selectOptions(screen.getByLabelText('Приоритет'), 'HIGH');

    const lastFilters = tasksApi.listByProject.mock.calls.at(-1)[1];
    expect(lastFilters).toMatchObject({ q: 'вход', status: 'BACKLOG', priority: 'HIGH' });
  });

  it('кнопка «Сбросить» очищает фильтры', async () => {
    renderPage();
    await screen.findByText('Сделать вход');
    await userEvent.type(screen.getByLabelText('Метка'), 'auth');

    await userEvent.click(screen.getByRole('button', { name: 'Сбросить' }));

    expect(screen.getByLabelText('Метка')).toHaveValue('');
    expect(tasksApi.listByProject.mock.calls.at(-1)[1]).toMatchObject({ label: '' });
  });

  it('администратор удаляет задачу после подтверждения', async () => {
    tasksApi.remove.mockResolvedValue(null);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();
    await screen.findByText('Сделать вход');

    await userEvent.click(screen.getAllByRole('button', { name: 'Удалить' })[0]);

    expect(tasksApi.remove).toHaveBeenCalledWith(1);
    expect(screen.queryByText('Сделать вход')).not.toBeInTheDocument();
  });

  it('при отмене подтверждения задача не удаляется', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderPage();
    await screen.findByText('Сделать вход');

    await userEvent.click(screen.getAllByRole('button', { name: 'Удалить' })[0]);

    expect(tasksApi.remove).not.toHaveBeenCalled();
  });

  it('обычный участник не видит кнопку удаления', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'MEMBER' });
    renderPage();
    await screen.findByText('Сделать вход');

    expect(screen.queryByRole('button', { name: 'Удалить' })).not.toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: 'Изменить' })).toHaveLength(2);
  });

  it('если задач нет, показывает сообщение', async () => {
    tasksApi.listByProject.mockResolvedValue([]);
    renderPage();

    expect(await screen.findByText('Задачи не найдены.')).toBeInTheDocument();
  });
});
