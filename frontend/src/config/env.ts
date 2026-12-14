/**
 * Reads and validates frontend configuration once, at startup.
 * Vite copies VITE_* variables into the JavaScript bundle at build time, so they are PUBLIC.
 */
export interface AppConfig {
  apiBaseUrl: string;
  requestTimeoutMs: number;
}

function parseTimeout(raw: string | undefined): number {
  const value = Number(raw ?? '120000');
  return Number.isFinite(value) && value > 0 ? value : 120000;
}

export const appConfig: AppConfig = {
  apiBaseUrl: (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, ''),
  requestTimeoutMs: parseTimeout(import.meta.env.VITE_REQUEST_TIMEOUT_MS),
};
