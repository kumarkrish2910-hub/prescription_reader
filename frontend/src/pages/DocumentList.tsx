import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import AppHeader from '../components/AppHeader';
import '../styles/pages.css';

export default function DocumentList() {
  const state = useAsync(() => api.documents(), []);

  return (
    <>
      <AppHeader />
      <main className="doc-list">
        <h2 className="doc-list-heading">Documents</h2>
        <p className="doc-list-subheading">
          Select a document to review the extracted fields against its source text.
        </p>

        {state.status === 'loading' && <LoadingGrid />}
        {state.status === 'error' && (
          <div className="state-box error">Could not load documents: {state.error}</div>
        )}
        {state.status === 'ok' && state.data.length === 0 && (
          <div className="state-box">No documents yet.</div>
        )}
        {state.status === 'ok' && state.data.length > 0 && (
          <div className="doc-grid">
            {state.data.map((d) => (
              <Link key={d.id} to={`/documents/${d.id}`} className="doc-card">
                <div className="doc-card-id">{d.id}</div>
                <div className="doc-card-title">{d.title}</div>
                <div className="doc-card-meta">
                  {d.case_count > 0 ? (
                    <span className="badge badge-ok">
                      {d.case_count} {d.case_count === 1 ? 'case' : 'cases'}
                    </span>
                  ) : (
                    <span className="badge badge-warn">
                      {d.flags[0] ?? 'no case'}
                    </span>
                  )}
                  <span className="muted" aria-hidden>→</span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </main>
    </>
  );
}

function LoadingGrid() {
  return (
    <div className="doc-grid">
      {Array.from({ length: 6 }).map((_, i) => (
        <div
          key={i}
          className="doc-card"
          style={{ pointerEvents: 'none' }}
        >
          <div className="skeleton" style={{ height: 14, width: '30%' }} />
          <div className="skeleton" style={{ height: 20, width: '85%' }} />
          <div className="skeleton" style={{ height: 24, width: '40%' }} />
        </div>
      ))}
    </div>
  );
}
