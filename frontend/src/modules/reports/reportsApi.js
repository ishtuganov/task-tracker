import { http } from '../../shared/httpClient.js';

export const reportsApi = {
  status: (projectId) => http.get(`/api/projects/${projectId}/reports/status`),
  burndown: (projectId, from, to) =>
    http.get(`/api/projects/${projectId}/reports/burndown?from=${from}&to=${to}`),
  planFact: (projectId) => http.get(`/api/projects/${projectId}/reports/plan-fact`),
};
