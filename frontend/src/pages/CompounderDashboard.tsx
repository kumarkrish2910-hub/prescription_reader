import { FormEvent, useState } from 'react';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import { usePolledAsync } from '../hooks/usePolledAsync';
import DashHeader from '../components/DashHeader';
import type { Patient, Prescription } from '../api/types';
import '../styles/dashboard.css';

type Tab = 'patients' | 'prescriptions';

export default function CompounderDashboard() {
  const [tab, setTab] = useState<Tab>('patients');
  const [addPatientOpen, setAddPatientOpen] = useState(false);
  const [uploadOpen, setUploadOpen] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);

  const patientsState = useAsync(() => api.patients(), [refreshKey]);
  const prescriptionsState = usePolledAsync(
    () => api.prescriptions(),
    [refreshKey],
    (list) => list.some((p) => p.status === 'PENDING'),
    4000,
  );

  const bump = () => setRefreshKey((k) => k + 1);

  return (
    <>
      <DashHeader />
      <main className="dash-main">
        <div className="dash-title">
          <h2>
            Compounder workspace
            <span className="count">
              {patientsState.status === 'ok' ? `${patientsState.data.length} patients` : ''}
            </span>
          </h2>
          <div style={{ display: 'flex', gap: 10 }}>
            <button className="btn btn-ghost" onClick={() => setAddPatientOpen(true)}>
              + Add patient
            </button>
            <button className="btn btn-primary" onClick={() => setUploadOpen(true)}>
              ↑ Upload prescription
            </button>
          </div>
        </div>

        <div className="tabs">
          <button
            className={`tab${tab === 'patients' ? ' active' : ''}`}
            onClick={() => setTab('patients')}
          >
            Patients
          </button>
          <button
            className={`tab${tab === 'prescriptions' ? ' active' : ''}`}
            onClick={() => setTab('prescriptions')}
          >
            Prescriptions
          </button>
        </div>

        {tab === 'patients' && (
          <PatientsTable state={patientsState} />
        )}

        {tab === 'prescriptions' && (
          <PrescriptionsTable state={prescriptionsState} onDeleted={bump} />
        )}
      </main>

      {addPatientOpen && (
        <AddPatientModal
          onClose={() => setAddPatientOpen(false)}
          onCreated={() => {
            setAddPatientOpen(false);
            bump();
          }}
        />
      )}

      {uploadOpen && patientsState.status === 'ok' && (
        <UploadPrescriptionModal
          patients={patientsState.data}
          onClose={() => setUploadOpen(false)}
          onUploaded={() => {
            setUploadOpen(false);
            setTab('prescriptions');
            bump();
          }}
        />
      )}
    </>
  );
}

// ---------- patients table ----------

function PatientsTable({
  state,
}: {
  state: ReturnType<typeof useAsync<Patient[]>>;
}) {
  if (state.status === 'loading') return <div className="empty">Loading…</div>;
  if (state.status === 'error') return <div className="empty">Error: {state.error}</div>;
  if (state.data.length === 0) {
    return <div className="empty">No patients yet. Click “+ Add patient” to create one.</div>;
  }
  return (
    <div className="table">
      <div className="table-row head row-patients">
        <div>Initials</div>
        <div>Full name</div>
        <div>Age</div>
        <div>Sex</div>
        <div>Added</div>
        <div>#</div>
      </div>
      {state.data.map((p) => (
        <div key={p.id} className="table-row body row-patients">
          <div><strong>{p.initials}</strong></div>
          <div>{p.full_name ?? <span className="muted">—</span>}</div>
          <div>{p.age ?? '—'}</div>
          <div>{p.sex ?? '—'}</div>
          <div>{new Date(p.created_at).toLocaleDateString()}</div>
          <div className="muted">#{p.id}</div>
        </div>
      ))}
    </div>
  );
}

// ---------- prescriptions table ----------

