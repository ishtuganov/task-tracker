// Единый HTTP-клиент: все модули React обращаются к серверу только через него.

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

function readCookie(name) {
  const part = document.cookie.split('; ').find((row) => row.startsWith(`${name}=`));
  return part ? decodeURIComponent(part.substring(name.length + 1)) : null;
}

// Spring Security выдаёт CSRF-токен в cookie XSRF-TOKEN при любом запросе к API.
async function ensureCsrfToken() {
  if (!readCookie('XSRF-TOKEN')) {
    await fetch('/api/auth/me', { credentials: 'same-origin' });
  }
}

export async function request(method, url, { json, form } = {}) {
  const headers = { Accept: 'application/json' };
  const options = { method, headers, credentials: 'same-origin' };

  if (method !== 'GET') {
    await ensureCsrfToken();
    const token = readCookie('XSRF-TOKEN');
    if (token) {
      headers['X-XSRF-TOKEN'] = token;
    }
  }
  if (json !== undefined) {
    headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(json);
  }
  if (form !== undefined) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded';
    options.body = new URLSearchParams(form).toString();
  }

  const response = await fetch(url, options);
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  if (!response.ok) {
    throw new ApiError(response.status, (data && data.error) || `Ошибка ${response.status}`);
  }
  return data;
}

export const http = {
  get: (url) => request('GET', url),
  post: (url, json) => request('POST', url, { json }),
  patch: (url, json) => request('PATCH', url, { json }),
  delete: (url) => request('DELETE', url),
  postForm: (url, form) => request('POST', url, { form }),
};
