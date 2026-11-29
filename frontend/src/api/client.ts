import { session } from '../auth/session';
import type {
  Catalog,
  DocumentSummary,
  DocumentDetail,
  Patient,
  Prescription,
  LoginResponse,
} from './types';

const base = '/api';

function authHeaders(): HeadersInit {
  const s = session.get();
  return s ? { 'X-User-Id': String(s.id) } : {};
}

async function fetchJson<T>(path: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(base + path, {
    ...init,
    headers: {
      ...(init.headers ?? {}),
      ...authHeaders(),
    },
  });
  if (!res.ok) {
    const txt = await res.text().catch(() => res.statusText);
    throw new Error(`${res.status}: ${txt || res.statusText}`);
  }
  // 204 no content
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

export const api = {
  // auth
  login: (username: string, password: string) =>
    fetchJson<LoginResponse>('/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    }),

  // catalog / documents (unchanged)
  catalog: () => fetchJson<Catalog>('/catalog'),
  documents: () => fetchJson<DocumentSummary[]>('/documents'),
  document: (id: string) => fetchJson<DocumentDetail>(`/documents/${id}`),

  // patients
  patients: () => fetchJson<Patient[]>('/patients'),
  createPatient: (body: {
    initials: string;
    fullName?: string;
    age?: number;
    sex?: string;
  }) =>
    fetchJson<Patient>('/patients', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    }),

  // prescriptions
  prescriptions: () => fetchJson<Prescription[]>('/prescriptions'),
  prescriptionByDocumentId: (docId: string) =>
    fetchJson<Prescription>(`/prescriptions/doc/${docId}`),
  markReviewed: (docId: string) =>
    fetchJson<Prescription>(`/prescriptions/doc/${docId}/mark-reviewed`, { method: 'POST' }),
  deletePrescription: (id: number) =>
    fetchJson<void>(`/prescriptions/${id}`, { method: 'DELETE' }),
  uploadPrescription: async (patientId: number, file: File) => {
    const fd = new FormData();
    fd.append('patientId', String(patientId));
    fd.append('file', file);
    const res = await fetch(base + '/prescriptions/upload', {
      method: 'POST',
      headers: { ...authHeaders() },
      body: fd,
    });
    if (!res.ok) {
      const txt = await res.text().catch(() => res.statusText);
      throw new Error(`${res.status}: ${txt || res.statusText}`);
    }
    return (await res.json()) as Prescription;
  },
};
