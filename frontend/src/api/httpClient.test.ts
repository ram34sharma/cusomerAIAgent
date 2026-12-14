import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, request } from './httpClient';

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

describe('httpClient.request', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('sends JSON and returns the parsed body', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, { ok: true }));
    vi.stubGlobal('fetch', fetchMock);

    await expect(request('/api/x', { method: 'POST', body: { a: 1 } })).resolves.toEqual({ ok: true });
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/x');
    expect(init.body).toBe('{"a":1}');
  });

  it('maps the backend ErrorResponse to ApiError', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse(400, {
      timestamp: '', status: 400, error: 'Bad Request', message: 'Validation failed', path: '/api/agent/chat',
      details: ['message: must not be blank'],
    })));

    const error = await request('/api/agent/chat').catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(400);
    expect((error as ApiError).details).toEqual(['message: must not be blank']);
  });

  it('turns a network failure into a friendly ApiError with status 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    const error = await request('/api/x').catch((e: unknown) => e);
    expect((error as ApiError).isNetworkError).toBe(true);
    expect((error as ApiError).message).toContain('Cannot reach the server');
  });
});