function PrescriptionsTable({
  state,
  onDeleted,
}: {
  state: ReturnType<typeof usePolledAsync<Prescription[]>>;
  onDeleted: () => void;
}) {
  if (state.status === 'loading') return <div className="empty">Loading…</div>;
  if (state.status === 'error') return <div className="empty">Error: {state.error}</div>;
  if (state.data.length === 0) {
    return <div className="empty">No prescriptions uploaded yet.</div>;
  }

  async function del(id: number, docId: string) {
    if (!window.confirm(`Delete ${docId}? This removes the document and extraction too.`)) return;
    try {
      await api.deletePrescription(id);
      onDeleted();
    } catch (e) {
      alert('Delete failed: ' + (e as Error).message);
    }
  }

  return (
    <div className="table">
      <div className="table-row head row-prescriptions-del">
        <div>Document</div>
        <div>Patient</div>
        <div>Status</div>
        <div>Uploaded</div>
        <div>#</div>
        <div />
      </div>
      {state.data.map((pr) => (
        <div key={pr.id} className="table-row body row-prescriptions-del">
          <div><strong>{pr.document_id}</strong></div>
          <div>{pr.patient_initials}</div>
          <div>
            <span className={`pill pill-${pr.status.toLowerCase()}`}>{pr.status}</span>
          </div>
          <div>{new Date(pr.created_at).toLocaleString()}</div>
          <div className="muted">#{pr.id}</div>
          <div>
            <button
              className="icon-btn"
              title="Delete"
              onClick={() => del(pr.id, pr.document_id)}
              aria-label="Delete prescription"
            >
              ✕
            </button>
          </div>
        </div>
      ))}
    </div>
  );
}

// ---------- add patient modal ----------

function AddPatientModal({
  onClose,
  onCreated,
}: {
  onClose: () => void;
  onCreated: () => void;
}) {
  const [initials, setInitials] = useState('');
  const [fullName, setFullName] = useState('');
  const [age, setAge] = useState('');
  const [sex, setSex] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await api.createPatient({
        initials,
        fullName: fullName || undefined,
        age: age ? Number(age) : undefined,
        sex: sex || undefined,
      });
      onCreated();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-bg" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h3>Add patient</h3>
        <p className="modal-sub">Initials are required. The rest is optional.</p>
        {error && <div className="modal-error">{error}</div>}
        <form onSubmit={submit}>
          <div className="modal-field">
            <label>Initials *</label>
            <input
              value={initials}
              onChange={(e) => setInitials(e.target.value)}
              placeholder="e.g. AB"
              required
            />
          </div>
          <div className="modal-field">
            <label>Full name (optional)</label>
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} />
          </div>
          <div className="modal-field two">
            <div>
              <label>Age</label>
              <input type="number" min={0} max={120} value={age} onChange={(e) => setAge(e.target.value)} />
            </div>
            <div>
              <label>Sex</label>
              <select value={sex} onChange={(e) => setSex(e.target.value)}>
                <option value="">—</option>
                <option value="male">Male</option>
                <option value="female">Female</option>
              </select>
            </div>
          </div>
          <div className="modal-actions">
            <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={busy || !initials}>
              {busy ? 'Saving…' : 'Add patient'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

// ---------- upload prescription modal ----------

function UploadPrescriptionModal({
  patients,
  onClose,
  onUploaded,
}: {
  patients: Patient[];
  onClose: () => void;
  onUploaded: () => void;
}) {
  const [patientId, setPatientId] = useState<string>(patients[0]?.id.toString() ?? '');
  const [file, setFile] = useState<File | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (!file) {
      setError('Pick a .txt file to upload.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await api.uploadPrescription(Number(patientId), file);
      onUploaded();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  if (patients.length === 0) {
    return (
      <div className="modal-bg" onClick={onClose}>
        <div className="modal" onClick={(e) => e.stopPropagation()}>
          <h3>Upload prescription</h3>
          <p className="modal-sub">You need at least one patient first. Add one, then upload.</p>
          <div className="modal-actions">
            <button type="button" className="btn btn-primary" onClick={onClose}>OK</button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="modal-bg" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h3>Upload prescription</h3>
        <p className="modal-sub">Pick a patient and a .txt file with the report.</p>
        {error && <div className="modal-error">{error}</div>}
        <form onSubmit={submit}>
          <div className="modal-field">
            <label>Patient</label>
            <select value={patientId} onChange={(e) => setPatientId(e.target.value)}>
              {patients.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.initials}{p.full_name ? ` — ${p.full_name}` : ''}
                  {p.age ? ` · ${p.age}` : ''}
                </option>
              ))}
            </select>
          </div>
          <div className="modal-field">
            <label>Report file (.txt)</label>
            <label className={`filedrop${file ? ' has-file' : ''}`}>
              <input
                type="file"
                accept=".txt,text/plain"
                hidden
                onChange={(e) => setFile(e.target.files?.[0] ?? null)}
              />
              {file ? (
                <>
                  <strong>{file.name}</strong>
                  <div className="hint">{Math.round(file.size / 1024)} KB</div>
                </>
              ) : (
                <>
                  Click to pick a file
                  <div className="hint">Only .txt is supported right now</div>
                </>
              )}
            </label>
          </div>
          <div className="modal-actions">
            <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={busy || !file}>
              {busy ? 'Uploading…' : 'Upload'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
