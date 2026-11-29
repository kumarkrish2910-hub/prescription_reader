import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import DocumentPanel from './DocumentPanel';

describe('DocumentPanel', () => {
  it('renders plain text with no selection', () => {
    render(
      <DocumentPanel
        docId="D01"
        text="Hello world"
        selectedField={null}
      />,
    );
    expect(screen.getByText(/Hello world/)).toBeInTheDocument();
    expect(document.querySelector('mark')).toBeNull();
  });

  it('highlights the selected field quote at the given positions', () => {
    //              0         1
    //              0123456789012345
    const text = 'Hello Mrs M.K. today';
    render(
      <DocumentPanel
        docId="D01"
        text={text}
        selectedField={{
          status: 'extracted',
          value: 'MK',
          confidence: 'high',
          provenance: [{ quote: 'Mrs M.K.', start: 6, end: 14 }],
        }}
      />,
    );
    const mark = document.querySelector('mark');
    expect(mark).not.toBeNull();
    expect(mark!.textContent).toBe('Mrs M.K.');
  });
});
