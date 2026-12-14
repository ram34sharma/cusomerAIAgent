/// <reference types="vite/client" />

// Typed access to our VITE_* variables (import.meta.env.VITE_API_BASE_URL is a string, not "any").
interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string;
  readonly VITE_REQUEST_TIMEOUT_MS?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
