import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import BurndownChart from './BurndownChart.jsx';

const points = [
  { date: '2026-11-02', ideal: 12, actual: 12 },
  { date: '2026-11-03', ideal: 6, actual: 8 },
  { date: '2026-11-04', ideal: 0, actual: 0 },
];

describe('BurndownChart (задача 21)', () => {
  it('рисует идеальную и фактическую линии по всем точкам', () => {
    render(<BurndownChart points={points} />);

    expect(screen.getByRole('img', { name: 'Диаграмма сгорания' })).toBeInTheDocument();
    const ideal = screen.getByTestId('ideal-line').getAttribute('points').split(' ');
    const actual = screen.getByTestId('actual-line').getAttribute('points').split(' ');
    expect(ideal).toHaveLength(3);
    expect(actual).toHaveLength(3);
  });

  it('фактическая линия выше идеальной, когда остаток больше плана', () => {
    render(<BurndownChart points={points} />);

    const ideal = screen.getByTestId('ideal-line').getAttribute('points').split(' ');
    const actual = screen.getByTestId('actual-line').getAttribute('points').split(' ');
    const yOf = (pair) => Number(pair.split(',')[1]);
    // в SVG меньшая координата y означает точку выше
    expect(yOf(actual[1])).toBeLessThan(yOf(ideal[1]));
  });

  it('подписывает начальную и конечную даты', () => {
    render(<BurndownChart points={points} />);

    expect(screen.getByText('2026-11-02')).toBeInTheDocument();
    expect(screen.getByText('2026-11-04')).toBeInTheDocument();
  });

  it('без данных показывает сообщение', () => {
    render(<BurndownChart points={[]} />);

    expect(screen.getByText('Нет данных для диаграммы.')).toBeInTheDocument();
  });
});
