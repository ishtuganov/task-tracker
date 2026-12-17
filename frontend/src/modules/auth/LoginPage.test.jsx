import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../shared/httpClient.js';
import { AuthContext } from './authContext.js';
import LoginPage from './LoginPage.jsx';

function renderPage(login) {
  render(
    <AuthContext.Provider value={{ user: null, loading: false, login }}>
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('LoginPage', () => {
  it('отправляет введённые email и пароль', async () => {
    const login = vi.fn().mockResolvedValue();
    renderPage(login);

    await userEvent.type(screen.getByLabelText('Email'), 'user@example.com');
    await userEvent.type(screen.getByLabelText('Пароль'), 'secret123');
    await userEvent.click(screen.getByRole('button', { name: 'Войти' }));

    expect(login).toHaveBeenCalledWith('user@example.com', 'secret123');
  });

  it('показывает сообщение при неверном пароле (401)', async () => {
    const login = vi.fn().mockRejectedValue(new ApiError(401, 'Ошибка 401'));
    renderPage(login);

    await userEvent.type(screen.getByLabelText('Email'), 'user@example.com');
    await userEvent.type(screen.getByLabelText('Пароль'), 'wrong');
    await userEvent.click(screen.getByRole('button', { name: 'Войти' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Неверный email или пароль');
  });

  it('содержит ссылку на регистрацию', () => {
    renderPage(vi.fn());
    expect(screen.getByRole('link', { name: 'Зарегистрироваться' })).toHaveAttribute(
      'href',
      '/register'
    );
  });
});
