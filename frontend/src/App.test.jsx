import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import App from './App.jsx';
import { AuthContext } from './modules/auth/authContext.js';

vi.mock('./modules/projects/projectsApi.js', () => ({
  projectsApi: { list: vi.fn().mockResolvedValue([]), create: vi.fn(), get: vi.fn() },
}));

function renderApp(auth, path) {
  render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('App (каркас интерфейса и защита страниц)', () => {
  it('неавторизованного пользователя перенаправляет на страницу входа', () => {
    renderApp({ user: null, loading: false }, '/projects');

    expect(screen.getByRole('heading', { name: 'Вход' })).toBeInTheDocument();
  });

  it('авторизованный пользователь видит страницу проектов, своё имя и кнопку выхода', async () => {
    renderApp(
      { user: { id: 1, name: 'Иван', email: 'i@e.ru' }, loading: false, logout: vi.fn() },
      '/projects'
    );

    expect(await screen.findByRole('heading', { name: 'Проекты' })).toBeInTheDocument();
    expect(screen.getByText(/Иван/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Выйти' })).toBeInTheDocument();
  });

  it('во время проверки сессии показывает индикатор загрузки', () => {
    renderApp({ user: null, loading: true }, '/projects');

    expect(screen.getByText('Загрузка...')).toBeInTheDocument();
  });
});
