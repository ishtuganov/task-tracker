import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import ProjectsPage from './ProjectsPage.jsx';
import { projectsApi } from './projectsApi.js';

vi.mock('./projectsApi.js', () => ({
  projectsApi: { list: vi.fn(), create: vi.fn(), update: vi.fn(), remove: vi.fn() },
}));

function renderPage() {
  render(
    <MemoryRouter>
      <ProjectsPage />
    </MemoryRouter>
  );
}

describe('ProjectsPage: редактирование и удаление (задача 6)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    projectsApi.list.mockResolvedValue([
      { id: 1, name: 'Мой проект', description: 'Описание', role: 'ADMIN' },
      { id: 2, name: 'Чужой проект', description: '', role: 'MEMBER' },
    ]);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('кнопки «Изменить» и «Удалить» есть только у проектов, где пользователь администратор', async () => {
    renderPage();
    await screen.findByText('Мой проект');

    expect(screen.getAllByRole('button', { name: 'Изменить' })).toHaveLength(1);
    expect(screen.getAllByRole('button', { name: 'Удалить' })).toHaveLength(1);
  });

  it('администратор переименовывает проект', async () => {
    projectsApi.update.mockResolvedValue({
      id: 1,
      name: 'Новое имя',
      description: '',
      role: 'ADMIN',
    });
    renderPage();
    await screen.findByText('Мой проект');

    await userEvent.click(screen.getByRole('button', { name: 'Изменить' }));
    const field = screen.getByLabelText('Новое название');
    await userEvent.clear(field);
    await userEvent.type(field, 'Новое имя');
    await userEvent.click(screen.getByRole('button', { name: 'Сохранить' }));

    expect(projectsApi.update).toHaveBeenCalledWith(1, 'Новое имя', 'Описание');
    expect(await screen.findByRole('link', { name: 'Новое имя' })).toBeInTheDocument();
  });

  it('отмена редактирования возвращает карточку проекта', async () => {
    renderPage();
    await screen.findByText('Мой проект');

    await userEvent.click(screen.getByRole('button', { name: 'Изменить' }));
    await userEvent.click(screen.getByRole('button', { name: 'Отмена' }));

    expect(screen.getByRole('link', { name: 'Мой проект' })).toBeInTheDocument();
    expect(projectsApi.update).not.toHaveBeenCalled();
  });

  it('удаляет проект после подтверждения', async () => {
    projectsApi.remove.mockResolvedValue(null);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();
    await screen.findByText('Мой проект');

    await userEvent.click(screen.getByRole('button', { name: 'Удалить' }));

    expect(projectsApi.remove).toHaveBeenCalledWith(1);
    expect(screen.queryByText('Мой проект')).not.toBeInTheDocument();
  });

  it('не удаляет проект, если пользователь отказался', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderPage();
    await screen.findByText('Мой проект');

    await userEvent.click(screen.getByRole('button', { name: 'Удалить' }));

    expect(projectsApi.remove).not.toHaveBeenCalled();
  });
});
