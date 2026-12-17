import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { priorityTitle } from '../../shared/format.js';
import { projectsApi } from '../projects/projectsApi.js';
import ProjectNav from '../projects/ProjectNav.jsx';
import { tasksApi } from '../tasks/tasksApi.js';
import { STATUSES } from './statuses.js';

export default function BoardPage() {
  const { projectId } = useParams();
  const [project, setProject] = useState(null);
  const [tasks, setTasks] = useState([]);
  const [title, setTitle] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([projectsApi.get(projectId), tasksApi.listByProject(projectId)])
      .then(([loadedProject, loadedTasks]) => {
        setProject(loadedProject);
        setTasks(loadedTasks);
      })
      .catch((e) => setError(e.message));
  }, [projectId]);

  const handleCreate = async (event) => {
    event.preventDefault();
    setError('');
    try {
      const created = await tasksApi.create(projectId, title, '');
      setTasks((current) => [...current, created]);
      setTitle('');
    } catch (e) {
      setError(e.message);
    }
  };

  const handleDrop = async (event, status) => {
    event.preventDefault();
    const taskId = Number(event.dataTransfer.getData('text/plain'));
    const task = tasks.find((item) => item.id === taskId);
    if (!task || task.status === status) {
      return;
    }
    setError('');
    try {
      const updated = await tasksApi.changeStatus(taskId, status);
      setTasks((current) => current.map((item) => (item.id === taskId ? updated : item)));
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div>
      <h1>{project ? project.name : 'Доска проекта'}</h1>
      <ProjectNav projectId={projectId} />
      <form className="inline-form" onSubmit={handleCreate}>
        <input
          aria-label="Название задачи"
          placeholder="Новая задача"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
        />
        <button type="submit">Добавить задачу</button>
      </form>
      {error && <p role="alert">{error}</p>}
      <div className="board">
        {STATUSES.map((status) => (
          <section
            key={status.key}
            className="column"
            aria-label={status.title}
            data-testid={`column-${status.key}`}
            onDragOver={(e) => e.preventDefault()}
            onDrop={(e) => handleDrop(e, status.key)}
          >
            <h2>{status.title}</h2>
            {tasks
              .filter((task) => task.status === status.key)
              .map((task) => (
                <article
                  key={task.id}
                  className={task.overdue ? 'task overdue' : 'task'}
                  draggable
                  data-testid={`task-${task.id}`}
                  onDragStart={(e) => e.dataTransfer.setData('text/plain', String(task.id))}
                >
                  <Link to={`/tasks/${task.id}`}>{task.title}</Link>
                  {(task.priority || task.assigneeName) && (
                    <div className="meta">
                      {task.priority && <span>{priorityTitle(task.priority)}</span>}
                      {task.assigneeName && <span> · {task.assigneeName}</span>}
                    </div>
                  )}
                  {task.overdue && <div className="meta">Просрочена</div>}
                </article>
              ))}
          </section>
        ))}
      </div>
    </div>
  );
}
