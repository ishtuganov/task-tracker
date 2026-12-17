import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { priorityTitle, PRIORITIES } from '../../shared/format.js';
import { STATUSES } from '../board/statuses.js';
import { membersApi } from '../projects/membersApi.js';
import ProjectNav from '../projects/ProjectNav.jsx';
import { projectsApi } from '../projects/projectsApi.js';
import { tasksApi } from './tasksApi.js';

const EMPTY_FILTERS = { q: '', status: '', priority: '', assigneeId: '', label: '' };

export default function TaskListPage() {
  const { projectId } = useParams();
  const [tasks, setTasks] = useState([]);
  const [members, setMembers] = useState([]);
  const [isAdmin, setIsAdmin] = useState(false);
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([projectsApi.get(projectId), membersApi.list(projectId)])
      .then(([project, loaded]) => {
        setIsAdmin(project.role === 'ADMIN');
        setMembers(loaded);
      })
      .catch((e) => setError(e.message));
  }, [projectId]);

  useEffect(() => {
    tasksApi
      .listByProject(projectId, filters)
      .then(setTasks)
      .catch((e) => setError(e.message));
  }, [projectId, filters]);

  const change = (field) => (event) => {
    setFilters((current) => ({ ...current, [field]: event.target.value }));
  };

  const handleDelete = async (task) => {
    if (!window.confirm(`Удалить задачу «${task.title}»?`)) {
      return;
    }
    setError('');
    try {
      await tasksApi.remove(task.id);
      setTasks((current) => current.filter((item) => item.id !== task.id));
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div>
      <h1>Список задач</h1>
      <ProjectNav projectId={projectId} />
      <form className="inline-form filters" onSubmit={(e) => e.preventDefault()}>
        <input
          aria-label="Поиск"
          placeholder="Поиск по названию и описанию"
          value={filters.q}
          onChange={change('q')}
        />
        <select aria-label="Статус" value={filters.status} onChange={change('status')}>
          <option value="">Все статусы</option>
          {STATUSES.map((item) => (
            <option key={item.key} value={item.key}>
              {item.title}
            </option>
          ))}
        </select>
        <select aria-label="Приоритет" value={filters.priority} onChange={change('priority')}>
          <option value="">Любой приоритет</option>
          {PRIORITIES.map((item) => (
            <option key={item.key} value={item.key}>
              {item.title}
            </option>
          ))}
        </select>
        <select aria-label="Исполнитель" value={filters.assigneeId} onChange={change('assigneeId')}>
          <option value="">Все исполнители</option>
          {members.map((member) => (
            <option key={member.userId} value={member.userId}>
              {member.name}
            </option>
          ))}
        </select>
        <input
          aria-label="Метка"
          placeholder="Метка"
          value={filters.label}
          onChange={change('label')}
        />
        <button type="button" onClick={() => setFilters(EMPTY_FILTERS)}>
          Сбросить
        </button>
      </form>
      {error && <p role="alert">{error}</p>}
      {tasks.length === 0 ? (
        <p>Задачи не найдены.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Задача</th>
              <th>Статус</th>
              <th>Приоритет</th>
              <th>Исполнитель</th>
              <th>Оценка, ч</th>
              <th>Срок</th>
              <th>Метки</th>
              <th>Действия</th>
            </tr>
          </thead>
          <tbody>
            {tasks.map((task) => (
              <tr key={task.id} className={task.overdue ? 'overdue' : undefined}>
                <td>
                  <Link to={`/tasks/${task.id}`}>{task.title}</Link>
                </td>
                <td>{STATUSES.find((item) => item.key === task.status)?.title ?? task.status}</td>
                <td>{priorityTitle(task.priority)}</td>
                <td>{task.assigneeName ?? '—'}</td>
                <td>{task.estimateHours ?? '—'}</td>
                <td>
                  {task.dueDate ?? '—'}
                  {task.overdue && <strong> (просрочена)</strong>}
                </td>
                <td>{(task.labels || []).join(', ')}</td>
                <td>
                  <Link to={`/tasks/${task.id}`}>Изменить</Link>
                  {isAdmin && (
                    <button type="button" onClick={() => handleDelete(task)}>
                      Удалить
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
