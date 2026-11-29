import type { Catalog, DocumentSummary, DocumentDetail } from './types';

// Vite dev server proxies /api -> http://localhost:8080 (see vite.config.ts)
const base = '/api';

async function fetchJson<T>(path: string): Promise<T> {
  const res = await fetch(base + path);
  if (!res.ok) {
    throw new Error(`${res.status} ${res.statusText} — ${path}`);
  }
  return res.json() as Promise<T>;
}

export const api = {
  catalog: () => fetchJson<Catalog>('/catalog'),
  documents: () => fetchJson<DocumentSummary[]>('/documents'),
  document: (id: string) => fetchJson<DocumentDetail>(`/documents/${id}`),
};
