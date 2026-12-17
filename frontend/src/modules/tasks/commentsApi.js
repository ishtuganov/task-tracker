import { http } from '../../shared/httpClient.js';

export const commentsApi = {
  list: (taskId) => http.get(`/api/tasks/${taskId}/comments`),
  add: (taskId, body) => http.post(`/api/tasks/${taskId}/comments`, { body }),
  remove: (commentId) => http.delete(`/api/comments/${commentId}`),
};
