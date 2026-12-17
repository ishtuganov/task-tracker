import { http } from '../../shared/httpClient.js';

export const timeApi = {
  list: (taskId) => http.get(`/api/tasks/${taskId}/time`),
  add: (taskId, hours, date, note) => http.post(`/api/tasks/${taskId}/time`, { hours, date, note }),
  remove: (entryId) => http.delete(`/api/time/${entryId}`),
};
