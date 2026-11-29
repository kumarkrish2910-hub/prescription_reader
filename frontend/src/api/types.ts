// Mirror of the backend JSON shape (snake_case, as served).

export interface Catalog {
  catalog_version: string;
  sections: CatalogSection[];
  fields: CatalogField[];
}

export interface CatalogSection {
  id: string;
  label: string;
}

export interface CatalogField {
  id: string;
  label: string;
  section: string;
  type: FieldType;
  options?: CatalogOption[] | null;
  validation?: Record<string, unknown> | null;
  guidance?: string | null;
}

export type FieldType =
  | 'string'
  | 'integer'
  | 'number'
  | 'date'
  | 'coded'
  | 'coded_multi'
  | 'string_list';

export interface CatalogOption {
  code: string;
  label: string;
}

// ---------- documents ----------

export interface DocumentSummary {
  id: string;
  title: string;
  case_count: number;
  flags: string[];
}

export interface DocumentDetail {
  id: string;
  title: string;
  text: string;
  extraction: Extraction | null;
}

export interface Extraction {
  document_id: string;
  catalog_version: string;
  model: string;
  flags: string[];
  cases: Case[];
}

export interface Case {
  case_index: number;
  label: string;
  fields: Record<string, FieldOutput>;
}

export interface FieldOutput {
  status: 'extracted' | 'unknown' | 'conflict';
  value?: unknown;
  confidence?: 'high' | 'medium' | 'low';
  provenance?: Provenance[];
  note?: string;
}

export interface Provenance {
  quote: string;
  start: number;
  end: number;
}

// ---------- auth / users / patients / prescriptions ----------

export interface LoginResponse {
  id: number;
  username: string;
  role: 'DOCTOR' | 'COMPOUNDER';
}

export interface Patient {
  id: number;
  initials: string;
  full_name: string | null;
  age: number | null;
  sex: string | null;
  created_by: number;
  created_at: string;
}

export interface Prescription {
  id: number;
  patient_id: number;
  patient_initials: string;
  document_id: string;
  status: 'PENDING' | 'EXTRACTED' | 'REVIEWED';
  uploaded_by: number;
  created_at: string;
}
