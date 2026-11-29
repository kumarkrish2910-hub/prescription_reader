import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import DashHeader from '../components/DashHeader';
import type { Prescription } from '../api/types';
import '../styles/dashboard.css';

export default function DoctorDashboard() {
  const state = useAsync(() => api.prescriptions(), []);

  if (state.status === 'loading') {
    return (
      <>
        <DashHeader />
        <main className="dash-main"><div className="empty">Loading…</div></main>
      </>
    );
  }

  if (state.status === 'error') {
    return (
      <>
        <DashHeader />
        <main className="dash-main"><div className="empty">Error: {state.error}</div></main>
      </>
    );
  }

  const list = state.data;
  const pending = list.filter((p) => p.status === 'PENDING');
  const reviewed = list.filter((p) => p.status !== 'PENDING');

  return (
    <>
      <DashHeader />
      <main className="dash-main">
        <div className="dash-title">
          <h2>
            Review queue
            <span className="count">{pending.length} pending · {reviewed.length} reviewed</span>
          </h2>
        </div>

        <h3 style={{ marginBottom: 12 }}>Pending review</h3>
        {pending.length === 0 ? (
          <div className="empty">Nothing to review. Compounder hasn't uploaded anything new.</div>
        ) : (
          <PrescriptionList list={pending} />
        )}

        <h3 style={{ marginTop: 32, marginBottom: 12 }}>Reviewed</h3>
        {reviewed.length === 0 ? (
          <div className="empty" style={{ padding: '20px' }}>No reviewed prescriptions yet.</div>
        ) : (
          <PrescriptionList list={reviewed} />
        )}
      </main>
    </>
  );
}

function PrescriptionList({ list }: { list: Prescription[] }) {
  return (
    <div className="table">
      <div className="table-row head row-prescriptions">
        <div>Document</div>
        <div>Patient</div>
        <div>Status</div>
        <div>Uploaded</div>
        <div>#</div>
      </div>
      {list.map((pr) => (
        <Link
          key={pr.id}
          to={`/documents/${pr.document_id}`}
          className="table-row body row-prescriptions linkable"
          style={{ textDecoration: 'none', color: 'inherit' }}
        >
          <div><strong>{pr.document_id}</strong></div>
          <div>{pr.patient_initials}</div>
          <div>
            <span className={`pill pill-${pr.status.toLowerCase()}`}>{pr.status}</span>
          </div>
          <div>{new Date(pr.created_at).toLocaleString()}</div>
          <div className="muted">#{pr.id}</div>
        </Link>
      ))}
    </div>
  );
}
