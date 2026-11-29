import { Link, useNavigate } from 'react-router-dom';
import { session } from '../auth/session';

export default function DashHeader() {
  const s = session.get();
  const navigate = useNavigate();

  function logout() {
    session.clear();
    navigate('/', { replace: true });
  }

  const initials = (s?.username ?? '?').slice(0, 2).toUpperCase();

  return (
    <header className="dash-top">
      <div className="dash-top-inner">
        <Link to="/" className="dash-brand" style={{ textDecoration: 'none', color: 'inherit' }}>
          <span className="mark" />
          Prescription Reader
        </Link>
        <div className="dash-user">
          <div className="avatar">{initials}</div>
          <div>
            <div className="name">{s?.username ?? 'guest'}</div>
            <div className="role-tag">{s?.role ?? ''}</div>
          </div>
          <button className="dash-logout" onClick={logout}>
            Sign out
          </button>
        </div>
      </div>
    </header>
  );
}
