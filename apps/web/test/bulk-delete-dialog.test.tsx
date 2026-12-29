// The bulk delete dialog holds every provider line behind the skeleton (FAH-1058, FAH-1068): the "unknown" line
// does not show while the skeleton does, and shows once the dialog is ready.
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { api } from '../src/api.ts';
import { DeleteDivesDialog } from '../src/DeleteDive.tsx';

beforeEach(() => { vi.useFakeTimers(); });
afterEach(() => { vi.useRealTimers(); vi.restoreAllMocks(); });

describe('the bulk delete dialog', () => {
  it('shows the unknown-state line only once the skeleton is gone', async () => {
    // The dive reads fine; the Provider state read fails after 200 ms, so the state is unknown and the skeleton is held.
    vi.spyOn(api, 'GET').mockImplementation(((path: string) => path === '/api/dives/{id}/providers'
      ? new Promise((_, reject) => setTimeout(() => reject(new Error('down')), 200))
      : Promise.resolve({ data: { id: 'd1', version: 1 }, response: new Response(null, { status: 200 }) })) as never);
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    const { container } = render(
      <QueryClientProvider client={client}>
        <DeleteDivesDialog dives={[{ id: 'd1', name: 'Dive 1' }]} onClose={() => {}} onDeleted={() => {}} />
      </QueryClientProvider>,
    );
    await act(async () => { await vi.advanceTimersByTimeAsync(250); });
    // The read has failed, the skeleton (shown from 150 ms) is held until 550 ms.
    expect(container.ownerDocument.querySelector('.skeleton-bar')).not.toBeNull();
    expect(screen.queryByText(/state at the providers is unknown/i)).toBeNull();
    await act(async () => { await vi.advanceTimersByTimeAsync(400); });
    expect(container.ownerDocument.querySelector('.skeleton-bar')).toBeNull();
    expect(screen.getByText(/state at the providers is unknown for Dive 1/i)).toBeTruthy();
  });
});
