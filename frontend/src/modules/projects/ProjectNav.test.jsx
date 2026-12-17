import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import ProjectNav from './ProjectNav.jsx';

describe('ProjectNav', () => {
  it('содержит ссылки на все разделы проекта', () => {
    render(
      <MemoryRouter initialEntries={['/projects/5/list']}>
        <ProjectNav projectId="5" />
      </MemoryRouter>
    );

    expect(screen.getByRole('link', { name: 'Доска' })).toHaveAttribute('href', '/projects/5');
    expect(screen.getByRole('link', { name: 'Список задач' })).toHaveAttribute(
      'href',
      '/projects/5/list'
    );
    expect(screen.getByRole('link', { name: 'Участники' })).toHaveAttribute(
      'href',
      '/projects/5/members'
    );
    expect(screen.getByRole('link', { name: 'Отчёты' })).toHaveAttribute(
      'href',
      '/projects/5/reports'
    );
  });

  it('выделяет текущий раздел', () => {
    render(
      <MemoryRouter initialEntries={['/projects/5/reports']}>
        <ProjectNav projectId="5" />
      </MemoryRouter>
    );

    expect(screen.getByRole('link', { name: 'Отчёты' })).toHaveClass('active');
    expect(screen.getByRole('link', { name: 'Доска' })).not.toHaveClass('active');
  });
});
