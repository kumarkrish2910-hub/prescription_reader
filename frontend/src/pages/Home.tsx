import { Link } from 'react-router-dom';
import '../styles/home.css';

export default function Home() {
  return (
    <div className="home">
      <header className="home-top">
        <div className="home-top-inner">
          <span className="mark" />
          Prescription Reader
        </div>
      </header>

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

      <footer className="home-foot">
        Built for Doctors by a Product Engineer sitting in a Bengaluru apartment.
      </footer>
    </div>
  );
}
