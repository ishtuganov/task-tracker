import { http } from '../../shared/httpClient.js';

export const projectsApi = {
  list: () => http.get('/api/projects'),
  get: (id) => http.get(`/api/projects/${id}`),
  create: (name, description) => http.post('/api/projects', { name, description }),
  update: (id, name, description) => http.patch(`/api/projects/${id}`, { name, description }),
  remove: (id) => http.delete(`/api/projects/${id}`),
};
