import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { useAuth } from './modules/auth/authContext.js';
import LoginPage from './modules/auth/LoginPage.jsx';
import RegisterPage from './modules/auth/RegisterPage.jsx';
import ProjectsPage from './modules/projects/ProjectsPage.jsx';
import BoardPage from './modules/board/BoardPage.jsx';
import MembersPage from './modules/projects/MembersPage.jsx';
import ReportsPage from './modules/reports/ReportsPage.jsx';
import TaskListPage from './modules/tasks/TaskListPage.jsx';
import TaskPage from './modules/tasks/TaskPage.jsx';

function RequireAuth({ children }) {
  const { user, loading } = useAuth();
  if (loading) {
    return <p>Загрузка...</p>;
  }
  return user ? children : <Navigate to="/login" replace />;
}

function Layout({ children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <>
      <header className="header">
        <Link to="/projects" className="brand">
          Таск-трекер
        </Link>
        {user && (
          <span>
            {user.name}{' '}
            <button type="button" onClick={handleLogout}>
              Выйти
            </button>
          </span>
        )}
      </header>
      <main className="content">{children}</main>
    </>
  );
}

export default function App() {
  return (
    <Layout>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/projects"
          element={
            <RequireAuth>
              <ProjectsPage />
            </RequireAuth>
          }
        />
        <Route
          path="/projects/:projectId"
          element={
            <RequireAuth>
              <BoardPage />
            </RequireAuth>
          }
        />
        <Route
          path="/projects/:projectId/list"
          element={
            <RequireAuth>
              <TaskListPage />
            </RequireAuth>
          }
        />
        <Route
          path="/projects/:projectId/members"
          element={
            <RequireAuth>
              <MembersPage />
            </RequireAuth>
          }
        />
        <Route
          path="/projects/:projectId/reports"
          element={
            <RequireAuth>
              <ReportsPage />
            </RequireAuth>
          }
        />
        <Route
          path="/tasks/:taskId"
          element={
            <RequireAuth>
              <TaskPage />
            </RequireAuth>
          }
        />
        <Route path="*" element={<Navigate to="/projects" replace />} />
      </Routes>
    </Layout>
  );
}
