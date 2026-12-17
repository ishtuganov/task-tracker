import { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { daysAgo, isoDate } from '../../shared/format.js';
import { STATUSES } from '../board/statuses.js';
import ProjectNav from '../projects/ProjectNav.jsx';
import BurndownChart from './BurndownChart.jsx';
import { reportsApi } from './reportsApi.js';

export default function ReportsPage() {
  const { projectId } = useParams();
  const [status, setStatus] = useState(null);
  const [planFact, setPlanFact] = useState(null);
  const [burndown, setBurndown] = useState(null);
  const [from, setFrom] = useState(isoDate(daysAgo(13)));
  const [to, setTo] = useState(isoDate(new Date()));
  const [error, setError] = useState('');

  const loadBurndown = useCallback(
    (fromDate, toDate) =>
      reportsApi
        .burndown(projectId, fromDate, toDate)
        .then(setBurndown)
        .catch((e) => setError(e.message)),
    [projectId]
  );

  useEffect(() => {
    reportsApi
      .status(projectId)
      .then(setStatus)
      .catch((e) => setError(e.message));
    reportsApi
      .planFact(projectId)
      .then(setPlanFact)
      .catch((e) => setError(e.message));
    loadBurndown(isoDate(daysAgo(13)), isoDate(new Date()));
  }, [projectId, loadBurndown]);

  const handleRefresh = (event) => {
    event.preventDefault();
    setError('');
    loadBurndown(from, to);
  };

  return (
    <div>
      <h1>Отчёты проекта</h1>
      <ProjectNav projectId={projectId} />
      {error && <p role="alert">{error}</p>}

      <section className="card" aria-label="Состояние задач">
        <h2>Состояние задач</h2>
        {status && (
          <>
            <table>
              <thead>
                <tr>
                  <th>Статус</th>
                  <th>Задач</th>
                </tr>
              </thead>
              <tbody>
                {STATUSES.map((item) => (
                  <tr key={item.key}>
                    <td>{item.title}</td>
                    <td>{status.counts[item.key] ?? 0}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <p>
              Всего задач: {status.total}. Выполнено: {status.donePercent}%. Просрочено:{' '}
              {status.overdue}.
            </p>
          </>
        )}
      </section>

      <section className="card" aria-label="Диаграмма сгорания">
        <h2>Диаграмма сгорания</h2>
        <form className="inline-form" onSubmit={handleRefresh}>
          <label>
            С
            <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
          </label>
          <label>
            По
            <input type="date" value={to} onChange={(e) => setTo(e.target.value)} />
          </label>
          <button type="submit">Обновить</button>
        </form>
        {burndown && <BurndownChart points={burndown.points} />}
      </section>

      <section className="card" aria-label="План и факт">
        <h2>План и факт по трудозатратам</h2>
        {planFact && (
          <table>
            <thead>
              <tr>
                <th>Задача</th>
                <th>План, ч</th>
                <th>Факт, ч</th>
                <th>Разница, ч</th>
              </tr>
            </thead>
            <tbody>
              {planFact.rows.map((row) => (
                <tr key={row.taskId} className={row.overrun ? 'overrun' : undefined}>
                  <td>{row.title}</td>
                  <td>{row.estimate}</td>
                  <td>{row.spent}</td>
                  <td>{row.difference}</td>
                </tr>
              ))}
              <tr>
                <th>Итого</th>
                <th>{planFact.totalEstimate}</th>
                <th>{planFact.totalSpent}</th>
                <th>{planFact.totalSpent - planFact.totalEstimate}</th>
              </tr>
            </tbody>
          </table>
        )}
      </section>
    </div>
  );
}
