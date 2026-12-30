// Skeleton (spec "Loading: skeletons"): nothing for the first 150 ms, then flat bars; one hidden "Loading…" for
// screen readers.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { act, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Skeleton, SkeletonLine, useSkeletonPhase } from '../src/ui/Skeleton.tsx';

beforeEach(() => { vi.useFakeTimers(); });
afterEach(() => { vi.useRealTimers(); });

describe('Skeleton', () => {
  it('shows no bars right after render, then bars once 150 ms have passed', () => {
    const { container } = render(<Skeleton><SkeletonLine width="60%" /></Skeleton>);
    expect(container.querySelector('.skeleton-bar')).toBeNull();
    act(() => { vi.advanceTimersByTime(149); });
    expect(container.querySelector('.skeleton-bar')).toBeNull();
    act(() => { vi.advanceTimersByTime(1); });
    expect(container.querySelector('.skeleton-bar')).not.toBeNull();
    expect(container.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('says "Loading…" once, however many bars there are', () => {
    render(<Skeleton><SkeletonLine width="60%" /><SkeletonLine width="40%" /></Skeleton>);
    act(() => { vi.advanceTimersByTime(150); });
    expect(screen.getAllByText('Loading…')).toHaveLength(1);
  });

  it('takes the hidden text from a label', () => {
    render(<Skeleton label="Loading the dive…"><SkeletonLine width="60%" /></Skeleton>);
    expect(screen.getByText('Loading the dive…')).toBeTruthy();
    expect(screen.queryByText('Loading…')).toBeNull();
  });
});

// The page-level phase: bars from 150 ms, and once shown at least 400 ms, then the content.
function Page({ loading }: { loading: boolean }) {
  const skeleton = useSkeletonPhase(loading);
  return skeleton
    ? <Skeleton><SkeletonLine width="60%" /></Skeleton>
    : <p>content</p>;
}

describe('useSkeletonPhase', () => {
  const bars = (c: HTMLElement) => c.querySelector('.skeleton-bar') !== null;

  it('shows no bars for a load done in 100 ms', () => {
    const { container, rerender } = render(<Page loading />);
    act(() => { vi.advanceTimersByTime(100); });
    rerender(<Page loading={false} />);
    expect(bars(container)).toBe(false);
    expect(screen.getByText('content')).toBeTruthy();
    act(() => { vi.advanceTimersByTime(1000); });
    expect(bars(container)).toBe(false);
  });

  it('holds the bars from 150 ms until 550 ms for a load done at 200 ms', () => {
    const { container, rerender } = render(<Page loading />);
    act(() => { vi.advanceTimersByTime(200); });
    expect(bars(container)).toBe(true);
    rerender(<Page loading={false} />);
    expect(bars(container)).toBe(true);
    act(() => { vi.advanceTimersByTime(349); });
    expect(bars(container)).toBe(true);
    act(() => { vi.advanceTimersByTime(1); });
    expect(bars(container)).toBe(false);
    expect(screen.getByText('content')).toBeTruthy();
  });

  it('shows the content at once for a load of 2 s', () => {
    const { container, rerender } = render(<Page loading />);
    act(() => { vi.advanceTimersByTime(2000); });
    expect(bars(container)).toBe(true);
    rerender(<Page loading={false} />);
    expect(bars(container)).toBe(false);
    expect(screen.getByText('content')).toBeTruthy();
  });
});

describe('Skeleton bar colour (FAH-1077)', () => {
  it('paints the bars with the skeleton token, which equals the Android kit value', () => {
    const css = readFileSync(join(process.cwd(), 'src/ui/ui.css'), 'utf8');
    const rule = /^\.skeleton-bar\s*\{([^}]*)\}/m.exec(css)?.[1] ?? '';
    expect(rule).toMatch(/background:\s*var\(--color-skeleton\)/);
  });
});
