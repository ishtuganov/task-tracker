import { NavLink } from 'react-router-dom';

export default function ProjectNav({ projectId }) {
  const base = `/projects/${projectId}`;
  return (
    <nav className="project-nav" aria-label="Разделы проекта">
      <NavLink to={base} end>
        Доска
      </NavLink>
      <NavLink to={`${base}/list`}>Список задач</NavLink>
      <NavLink to={`${base}/members`}>Участники</NavLink>
      <NavLink to={`${base}/reports`}>Отчёты</NavLink>
    </nav>
  );
}
