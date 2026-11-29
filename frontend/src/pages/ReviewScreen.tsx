import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import AppHeader from '../components/AppHeader';
import DocumentPanel from '../components/DocumentPanel';
import FieldsPanel from '../components/FieldsPanel';
import { session } from '../auth/session';
import type { Prescription } from '../api/types';
import '../styles/pages.css';
import '../styles/review.css';
import '../styles/dashboard.css';  // for .btn / .pill in the crumbs

export default function ReviewScreen() {
  const { id = '' } = useParams();
  const navigate = useNavigate();
  const s = session.get();

  const catalogState = useAsync(() => api.catalog(), []);
  const docState = useAsync(() => api.document(id), [id]);

  // Track the prescription row so we know its DB status for sign-off.
  const [prescription, setPrescription] = useState<Prescription | null>(null);
  const [signing, setSigning] = useState(false);
  useEffect(() => {
    api
      .prescriptionByDocumentId(id)
      .then(setPrescription)
      .catch(() => setPrescription(null));
  }, [id]);

  const [caseIndex, setCaseIndex] = useState(0);
  const [selectedFieldId, setSelectedFieldId] = useState<string | null>(null);

  const loading = catalogState.status === 'loading' || docState.status === 'loading';
  const error =
    catalogState.status === 'error'
      ? catalogState.error
      : docState.status === 'error'
        ? docState.error
        : null;

  async function markReviewed() {
    if (!prescription) return;
    setSigning(true);
    try {
      const updated = await api.markReviewed(prescription.document_id);
      setPrescription(updated);
      navigate('/doctor');
    } catch (e) {
      alert('Sign-off failed: ' + (e as Error).message);
    } finally {
      setSigning(false);
    }
  }

  const backTo = s?.role === 'DOCTOR' ? '/doctor' : s?.role === 'COMPOUNDER' ? '/compounder' : '/';
  const backLabel = s?.role === 'DOCTOR' ? '← Review queue' : s?.role === 'COMPOUNDER' ? '← Workspace' : '← Home';

  return (
    <>
      <AppHeader
        crumbs={
          <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <Link to={backTo} className="back-link">
              {backLabel}
            </Link>
            {s?.role === 'DOCTOR' && prescription?.status === 'EXTRACTED' && (
              <button
                className="btn btn-primary"
                onClick={markReviewed}
                disabled={signing}
              >
                {signing ? 'Signing off…' : '✓ Mark as reviewed'}
              </button>
            )}
            {s?.role === 'DOCTOR' && prescription?.status === 'REVIEWED' && (
              <span className="pill pill-reviewed">Already signed off</span>
            )}
            {s?.role === 'DOCTOR' && prescription?.status === 'PENDING' && (
              <span className="pill pill-pending">Extraction in progress…</span>
            )}
          </div>
        }
      />

      {loading && <SkeletonReview />}

      {error && <div className="state-box error" style={{ margin: 24 }}>{error}</div>}

      {!loading && !error && catalogState.status === 'ok' && docState.status === 'ok' && (
        <Loaded
          catalog={catalogState.data}
          doc={docState.data}
          caseIndex={caseIndex}
          setCaseIndex={setCaseIndex}
          selectedFieldId={selectedFieldId}
          setSelectedFieldId={setSelectedFieldId}
        />
      )}
    </>
  );
}

function Loaded({
  catalog,
  doc,
  caseIndex,
  setCaseIndex,
  selectedFieldId,
  setSelectedFieldId,
}: {
  catalog: import('../api/types').Catalog;
  doc: import('../api/types').DocumentDetail;
  caseIndex: number;
  setCaseIndex: (n: number) => void;
  selectedFieldId: string | null;
  setSelectedFieldId: (s: string | null) => void;
}) {
  const extraction = doc.extraction;
  const cases = extraction?.cases ?? [];

  if (cases.length === 0) {
    return (
      <div className="review" style={{ gridTemplateColumns: '1fr', height: 'auto' }}>
        <section className="doc-panel">
          <div className="doc-panel-header">
            <span>{doc.id} · document</span>
            <span>{doc.text.length.toLocaleString()} chars</span>
          </div>
          <div className="doc-panel-body">{doc.text}</div>
        </section>
        <div className="state-box">
          <h3 style={{ marginBottom: 8 }}>No case extracted</h3>
          {extraction?.flags?.length ? (
            <p>Reason: <strong>{extraction.flags.join(', ')}</strong></p>
          ) : (
            <p>This document did not produce a valid case.</p>
          )}
        </div>
      </div>
    );
  }

  const activeCase = cases[Math.min(caseIndex, cases.length - 1)];
  const selectedField = selectedFieldId ? activeCase.fields[selectedFieldId] ?? null : null;

  return (
    <main className="review">
      <DocumentPanel docId={doc.id} text={doc.text} selectedField={selectedField} />
      <FieldsPanel
        catalog={catalog}
        activeCase={activeCase}
        selectedFieldId={selectedFieldId}
        onSelect={setSelectedFieldId}
        caseTabs={
          cases.length > 1 && (
            <div className="case-tabs">
              {cases.map((_, i) => (
                <button
                  key={i}
                  className={`case-tab${i === caseIndex ? ' active' : ''}`}
                  onClick={() => {
                    setCaseIndex(i);
                    setSelectedFieldId(null);
                  }}
                >
                  Case {i + 1}
                </button>
              ))}
            </div>
          )
        }
      />
    </main>
  );
}

function SkeletonReview() {
  return (
    <div className="review">
      <section className="doc-panel">
        <div className="doc-panel-header"><span className="skeleton" style={{ width: 120, height: 14 }} /></div>
        <div className="doc-panel-body">
          <div className="skeleton" style={{ height: 14, marginBottom: 10 }} />
          <div className="skeleton" style={{ height: 14, marginBottom: 10 }} />
          <div className="skeleton" style={{ height: 14, marginBottom: 10, width: '80%' }} />
          <div className="skeleton" style={{ height: 14, marginBottom: 10 }} />
        </div>
      </section>
      <section className="fields-panel">
        <div className="fields-panel-header"><span className="skeleton" style={{ width: 160, height: 14 }} /></div>
        <div className="fields-panel-body" style={{ padding: 16 }}>
          {Array.from({ length: 8 }).map((_, i) => (
            <div key={i} className="skeleton" style={{ height: 32, marginBottom: 10 }} />
          ))}
        </div>
      </section>
    </div>
  );
}
