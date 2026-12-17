import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { projectsApi } from './projectsApi.js';

export default function ProjectsPage() {
  const [projects, setProjects] = useState([]);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [editName, setEditName] = useState('');
  const [editDescription, setEditDescription] = useState('');

  useEffect(() => {
    projectsApi
      .list()
      .then(setProjects)
      .catch((e) => setError(e.message));
  }, []);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    try {
      const created = await projectsApi.create(name, description);
      setProjects((current) => [created, ...current]);
      setName('');
      setDescription('');
    } catch (e) {
      setError(e.message);
    }
  };

  const startEdit = (project) => {
    setEditingId(project.id);
    setEditName(project.name);
    setEditDescription(project.description || '');
  };

  const saveEdit = async (event) => {
    event.preventDefault();
    setError('');
    try {
      const updated = await projectsApi.update(editingId, editName, editDescription);
      setProjects((current) => current.map((item) => (item.id === updated.id ? updated : item)));
      setEditingId(null);
    } catch (e) {
      setError(e.message);
    }
  };

  const handleDelete = async (project) => {
    if (!window.confirm(`Удалить проект «${project.name}» вместе со всеми задачами?`)) {
      return;
    }
    setError('');
    try {
      await projectsApi.remove(project.id);
      setProjects((current) => current.filter((item) => item.id !== project.id));
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div>
      <h1>Проекты</h1>
      <form className="card form" onSubmit={handleSubmit}>
        <label>
          Название проекта
          <input value={name} onChange={(e) => setName(e.target.value)} required />
        </label>
        <label>
          Описание
          <input value={description} onChange={(e) => setDescription(e.target.value)} />
        </label>
        <button type="submit">Создать проект</button>
      </form>
      {error && <p role="alert">{error}</p>}
      {projects.length === 0 ? (
        <p>Проектов пока нет. Создайте первый.</p>
      ) : (
        <ul className="list">
          {projects.map((project) => (
            <li key={project.id} className="card">
              {editingId === project.id ? (
                <form className="form" onSubmit={saveEdit}>
                  <label>
                    Новое название
                    <input
                      value={editName}
                      onChange={(e) => setEditName(e.target.value)}
                      required
                    />
                  </label>
                  <label>
                    Новое описание
                    <input
                      value={editDescription}
                      onChange={(e) => setEditDescription(e.target.value)}
                    />
                  </label>
                  <div className="actions">
                    <button type="submit">Сохранить</button>
                    <button type="button" onClick={() => setEditingId(null)}>
                      Отмена
                    </button>
                  </div>
                </form>
              ) : (
                <>
                  <Link to={`/projects/${project.id}`}>{project.name}</Link>
                  <span className="muted"> ({project.role})</span>
                  {project.description && <p>{project.description}</p>}
                  {project.role === 'ADMIN' && (
                    <div className="actions">
                      <button type="button" onClick={() => startEdit(project)}>
                        Изменить
                      </button>
                      <button type="button" onClick={() => handleDelete(project)}>
                        Удалить
                      </button>
                    </div>
                  )}
                </>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
