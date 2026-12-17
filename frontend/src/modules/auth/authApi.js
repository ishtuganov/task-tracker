import { http } from '../../shared/httpClient.js';

export const authApi = {
  register: (name, email, password) => http.post('/api/auth/register', { name, email, password }),
  // Spring Security принимает форму с полями username и password
  login: (email, password) => http.postForm('/api/auth/login', { username: email, password }),
  logout: () => http.postForm('/api/auth/logout', {}),
  me: () => http.get('/api/auth/me'),
};
