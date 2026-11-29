import { Routes, Route } from 'react-router-dom';
import DocumentList from './pages/DocumentList';
import ReviewScreen from './pages/ReviewScreen';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<DocumentList />} />
      <Route path="/documents/:id" element={<ReviewScreen />} />
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}

function NotFound() {
  return (
    <div className="container">
      <h2>Page not found</h2>
      <p>
        <a href="/">← back to documents</a>
      </p>
    </div>
  );
}
