import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../auth/authContext.js';
import { membersApi } from '../projects/membersApi.js';
import { projectsApi } from '../projects/projectsApi.js';
import { commentsApi } from './commentsApi.js';
import TaskPage from './TaskPage.jsx';
import { tasksApi } from './tasksApi.js';
import { timeApi } from './timeApi.js';

vi.mock('../projects/membersApi.js', () => ({ membersApi: { list: vi.fn() } }));
vi.mock('../projects/projectsApi.js', () => ({ projectsApi: { get: vi.fn() } }));
vi.mock('./tasksApi.js', () => ({ tasksApi: { get: vi.fn(), update: vi.fn(), remove: vi.fn() } }));
vi.mock('./timeApi.js', () => ({ timeApi: { list: vi.fn(), add: vi.fn(), remove: vi.fn() } }));
vi.mock('./commentsApi.js', () => ({
  commentsApi: { list: vi.fn(), add: vi.fn(), remove: vi.fn() },
}));

const task = {
  id: 9,
  projectId: 5,
  title: 'Сделать вход',
  description: 'Форма входа',
  status: 'IN_PROGRESS',
  priority: 'HIGH',
  assigneeId: null,
  estimateHours: 4,
  dueDate: null,
  overdue: false,
  labels: ['auth'],
};

function renderPage(userId = 1) {
  render(
    <AuthContext.Provider value={{ user: { id: userId, name: 'Иван' }, loading: false }}>
      <MemoryRouter initialEntries={['/tasks/9']}>
        <Routes>
          <Route path="/tasks/:taskId" element={<TaskPage />} />
          <Route path="/projects/:projectId" element={<p>Доска проекта</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('TaskPage (задачи 9, 11, 12, 13, 14)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    tasksApi.get.mockResolvedValue(task);
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.list.mockResolvedValue([{ userId: 7, name: 'Анна' }]);
    timeApi.list.mockResolvedValue({
      entries: [
        { id: 1, userId: 1, userName: 'Иван', hours: 2, date: '2026-11-02', note: 'форма' },
      ],
      totalHours: 2,
    });
    commentsApi.list.mockResolvedValue([
      { id: 1, authorId: 1, authorName: 'Иван', body: 'Начал работу' },
      { id: 2, authorId: 7, authorName: 'Анна', body: 'Посмотрела' },
    ]);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('показывает параметры задачи, затраченное время и комментарии', async () => {
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Сделать вход' })).toBeInTheDocument();
    expect(screen.getByText('In Progress')).toBeInTheDocument();
    expect(screen.getByLabelText('Метки (через запятую)')).toHaveValue('auth');
    expect(screen.getByText(/Всего: 2 ч/)).toBeInTheDocument();
    expect(screen.getByText(/Начал работу/)).toBeInTheDocument();
  });

  it('сохраняет изменения: исполнитель, оценка, срок и метки отправляются на сервер', async () => {
    tasksApi.update.mockResolvedValue({ ...task, title: 'Новое название', assigneeId: 7 });
    renderPage();
    const title = await screen.findByLabelText('Название');

    await userEvent.clear(title);
    await userEvent.type(title, 'Новое название');
    await userEvent.selectOptions(screen.getByLabelText('Исполнитель'), '7');
    await userEvent.selectOptions(screen.getByLabelText('Приоритет'), 'LOW');
    await userEvent.clear(screen.getByLabelText('Плановая оценка, ч'));
    await userEvent.type(screen.getByLabelText('Плановая оценка, ч'), '6');
    await userEvent.clear(screen.getByLabelText('Метки (через запятую)'));
    await userEvent.type(screen.getByLabelText('Метки (через запятую)'), 'ui, backend ,');
    await userEvent.click(screen.getByRole('button', { name: 'Сохранить' }));

    expect(tasksApi.update).toHaveBeenCalledWith('9', {
      title: 'Новое название',
      description: 'Форма входа',
      priority: 'LOW',
      assigneeId: 7,
      estimateHours: 6,
      dueDate: null,
      labels: ['ui', 'backend'],
    });
    expect(await screen.findByRole('status')).toHaveTextContent('Изменения сохранены');
  });

  it('записывает затраченное время и обновляет итог', async () => {
    timeApi.add.mockResolvedValue({ id: 2 });
    renderPage();
    await screen.findByText(/Всего: 2 ч/);
    timeApi.list.mockResolvedValue({ entries: [], totalHours: 4 });

    await userEvent.type(screen.getByLabelText('Часы'), '2');
    await userEvent.click(screen.getByRole('button', { name: 'Записать время' }));

    expect(timeApi.add).toHaveBeenCalledWith('9', 2, expect.any(String), '');
    expect(await screen.findByText(/Всего: 4 ч/)).toBeInTheDocument();
  });

  it('добавляет комментарий в конец списка', async () => {
    commentsApi.add.mockResolvedValue({ id: 3, authorId: 1, authorName: 'Иван', body: 'Готово' });
    renderPage();
    await screen.findByText(/Начал работу/);

    await userEvent.type(screen.getByLabelText('Текст комментария'), 'Готово');
    await userEvent.click(screen.getByRole('button', { name: 'Добавить комментарий' }));

    expect(commentsApi.add).toHaveBeenCalledWith('9', 'Готово');
    expect(await screen.findByText(/Готово/, { selector: 'li' })).toBeInTheDocument();
  });

  it('администратор может удалить чужой комментарий', async () => {
    commentsApi.remove.mockResolvedValue(null);
    renderPage();
    const foreign = (await screen.findByText(/Посмотрела/)).closest('li');

    await userEvent.click(within(foreign).getByRole('button', { name: 'Удалить комментарий' }));

    expect(commentsApi.remove).toHaveBeenCalledWith(2);
    expect(screen.queryByText(/Посмотрела/)).not.toBeInTheDocument();
  });

  it('обычный участник удаляет только свои комментарии', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'MEMBER' });
    renderPage(1);
    const own = (await screen.findByText(/Начал работу/)).closest('li');
    const foreign = screen.getByText(/Посмотрела/).closest('li');

    expect(within(own).getByRole('button', { name: 'Удалить комментарий' })).toBeInTheDocument();
    expect(within(foreign).queryByRole('button', { name: 'Удалить комментарий' })).toBeNull();
    expect(screen.queryByRole('button', { name: 'Удалить задачу' })).not.toBeInTheDocument();
  });

  it('администратор удаляет задачу и возвращается на доску проекта', async () => {
    tasksApi.remove.mockResolvedValue(null);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Удалить задачу' }));

    expect(tasksApi.remove).toHaveBeenCalledWith('9');
    expect(await screen.findByText('Доска проекта')).toBeInTheDocument();
  });

  it('показывает ошибку сервера при сохранении', async () => {
    tasksApi.update.mockRejectedValue(new Error('Исполнитель должен быть участником проекта'));
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Сохранить' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Исполнитель должен быть участником'
    );
  });
});
