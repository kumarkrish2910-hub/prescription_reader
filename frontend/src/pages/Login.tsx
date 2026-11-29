import { FormEvent, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import { session } from '../auth/session';
import '../styles/home.css';

export default function Login() {
  const [params] = useSearchParams();
  const role = params.get('role') === 'doctor' ? 'doctor' : 'compounder';
  const navigate = useNavigate();

  const [username, setUsername] = useState(role === 'doctor' ? 'doctor1' : 'compounder1');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const resp = await api.login(username, password);
      session.set({ id: resp.id, username: resp.username, role: resp.role });
      navigate(resp.role === 'DOCTOR' ? '/doctor' : '/compounder', { replace: true });
    } catch (err) {
      setError((err as Error).message.includes('401')
        ? 'Wrong username or password.'
        : (err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="login-shell">
      <div className="login-card">
        <h2>Sign in</h2>
        <p className="login-sub">
          {role === 'doctor' ? 'Doctor sign-in' : 'Compounder sign-in'}
        </p>

        {error && <div className="login-error">{error}</div>}

        <form onSubmit={submit}>
          <div className="login-field">
            <label>Username</label>
            <input
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoComplete="username"
              required
            />
          </div>
          <div className="login-field">
            <label>Password</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </div>
          <button type="submit" className="login-btn" disabled={busy}>
            {busy ? 'Signing in…' : 'Sign in'}
          </button>
        </form>

        <div className="login-hint">
          Demo accounts:<br />
          doctor → <code>doctor1</code> / <code>doctor</code><br />
          compounder → <code>compounder1</code> / <code>compounder</code>
        </div>

        <Link to="/" className="login-back">← back to home</Link>
      </div>
    </div>
  );
}
