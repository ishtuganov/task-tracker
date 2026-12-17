import { http } from '../../shared/httpClient.js';

export const membersApi = {
  list: (projectId) => http.get(`/api/projects/${projectId}/members`),
  add: (projectId, email, role) => http.post(`/api/projects/${projectId}/members`, { email, role }),
  changeRole: (projectId, userId, role) =>
    http.patch(`/api/projects/${projectId}/members/${userId}`, { role }),
  remove: (projectId, userId) => http.delete(`/api/projects/${projectId}/members/${userId}`),
};
