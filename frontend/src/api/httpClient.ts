import { appConfig } from '../config/env';
import type { ApiErrorBody } from '../types/agent';

/** Every failed HTTP call becomes an ApiError, so components handle errors in exactly one shape. */
export class ApiError extends Error {
  readonly status: number;
  readonly details: string[];

  constructor(status: number, message: string, details: string[] = []) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }

  /** status 0 = the request never got an HTTP answer (network down, timeout, server stopped). */
  get isNetworkError(): boolean {
    return this.status === 0;
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'DELETE';
  body?: unknown;
  /** Lets the caller cancel (e.g. the user clicks "Clear conversation" while waiting). */
  signal?: AbortSignal;
}

function isApiErrorBody(value: unknown): value is ApiErrorBody {
  return typeof value === 'object' && value !== null && 'message' in value && 'status' in value;
}

/**
 * Thin wrapper around fetch(): JSON in/out, timeout, error mapping.
 * Comparable to a small RestTemplate - and the only place that knows about HTTP.
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const controller = new AbortController();
  let timedOut = false;
  const timer = setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, appConfig.requestTimeoutMs);
  const onCallerAbort = () => controller.abort();
  options.signal?.addEventListener('abort', onCallerAbort);

  try {
    const init: RequestInit = {
      method: options.method ?? 'GET',
      headers: { Accept: 'application/json' },
      signal: controller.signal,
    };
    if (options.body !== undefined) {
      init.headers = { ...init.headers, 'Content-Type': 'application/json' };
      init.body = JSON.stringify(options.body);
    }

    let response: Response;
    try {
      response = await fetch(`${appConfig.apiBaseUrl}${path}`, init);
    } catch (cause) {
      if (timedOut) {
        throw new ApiError(0, 'The server took too long to answer. Please try again.');
      }
      if (options.signal?.aborted) {
        throw cause; // cancelled on purpose - callers ignore AbortError
      }
      throw new ApiError(0, 'Cannot reach the server. Is the backend running on port 8080?');
    }

    if (response.status === 204) {
      return undefined as T;
    }
    const text = await response.text();
    const data: unknown = text ? JSON.parse(text) : undefined;

    if (!response.ok) {
      if (isApiErrorBody(data)) {
        throw new ApiError(response.status, data.message, data.details ?? []);
      }
      throw new ApiError(response.status, `Request failed with HTTP ${response.status}`);
    }
    return data as T;
  } finally {
    clearTimeout(timer);
    options.signal?.removeEventListener('abort', onCallerAbort);
  }
}

export function isAbortError(error: unknown): boolean {
  return error instanceof DOMException && error.name === 'AbortError';
}
