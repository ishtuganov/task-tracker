import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ProjectsPage from './ProjectsPage.jsx';
import { projectsApi } from './projectsApi.js';

vi.mock('./projectsApi.js', () => ({
  projectsApi: { list: vi.fn(), create: vi.fn(), get: vi.fn() },
}));

function renderPage() {
  render(
    <MemoryRouter>
      <ProjectsPage />
    </MemoryRouter>
  );
}

describe('ProjectsPage', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('показывает список проектов пользователя со ссылками на доски', async () => {
    projectsApi.list.mockResolvedValue([
      { id: 7, name: 'Курсовой', description: 'Таск-трекер', role: 'ADMIN' },
    ]);
    renderPage();

    const link = await screen.findByRole('link', { name: 'Курсовой' });
    expect(link).toHaveAttribute('href', '/projects/7');
    expect(screen.getByText('Таск-трекер')).toBeInTheDocument();
  });

  it('показывает подсказку, если проектов нет', async () => {
    projectsApi.list.mockResolvedValue([]);
    renderPage();

    expect(await screen.findByText(/Проектов пока нет/)).toBeInTheDocument();
  });

  it('создаёт проект и добавляет его в начало списка', async () => {
    projectsApi.list.mockResolvedValue([]);
    projectsApi.create.mockResolvedValue({ id: 1, name: 'Новый', description: '', role: 'ADMIN' });
    renderPage();

    await userEvent.type(screen.getByLabelText('Название проекта'), 'Новый');
    await userEvent.click(screen.getByRole('button', { name: 'Создать проект' }));

    expect(projectsApi.create).toHaveBeenCalledWith('Новый', '');
    expect(await screen.findByRole('link', { name: 'Новый' })).toBeInTheDocument();
  });
});
