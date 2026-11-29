import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { usePolledAsync } from '../hooks/usePolledAsync';
import DashHeader from '../components/DashHeader';
import type { Prescription } from '../api/types';
import '../styles/dashboard.css';

export default function DoctorDashboard() {
  const state = usePolledAsync(
    () => api.prescriptions(),
    [],
    (list) => list.some((p) => p.status === 'PENDING'),
    4000,
  );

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
  const extracting = list.filter((p) => p.status === 'PENDING');
  const awaitingReview = list.filter((p) => p.status === 'EXTRACTED');
  const reviewed = list.filter((p) => p.status === 'REVIEWED');

  return (
    <>
      <DashHeader />
      <main className="dash-main">
        <div className="dash-title">
          <h2>
            Review queue
            <span className="count">
              {awaitingReview.length} to review · {reviewed.length} signed off
            </span>
          </h2>
        </div>

        {extracting.length > 0 && (
          <>
            <h3 style={{ marginBottom: 12, color: 'var(--ink-500)' }}>
              Being extracted ({extracting.length})
            </h3>
            <PendingList list={extracting} />
          </>
        )}

        <h3 style={{ marginTop: extracting.length > 0 ? 32 : 0, marginBottom: 12 }}>
          Awaiting your review
        </h3>
        {awaitingReview.length === 0 ? (
          <div className="empty">
            {extracting.length > 0
              ? 'Hold tight — new uploads are still being extracted.'
              : 'Nothing to review. Compounder hasn\'t uploaded anything new.'}
          </div>
        ) : (
          <PrescriptionList list={awaitingReview} />
        )}

        <h3 style={{ marginTop: 32, marginBottom: 12 }}>Reviewed by you</h3>
        {reviewed.length === 0 ? (
          <div className="empty" style={{ padding: 20 }}>No reviewed prescriptions yet.</div>
        ) : (
          <PrescriptionList list={reviewed} />
        )}
      </main>
    </>
  );
}

/** Non-clickable muted rows for in-progress extractions. */
function PendingList({ list }: { list: Prescription[] }) {
  return (
    <div className="table" style={{ opacity: 0.75 }}>
      <div className="table-row head row-prescriptions">
        <div>Document</div>
        <div>Patient</div>
        <div>Status</div>
        <div>Uploaded</div>
        <div>#</div>
      </div>
      {list.map((pr) => (
        <div key={pr.id} className="table-row body row-prescriptions">
          <div><strong>{pr.document_id}</strong></div>
          <div>{pr.patient_initials}</div>
          <div>
            <span className="pill pill-pending">EXTRACTING…</span>
          </div>
          <div>{new Date(pr.created_at).toLocaleString()}</div>
          <div className="muted">#{pr.id}</div>
        </div>
      ))}
    </div>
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
