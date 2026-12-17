import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { isoDate, PRIORITIES } from '../../shared/format.js';
import { useAuth } from '../auth/authContext.js';
import { STATUSES } from '../board/statuses.js';
import { membersApi } from '../projects/membersApi.js';
import { projectsApi } from '../projects/projectsApi.js';
import { commentsApi } from './commentsApi.js';
import { tasksApi } from './tasksApi.js';
import { timeApi } from './timeApi.js';

function toForm(task) {
  return {
    title: task.title,
    description: task.description || '',
    priority: task.priority || 'MEDIUM',
    assigneeId: task.assigneeId ? String(task.assigneeId) : '',
    estimateHours: task.estimateHours ?? '',
    dueDate: task.dueDate || '',
    labels: (task.labels || []).join(', '),
  };
}

export default function TaskPage() {
  const { taskId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [task, setTask] = useState(null);
  const [form, setForm] = useState(null);
  const [members, setMembers] = useState([]);
  const [isAdmin, setIsAdmin] = useState(false);
  const [time, setTime] = useState({ entries: [], totalHours: 0 });
  const [comments, setComments] = useState([]);
  const [hours, setHours] = useState('');
  const [timeDate, setTimeDate] = useState(isoDate(new Date()));
  const [timeNote, setTimeNote] = useState('');
  const [commentBody, setCommentBody] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    tasksApi
      .get(taskId)
      .then(async (loaded) => {
        setTask(loaded);
        setForm(toForm(loaded));
        const [project, loadedMembers, loadedTime, loadedComments] = await Promise.all([
          projectsApi.get(loaded.projectId),
          membersApi.list(loaded.projectId),
          timeApi.list(taskId),
          commentsApi.list(taskId),
        ]);
        setIsAdmin(project.role === 'ADMIN');
        setMembers(loadedMembers);
        setTime(loadedTime);
        setComments(loadedComments);
      })
      .catch((e) => setError(e.message));
  }, [taskId]);

  const run = async (action) => {
    setError('');
    setMessage('');
    try {
      await action();
    } catch (e) {
      setError(e.message);
    }
  };

  const change = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const handleSave = (event) => {
    event.preventDefault();
    return run(async () => {
      const updated = await tasksApi.update(taskId, {
        title: form.title,
        description: form.description,
        priority: form.priority,
        assigneeId: form.assigneeId ? Number(form.assigneeId) : null,
        estimateHours: form.estimateHours === '' ? null : Number(form.estimateHours),
        dueDate: form.dueDate || null,
        labels: form.labels
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean),
      });
      setTask(updated);
      setForm(toForm(updated));
      setMessage('Изменения сохранены');
    });
  };

  const handleDelete = () =>
    run(async () => {
      if (!window.confirm('Удалить задачу?')) {
        return;
      }
      await tasksApi.remove(taskId);
      navigate(`/projects/${task.projectId}`);
    });

  const handleAddTime = (event) => {
    event.preventDefault();
    return run(async () => {
      await timeApi.add(taskId, Number(hours), timeDate, timeNote);
      setTime(await timeApi.list(taskId));
      setHours('');
      setTimeNote('');
    });
  };

  const handleRemoveTime = (entry) =>
    run(async () => {
      await timeApi.remove(entry.id);
      setTime(await timeApi.list(taskId));
    });

  const handleAddComment = (event) => {
    event.preventDefault();
    return run(async () => {
      const created = await commentsApi.add(taskId, commentBody);
      setComments((current) => [...current, created]);
      setCommentBody('');
    });
  };

  const handleRemoveComment = (comment) =>
    run(async () => {
      await commentsApi.remove(comment.id);
      setComments((current) => current.filter((item) => item.id !== comment.id));
    });

  if (!task || !form) {
    return error ? <p role="alert">{error}</p> : <p>Загрузка...</p>;
  }
  const statusTitle = STATUSES.find((item) => item.key === task.status)?.title ?? task.status;
  const canRemove = (authorId) => isAdmin || (user && user.id === authorId);

  return (
    <div>
      <p>
        <Link to={`/projects/${task.projectId}`}>← К доске проекта</Link>
      </p>
      <h1>{task.title}</h1>
      <p>
        Статус: <strong>{statusTitle}</strong>
        {task.overdue && <strong> (просрочена)</strong>}
      </p>
      {error && <p role="alert">{error}</p>}
      {message && <p role="status">{message}</p>}

      <form className="card form" onSubmit={handleSave}>
        <h2>Описание и параметры</h2>
        <label>
          Название
          <input value={form.title} onChange={change('title')} required />
        </label>
        <label>
          Описание
          <textarea value={form.description} onChange={change('description')} rows={3} />
        </label>
        <label>
          Приоритет
          <select value={form.priority} onChange={change('priority')}>
            {PRIORITIES.map((item) => (
              <option key={item.key} value={item.key}>
                {item.title}
              </option>
            ))}
          </select>
        </label>
        <label>
          Исполнитель
          <select value={form.assigneeId} onChange={change('assigneeId')}>
            <option value="">Не назначен</option>
            {members.map((member) => (
              <option key={member.userId} value={member.userId}>
                {member.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Плановая оценка, ч
          <input
            type="number"
            min="0"
            step="0.25"
            value={form.estimateHours}
            onChange={change('estimateHours')}
          />
        </label>
        <label>
          Срок выполнения
          <input type="date" value={form.dueDate} onChange={change('dueDate')} />
        </label>
        <label>
          Метки (через запятую)
          <input value={form.labels} onChange={change('labels')} />
        </label>
        <div className="actions">
          <button type="submit">Сохранить</button>
          {isAdmin && (
            <button type="button" onClick={handleDelete}>
              Удалить задачу
            </button>
          )}
        </div>
      </form>

      <section className="card" aria-label="Затраченное время">
        <h2>Затраченное время</h2>
        <p>Всего: {time.totalHours} ч</p>
        <ul className="list">
          {time.entries.map((entry) => (
            <li key={entry.id}>
              {entry.date}: {entry.hours} ч, {entry.userName}
              {entry.note ? ` — ${entry.note}` : ''}{' '}
              {canRemove(entry.userId) && (
                <button type="button" onClick={() => handleRemoveTime(entry)}>
                  Удалить запись
                </button>
              )}
            </li>
          ))}
        </ul>
        <form className="inline-form" onSubmit={handleAddTime}>
          <input
            aria-label="Часы"
            type="number"
            min="0.25"
            max="24"
            step="0.25"
            value={hours}
            onChange={(e) => setHours(e.target.value)}
            required
          />
          <input
            aria-label="Дата работы"
            type="date"
            value={timeDate}
            onChange={(e) => setTimeDate(e.target.value)}
          />
          <input
            aria-label="Комментарий к записи"
            placeholder="Что сделано"
            value={timeNote}
            onChange={(e) => setTimeNote(e.target.value)}
          />
          <button type="submit">Записать время</button>
        </form>
      </section>

      <section className="card" aria-label="Комментарии">
        <h2>Комментарии</h2>
        <ul className="list">
          {comments.map((comment) => (
            <li key={comment.id}>
              <strong>{comment.authorName}</strong>: {comment.body}{' '}
              {canRemove(comment.authorId) && (
                <button type="button" onClick={() => handleRemoveComment(comment)}>
                  Удалить комментарий
                </button>
              )}
            </li>
          ))}
        </ul>
        <form className="inline-form" onSubmit={handleAddComment}>
          <input
            aria-label="Текст комментария"
            placeholder="Новый комментарий"
            value={commentBody}
            onChange={(e) => setCommentBody(e.target.value)}
            required
          />
          <button type="submit">Добавить комментарий</button>
        </form>
      </section>
    </div>
  );
}
