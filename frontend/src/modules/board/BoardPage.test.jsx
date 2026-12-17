import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../shared/httpClient.js';
import { projectsApi } from '../projects/projectsApi.js';
import { tasksApi } from '../tasks/tasksApi.js';
import BoardPage from './BoardPage.jsx';

vi.mock('../projects/projectsApi.js', () => ({ projectsApi: { get: vi.fn() } }));
vi.mock('../tasks/tasksApi.js', () => ({
  tasksApi: { listByProject: vi.fn(), create: vi.fn(), changeStatus: vi.fn() },
}));

const tasks = [
  { id: 1, title: 'Спроектировать БД', status: 'BACKLOG' },
  { id: 2, title: 'Сделать вход', status: 'IN_PROGRESS' },
];

function dataTransfer() {
  const data = {};
  return {
    setData: (key, value) => {
      data[key] = value;
    },
    getData: (key) => data[key],
  };
}

function renderBoard() {
  render(
    <MemoryRouter initialEntries={['/projects/5']}>
      <Routes>
        <Route path="/projects/:projectId" element={<BoardPage />} />
      </Routes>
    </MemoryRouter>
  );
}

function column(key) {
  return screen.getByTestId(`column-${key}`);
}

function drag(taskId, columnKey) {
  const transfer = dataTransfer();
  fireEvent.dragStart(screen.getByTestId(`task-${taskId}`), { dataTransfer: transfer });
  fireEvent.drop(column(columnKey), { dataTransfer: transfer });
}

describe('BoardPage (канбан-доска)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    projectsApi.get.mockResolvedValue({ id: 5, name: 'Курсовой проект' });
    tasksApi.listByProject.mockResolvedValue(tasks);
  });

  it('показывает пять колонок и раскладывает задачи по статусам', async () => {
    renderBoard();

    expect(await screen.findByText('Спроектировать БД')).toBeInTheDocument();
    expect(screen.getAllByRole('region')).toHaveLength(5);
    expect(within(column('BACKLOG')).getByText('Спроектировать БД')).toBeInTheDocument();
    expect(within(column('IN_PROGRESS')).getByText('Сделать вход')).toBeInTheDocument();
    expect(within(column('DONE')).queryByRole('article')).not.toBeInTheDocument();
  });

  it('показывает название проекта в заголовке', async () => {
    renderBoard();
    expect(await screen.findByRole('heading', { name: 'Курсовой проект' })).toBeInTheDocument();
  });

  it('создаёт задачу, она появляется в колонке Backlog', async () => {
    tasksApi.create.mockResolvedValue({ id: 3, title: 'Новая', status: 'BACKLOG' });
    renderBoard();
    await screen.findByText('Сделать вход');

    await userEvent.type(screen.getByLabelText('Название задачи'), 'Новая');
    await userEvent.click(screen.getByRole('button', { name: 'Добавить задачу' }));

    expect(tasksApi.create).toHaveBeenCalledWith('5', 'Новая', '');
    expect(await within(column('BACKLOG')).findByText('Новая')).toBeInTheDocument();
  });

  it('перетаскивание в соседнюю колонку меняет статус и переносит карточку', async () => {
    tasksApi.changeStatus.mockResolvedValue({ id: 1, title: 'Спроектировать БД', status: 'TODO' });
    renderBoard();
    await screen.findByText('Спроектировать БД');

    drag(1, 'TODO');

    expect(tasksApi.changeStatus).toHaveBeenCalledWith(1, 'TODO');
    expect(await within(column('TODO')).findByText('Спроектировать БД')).toBeInTheDocument();
    expect(within(column('BACKLOG')).queryByText('Спроектировать БД')).not.toBeInTheDocument();
  });

  it('при недопустимом переходе показывает ошибку и оставляет карточку на месте', async () => {
    tasksApi.changeStatus.mockRejectedValue(new ApiError(409, 'Недопустимый переход статуса'));
    renderBoard();
    await screen.findByText('Спроектировать БД');

    drag(1, 'DONE');

    expect(await screen.findByRole('alert')).toHaveTextContent('Недопустимый переход статуса');
    expect(within(column('BACKLOG')).getByText('Спроектировать БД')).toBeInTheDocument();
  });

  it('перетаскивание в ту же колонку не вызывает сервер', async () => {
    renderBoard();
    await screen.findByText('Сделать вход');

    drag(2, 'IN_PROGRESS');

    expect(tasksApi.changeStatus).not.toHaveBeenCalled();
  });
});
