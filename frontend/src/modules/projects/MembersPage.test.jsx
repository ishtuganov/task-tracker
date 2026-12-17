import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../shared/httpClient.js';
import { membersApi } from './membersApi.js';
import MembersPage from './MembersPage.jsx';
import { projectsApi } from './projectsApi.js';

vi.mock('./membersApi.js', () => ({
  membersApi: { list: vi.fn(), add: vi.fn(), changeRole: vi.fn(), remove: vi.fn() },
}));
vi.mock('./projectsApi.js', () => ({ projectsApi: { get: vi.fn() } }));

const members = [
  { userId: 1, name: 'Иван', email: 'ivan@example.com', role: 'ADMIN' },
  { userId: 2, name: 'Анна', email: 'anna@example.com', role: 'MEMBER' },
];

function renderPage() {
  render(
    <MemoryRouter initialEntries={['/projects/5/members']}>
      <Routes>
        <Route path="/projects/:projectId/members" element={<MembersPage />} />
      </Routes>
    </MemoryRouter>
  );
}

describe('MembersPage (задача 7)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    membersApi.list.mockResolvedValue(members);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('администратор видит форму добавления и добавляет участника по email', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.add.mockResolvedValue({
      userId: 3,
      name: 'Пётр',
      email: 'petr@example.com',
      role: 'MEMBER',
    });
    renderPage();

    await userEvent.type(await screen.findByLabelText('Email пользователя'), 'petr@example.com');
    await userEvent.click(screen.getByRole('button', { name: 'Добавить' }));

    expect(membersApi.add).toHaveBeenCalledWith('5', 'petr@example.com', 'MEMBER');
    expect(await screen.findByText('Пётр')).toBeInTheDocument();
  });

  it('обычный участник видит список без возможности менять состав', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'MEMBER' });
    renderPage();

    expect(await screen.findByText('Анна')).toBeInTheDocument();
    expect(screen.queryByLabelText('Email пользователя')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Убрать' })).not.toBeInTheDocument();
  });

  it('администратор меняет роль участника', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.changeRole.mockResolvedValue({ ...members[1], role: 'ADMIN' });
    renderPage();

    await userEvent.selectOptions(await screen.findByLabelText('Роль: Анна'), 'ADMIN');

    expect(membersApi.changeRole).toHaveBeenCalledWith('5', 2, 'ADMIN');
  });

  it('администратор убирает участника после подтверждения', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.remove.mockResolvedValue(null);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();
    await screen.findByText('Анна');

    await userEvent.click(screen.getAllByRole('button', { name: 'Убрать' })[1]);

    expect(membersApi.remove).toHaveBeenCalledWith('5', 2);
    expect(screen.queryByText('Анна')).not.toBeInTheDocument();
  });

  it('показывает ошибку сервера, если нельзя убрать последнего администратора', async () => {
    projectsApi.get.mockResolvedValue({ id: 5, role: 'ADMIN' });
    membersApi.remove.mockRejectedValue(
      new ApiError(409, 'В проекте должен остаться хотя бы один администратор')
    );
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();
    await screen.findByText('Иван');

    await userEvent.click(screen.getAllByRole('button', { name: 'Убрать' })[0]);

    expect(await screen.findByRole('alert')).toHaveTextContent('хотя бы один администратор');
  });
});
