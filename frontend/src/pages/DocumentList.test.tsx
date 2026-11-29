import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import DocumentList from './DocumentList';

const fetchMock = vi.fn();
beforeEach(() => {
  globalThis.fetch = fetchMock as unknown as typeof fetch;
});

function mockOk(body: unknown) {
  fetchMock.mockResolvedValueOnce({
    ok: true,
    json: async () => body,
  } as Response);
}

describe('DocumentList', () => {
  it('renders every document from the API', async () => {
    mockOk([
      { id: 'D01', title: 'St Alder', case_count: 1, flags: [] },
      { id: 'D02', title: 'Royal Westbrook', case_count: 0, flags: ['seed_pending'] },
    ]);

    render(
      <MemoryRouter>
        <DocumentList />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('D01')).toBeInTheDocument());
    expect(screen.getByText('St Alder')).toBeInTheDocument();
    expect(screen.getByText('1 case')).toBeInTheDocument();
    expect(screen.getByText('seed_pending')).toBeInTheDocument();
  });

  it('shows an error state on failure', async () => {
    fetchMock.mockRejectedValueOnce(new Error('network down'));
    render(
      <MemoryRouter>
        <DocumentList />
      </MemoryRouter>,
    );
    await waitFor(() =>
      expect(screen.getByText(/could not load/i)).toBeInTheDocument(),
    );
  });
});
