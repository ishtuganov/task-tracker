import { http } from '../../shared/httpClient.js';

function buildQuery(filters) {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.set(key, value);
    }
  });
  const query = params.toString();
  return query ? `?${query}` : '';
}

export const tasksApi = {
  listByProject: (projectId, filters = {}) =>
    http.get(`/api/projects/${projectId}/tasks${buildQuery(filters)}`),
  create: (projectId, title, description) =>
    http.post(`/api/projects/${projectId}/tasks`, { title, description }),
  get: (taskId) => http.get(`/api/tasks/${taskId}`),
  update: (taskId, data) => http.patch(`/api/tasks/${taskId}`, data),
  remove: (taskId) => http.delete(`/api/tasks/${taskId}`),
  changeStatus: (taskId, status) => http.patch(`/api/tasks/${taskId}/status`, { status }),
};
