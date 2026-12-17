import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../shared/httpClient.js';
import { AuthContext } from './authContext.js';
import RegisterPage from './RegisterPage.jsx';

function renderPage(register) {
  render(
    <AuthContext.Provider value={{ user: null, loading: false, register }}>
      <MemoryRouter>
        <RegisterPage />
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

async function fillForm() {
  await userEvent.type(screen.getByLabelText('Имя'), 'Иван');
  await userEvent.type(screen.getByLabelText('Email'), 'ivan@example.com');
  await userEvent.type(screen.getByLabelText(/Пароль/), 'password123');
  await userEvent.click(screen.getByRole('button', { name: 'Зарегистрироваться' }));
}

describe('RegisterPage', () => {
  it('передаёт имя, email и пароль в регистрацию', async () => {
    const register = vi.fn().mockResolvedValue();
    renderPage(register);

    await fillForm();

    expect(register).toHaveBeenCalledWith('Иван', 'ivan@example.com', 'password123');
  });

  it('показывает ошибку, если email уже занят', async () => {
    const register = vi
      .fn()
      .mockRejectedValue(new ApiError(409, 'Пользователь с таким email уже зарегистрирован'));
    renderPage(register);

    await fillForm();

    expect(await screen.findByRole('alert')).toHaveTextContent('уже зарегистрирован');
  });
});
