import { ReactNode } from 'react';

interface Props {
  crumbs?: ReactNode;
  children?: ReactNode;
}

export default function AppHeader({ crumbs, children }: Props) {
  return (
    <header className="app-header">
      <div className="app-header-inner">
        <h1>
          <span className="mark" aria-hidden />
          Case Intake Review
        </h1>
        {crumbs && <div className="crumbs">{crumbs}</div>}
        {children}
      </div>
    </header>
  );
}
