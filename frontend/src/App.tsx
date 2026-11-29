import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import Home from './pages/Home';
import Login from './pages/Login';
import DoctorDashboard from './pages/DoctorDashboard';
import CompounderDashboard from './pages/CompounderDashboard';
import ReviewScreen from './pages/ReviewScreen';
import { session } from './auth/session';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />

      <Route path="/doctor" element={<RequireRole role="DOCTOR"><DoctorDashboard /></RequireRole>} />
      <Route path="/compounder" element={<RequireRole role="COMPOUNDER"><CompounderDashboard /></RequireRole>} />
      <Route path="/documents/:id" element={<RequireAuth><ReviewScreen /></RequireAuth>} />

      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}

function RequireAuth({ children }: { children: React.ReactElement }) {
  const s = session.get();
  if (!s) return <Navigate to="/" replace />;
  return children;
}

function RequireRole({
  role,
  children,
}: {
  role: 'DOCTOR' | 'COMPOUNDER';
  children: React.ReactElement;
}) {
  const s = session.get();
  if (!s) return <Navigate to="/login" replace />;
  if (s.role !== role) return <Navigate to={s.role === 'DOCTOR' ? '/doctor' : '/compounder'} replace />;
  return children;
}

function NotFound() {
  return (
    <div className="container">
      <h2>Page not found</h2>
      <p><a href="/">← back to home</a></p>
    </div>
  );
}
