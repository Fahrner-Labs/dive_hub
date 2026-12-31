// The push-run send button says "Nothing to send." only once the preview has loaded and really holds nothing (FAH-1089).
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, keys, type ConnectionView, type Me } from '../src/api.ts';
import { SendDivesDialog } from '../src/PushRun.tsx';

const connection = { id: 'c1', provider: 'subsurface' } as unknown as ConnectionView;
const empty = {
  send: 0, dives: [], withLeftOut: 0, estimatedSeconds: 0, leftOut: { upToDate: 0 }, blocked: { total: 0, dives: [] }, beyondCeiling: 0, limits: { maxDives: 100 },
  counts: { create: 0, update: 0, number: 0, numberRemovingVerification: 0, updateRemovingVerification: 0, numberTaken: 0 },
  numberPlan: [], heldAtProvider: [],
};

function renderDialog() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  client.setQueryData(keys.me, { preferences: { units: 'metric' } } as unknown as Me);
  render(<QueryClientProvider client={client}><SendDivesDialog connection={connection} provider={undefined} ids={['d1']} onClose={() => {}} /></QueryClientProvider>);
}

afterEach(() => vi.restoreAllMocks());

describe('push-run send button reason', () => {
  it('while the preview has not loaded, the button is disabled without a reason', async () => {
    vi.spyOn(api, 'POST').mockReturnValue(new Promise(() => {}) as never);
    renderDialog();
    const button = await screen.findByRole('button', { name: /send/i });
    expect((button as HTMLButtonElement).disabled || button.getAttribute('aria-disabled') === 'true').toBe(true);
    expect(screen.queryByText('Nothing to send.')).toBeNull();
    expect(button.getAttribute('aria-describedby')).toBeNull();
  });

  it('with a loaded preview and nothing to send, the button carries the reason', async () => {
    vi.spyOn(api, 'POST').mockResolvedValue({ data: empty, response: new Response(null, { status: 200 }) } as never);
    renderDialog();
    await waitFor(() => expect(screen.getByText('Nothing to send.')).toBeTruthy());
  });

  it('while a reload still shows the previous empty preview as placeholder, the button has no reason', async () => {
    const withNumbers = { ...empty, counts: { ...empty.counts, number: 1 } };
    vi.spyOn(api, 'POST')
      .mockResolvedValueOnce({ data: withNumbers, response: new Response(null, { status: 200 }) } as never)
      .mockReturnValue(new Promise(() => {}) as never);
    renderDialog();
    await waitFor(() => expect(screen.getByText('Nothing to send.')).toBeTruthy());
    // A new choice changes the request: the preview reloads and keeps the empty result as placeholder.
    await userEvent.click(screen.getByRole('checkbox', { name: /number/i }));
    await waitFor(() => expect(screen.queryByText('Nothing to send.')).toBeNull());
    const button = screen.getByRole('button', { name: /send/i });
    expect((button as HTMLButtonElement).disabled || button.getAttribute('aria-disabled') === 'true').toBe(true);
    expect(button.getAttribute('aria-describedby')).toBeNull();
  });
});
