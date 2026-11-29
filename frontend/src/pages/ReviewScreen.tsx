import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import AppHeader from '../components/AppHeader';
import DocumentPanel from '../components/DocumentPanel';
import FieldsPanel from '../components/FieldsPanel';
import '../styles/pages.css';
import '../styles/review.css';

export default function ReviewScreen() {
  const { id = '' } = useParams();
  const catalogState = useAsync(() => api.catalog(), []);
  const docState = useAsync(() => api.document(id), [id]);

  const [caseIndex, setCaseIndex] = useState(0);
  const [selectedFieldId, setSelectedFieldId] = useState<string | null>(null);

  const loading = catalogState.status === 'loading' || docState.status === 'loading';
  const error =
    catalogState.status === 'error'
      ? catalogState.error
      : docState.status === 'error'
        ? docState.error
        : null;

  return (
    <>
      <AppHeader
        crumbs={
          <Link to="/" className="back-link">
            ← Documents
          </Link>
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

  // Empty state: no cases + flags explain why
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
            <p>
              Reason: <strong>{extraction.flags.join(', ')}</strong>
            </p>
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
      <DocumentPanel
        docId={doc.id}
        text={doc.text}
        selectedField={selectedField}
      />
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
