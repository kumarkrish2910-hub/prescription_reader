import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import { useAsync } from '../hooks/useAsync';
import { session } from '../auth/session';
import '../styles/home.css';
import '../styles/dashboard.css';   // reuses .dash-user / .avatar / etc for the header chip

export default function Home() {
  const s = session.get();

  return (
    <div className="home">
      <HomeHeader />
      <section className="hero">
        <div className="hero-eyebrow">AI-assisted intake</div>
        <h2>
          Turn messy prescriptions<br />
          into reviewable <span className="accent">structured data</span>.
        </h2>
        <p className="hero-sub">
          Compounders upload adverse-drug-reaction reports. An AI extracts the 16
          fields a case report needs, with a quote and position for every value.
          Doctors verify each field against the source in one click.
        </p>
      </section>

      <section className="steps">
        <div className="step">
          <div className="step-num">01</div>
          <div className="step-icon">↑</div>
          <h3>Upload</h3>
          <p>A compounder picks a patient and uploads the report as plain text.</p>
        </div>
        <div className="step">
          <div className="step-num">02</div>
          <div className="step-icon">AI</div>
          <h3>Extract</h3>
          <p>The pipeline asks the model for 16 catalog-defined fields, every one with a quote and character positions in the source text.</p>
        </div>
        <div className="step">
          <div className="step-num">03</div>
          <div className="step-icon">✓</div>
          <h3>Review</h3>
          <p>A doctor opens the split-screen reviewer, clicks any field, sees the exact quote highlighted in the letter. Accept, question, or correct.</p>
        </div>
      </section>

      {!s && <RolePicker />}
      {s?.role === 'DOCTOR' && <DoctorWelcome username={s.username} />}
      {s?.role === 'COMPOUNDER' && <CompounderWelcome username={s.username} />}

      <footer className="home-foot">
        Built for Doctors by a Product Engineer sitting in a Bengaluru apartment.
      </footer>
    </div>
  );
}

// ---------- header that adapts to session ----------

function HomeHeader() {
  const s = session.get();
  const navigate = useNavigate();

  function logout() {
    session.clear();
    navigate(0);  // re-render Home as logged-out
  }

  return (
    <header className="home-top">
      <div className="home-top-inner">
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, fontSize: 20, fontWeight: 600 }}>
          <span className="mark" />
          Prescription Reader
        </div>
        {s && (
          <div className="dash-user" style={{ gap: 14 }}>
            <div className="avatar">{s.username.slice(0, 2).toUpperCase()}</div>
            <div>
              <div className="name">{s.username}</div>
              <div className="role-tag">{s.role}</div>
            </div>
            <button className="dash-logout" onClick={logout}>Sign out</button>
          </div>
        )}
      </div>
    </header>
  );
}

// ---------- not-logged-in: the two role cards ----------

function RolePicker() {
  return (
    <section className="role-section">
      <h3>Sign in to continue</h3>
      <p className="role-sub">Pick the role that matches what you came here to do.</p>
      <div className="role-grid">
        <Link to="/login?role=doctor" className="role-card">
          <div className="role-card-head">
            <div className="role-card-badge doctor">Dr</div>
            <div>
              <h4>I'm a doctor</h4>
              <div className="role-tag">Review &amp; verify</div>
            </div>
          </div>
          <p>
            See the queue of prescriptions waiting for review. Open a case,
            check each extracted value against the source letter, and sign off.
          </p>
          <div className="role-card-cta">Sign in as doctor →</div>
        </Link>

        <Link to="/login?role=compounder" className="role-card">
          <div className="role-card-head">
            <div className="role-card-badge compounder">Co</div>
            <div>
              <h4>I'm a compounder</h4>
              <div className="role-tag">Create &amp; upload</div>
            </div>
          </div>
          <p>
            Add patients to the system, upload new adverse-reaction reports,
            and track which ones have gone through the extraction pipeline.
          </p>
          <div className="role-card-cta">Sign in as compounder →</div>
        </Link>
      </div>
    </section>
  );
}

// ---------- logged-in doctor welcome ----------

function DoctorWelcome({ username }: { username: string }) {
  const state = useAsync(() => api.prescriptions(), []);
  const awaiting = state.status === 'ok' ? state.data.filter((p) => p.status === 'EXTRACTED').length : 0;
  const reviewed = state.status === 'ok' ? state.data.filter((p) => p.status === 'REVIEWED').length : 0;

  return (
    <section className="welcome-section">
      <div className="welcome-greeting">
        <span className="welcome-wave">👋</span>
        Welcome back, <strong>{username}</strong>
      </div>
      <div className="welcome-grid">
        <Link to="/doctor" className="welcome-card primary">
          <div className="welcome-card-eyebrow">Review queue</div>
          <div className="welcome-card-stat">{awaiting}</div>
          <div className="welcome-card-label">{awaiting === 1 ? 'prescription awaits your review' : 'prescriptions await your review'}</div>
          <div className="welcome-card-cta">Open review queue →</div>
        </Link>

        <div className="welcome-card">
          <div className="welcome-card-eyebrow">Signed off by you</div>
          <div className="welcome-card-stat">{reviewed}</div>
          <div className="welcome-card-label">cases completed</div>
          <div className="welcome-card-note">
            Each case carries the exact quote behind every field — no scrolling full letters.
          </div>
        </div>
      </div>
    </section>
  );
}

// ---------- logged-in compounder welcome ----------

function CompounderWelcome({ username }: { username: string }) {
  const presState = useAsync(() => api.prescriptions(), []);
  const patState = useAsync(() => api.patients(), []);

  const patientCount = patState.status === 'ok' ? patState.data.length : 0;
  const total = presState.status === 'ok' ? presState.data.length : 0;
  const pending = presState.status === 'ok' ? presState.data.filter((p) => p.status === 'PENDING').length : 0;

  return (
    <section className="welcome-section">
      <div className="welcome-greeting">
        <span className="welcome-wave">👋</span>
        Welcome back, <strong>{username}</strong>
      </div>
      <div className="welcome-grid">
        <Link to="/compounder" className="welcome-card primary">
          <div className="welcome-card-eyebrow">Your workspace</div>
          <div className="welcome-card-stat">{patientCount}</div>
          <div className="welcome-card-label">{patientCount === 1 ? 'patient on your list' : 'patients on your list'}</div>
          <div className="welcome-card-cta">Open workspace →</div>
        </Link>

        <div className="welcome-card">
          <div className="welcome-card-eyebrow">Prescriptions</div>
          <div className="welcome-card-stat">{total}</div>
          <div className="welcome-card-label">
            total uploaded {pending > 0 && <>· {pending} extracting</>}
          </div>
          <div className="welcome-card-note">
            Every upload records the AI's reply in <code>fixtures/</code> so it can be replayed offline.
          </div>
        </div>
      </div>
    </section>
  );
}
