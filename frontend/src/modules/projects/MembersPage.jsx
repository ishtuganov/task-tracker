import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { membersApi } from './membersApi.js';
import ProjectNav from './ProjectNav.jsx';
import { projectsApi } from './projectsApi.js';

export default function MembersPage() {
  const { projectId } = useParams();
  const [members, setMembers] = useState([]);
  const [isAdmin, setIsAdmin] = useState(false);
  const [email, setEmail] = useState('');
  const [role, setRole] = useState('MEMBER');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([projectsApi.get(projectId), membersApi.list(projectId)])
      .then(([project, loaded]) => {
        setIsAdmin(project.role === 'ADMIN');
        setMembers(loaded);
      })
      .catch((e) => setError(e.message));
  }, [projectId]);

  const handleAdd = async (event) => {
    event.preventDefault();
    setError('');
    try {
      const added = await membersApi.add(projectId, email, role);
      setMembers((current) => [...current, added]);
      setEmail('');
    } catch (e) {
      setError(e.message);
    }
  };

  const handleRoleChange = async (member, newRole) => {
    setError('');
    try {
      const updated = await membersApi.changeRole(projectId, member.userId, newRole);
      setMembers((current) =>
        current.map((item) => (item.userId === member.userId ? updated : item))
      );
    } catch (e) {
      setError(e.message);
    }
  };

  const handleRemove = async (member) => {
    if (!window.confirm(`Убрать ${member.name} из проекта?`)) {
      return;
    }
    setError('');
    try {
      await membersApi.remove(projectId, member.userId);
      setMembers((current) => current.filter((item) => item.userId !== member.userId));
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div>
      <h1>Участники проекта</h1>
      <ProjectNav projectId={projectId} />
      {error && <p role="alert">{error}</p>}
      <table>
        <thead>
          <tr>
            <th>Имя</th>
            <th>Email</th>
            <th>Роль</th>
            {isAdmin && <th>Действия</th>}
          </tr>
        </thead>
        <tbody>
          {members.map((member) => (
            <tr key={member.userId}>
              <td>{member.name}</td>
              <td>{member.email}</td>
              <td>
                {isAdmin ? (
                  <select
                    aria-label={`Роль: ${member.name}`}
                    value={member.role}
                    onChange={(e) => handleRoleChange(member, e.target.value)}
                  >
                    <option value="ADMIN">Администратор</option>
                    <option value="MEMBER">Участник</option>
                  </select>
                ) : member.role === 'ADMIN' ? (
                  'Администратор'
                ) : (
                  'Участник'
                )}
              </td>
              {isAdmin && (
                <td>
                  <button type="button" onClick={() => handleRemove(member)}>
                    Убрать
                  </button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
      {isAdmin && (
        <form className="card form" onSubmit={handleAdd}>
          <h2>Добавить участника</h2>
          <label>
            Email пользователя
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </label>
          <label>
            Роль
            <select value={role} onChange={(e) => setRole(e.target.value)}>
              <option value="MEMBER">Участник</option>
              <option value="ADMIN">Администратор</option>
            </select>
          </label>
          <button type="submit">Добавить</button>
        </form>
      )}
    </div>
  );
}
