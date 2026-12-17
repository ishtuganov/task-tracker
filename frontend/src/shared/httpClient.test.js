import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError, http } from './httpClient.js';

function jsonResponse(status, body) {
  return new Response(body === undefined ? '' : JSON.stringify(body), { status });
}

describe('httpClient', () => {
  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('GET возвращает разобранный JSON и не добавляет CSRF-заголовок', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, [{ id: 1 }]));
    vi.stubGlobal('fetch', fetchMock);

    const data = await http.get('/api/projects');

    expect(data).toEqual([{ id: 1 }]);
    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(fetchMock.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBeUndefined();
  });

  it('POST передаёт CSRF-токен из cookie и тело в формате JSON', async () => {
    document.cookie = 'XSRF-TOKEN=abc123; path=/';
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(201, { id: 5 }));
    vi.stubGlobal('fetch', fetchMock);

    await http.post('/api/projects', { name: 'Проект' });

    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/projects');
    expect(options.headers['X-XSRF-TOKEN']).toBe('abc123');
    expect(options.headers['Content-Type']).toBe('application/json');
    expect(JSON.parse(options.body)).toEqual({ name: 'Проект' });
  });

  it('если cookie с токеном нет, сначала запрашивает его у сервера', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(401, { error: 'нет входа' }));
    vi.stubGlobal('fetch', fetchMock);

    await http.post('/api/projects', {}).catch(() => {});

    expect(fetchMock.mock.calls[0][0]).toBe('/api/auth/me');
    expect(fetchMock.mock.calls[1][0]).toBe('/api/projects');
  });

  it('postForm отправляет данные формы (для входа через Spring Security)', async () => {
    document.cookie = 'XSRF-TOKEN=t; path=/';
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200));
    vi.stubGlobal('fetch', fetchMock);

    await http.postForm('/api/auth/login', { username: 'a@b.ru', password: 'secret123' });

    const options = fetchMock.mock.calls[0][1];
    expect(options.headers['Content-Type']).toBe('application/x-www-form-urlencoded');
    expect(options.body).toBe('username=a%40b.ru&password=secret123');
  });

  it('при ошибке бросает ApiError с текстом сообщения сервера и статусом', async () => {
    document.cookie = 'XSRF-TOKEN=t; path=/';
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse(409, { error: 'Недопустимый переход' }))
    );

    const error = await http.patch('/api/tasks/1/status', { status: 'DONE' }).catch((e) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(409);
    expect(error.message).toBe('Недопустимый переход');
  });
});
