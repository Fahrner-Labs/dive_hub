// Loading (UI overhaul): flat bars in the shape of what comes, shown only after SHOW_AFTER_MS so a fast load shows
// nothing, then the content. Screen readers get one "Loading…" and the wrapper is busy; the bars are decoration.
import { useEffect, useRef, useState, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Icon } from './Icon.tsx';

const SHOW_AFTER_MS = 150;
const MIN_SHOWN_MS = 400;

/** False until `ms` have passed since the first render. */
export function useDelayed(ms: number): boolean {
  const [passed, setPassed] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setPassed(true), ms);
    return () => clearTimeout(timer);
  }, [ms]);
  return passed;
}

/**
 * Whether a page shows its skeleton: true while loading, and after the load ends for as long as a shown skeleton
 * has not yet been up MIN_SHOWN_MS. A load that ends before SHOW_AFTER_MS never shows bars. Every skeleton call
 * site uses it, so no page swaps bars out after a flash.
 */
export function useSkeletonPhase(isLoading: boolean): boolean {
  const [wasLoading, setWasLoading] = useState(isLoading);
  const [shown, setShown] = useState(false);
  const [holding, setHolding] = useState(false);
  const shownAt = useRef(0);
  if (wasLoading !== isLoading) {
    setWasLoading(isLoading);
    if (isLoading) { setShown(false); setHolding(false); } else if (shown && Date.now() - shownAt.current < MIN_SHOWN_MS) setHolding(true);
  }
  useEffect(() => {
    if (!isLoading || shown) return;
    const timer = setTimeout(() => { shownAt.current = Date.now(); setShown(true); }, SHOW_AFTER_MS);
    return () => clearTimeout(timer);
  }, [isLoading, shown]);
  useEffect(() => {
    if (!holding) return;
    const timer = setTimeout(() => { setHolding(false); setShown(false); }, Math.max(0, MIN_SHOWN_MS - (Date.now() - shownAt.current)));
    return () => clearTimeout(timer);
  }, [holding]);
  return isLoading || holding;
}

export function Skeleton({ children, label }: { children: ReactNode; label?: string }) {
  const { t } = useTranslation();
  const shown = useDelayed(SHOW_AFTER_MS);
  return (
    <div className="skeleton" aria-busy="true">
      <span className="visually-hidden">{label ?? t('common.loading')}</span>
      {shown && <div className="skeleton-shape" aria-hidden="true">{children}</div>}
    </div>
  );
}

/** One text line at the current font size. */
export function SkeletonLine({ width }: { width: string }) {
  return <span className="skeleton-bar skeleton-line" style={{ width }} />;
}

export function SkeletonBlock({ height, width }: { height: string; width?: string }) {
  return <span className="skeleton-bar skeleton-block" style={{ height, ...(width && { width }) }} />;
}

/** The Divers, sites, centres and settings lists: `rows` rows of a name and a shorter second line. */
export function RowsSkeleton({ rows }: { rows: number }) {
  return (
    <Skeleton>
      <div className="skeleton-rows">
        {Array.from({ length: rows }, (_, i) => (
          <div className="skeleton-row" key={i}>
            <SkeletonLine width={`${40 + (i % 3) * 10}%`} />
            <SkeletonLine width={`${20 + (i % 2) * 10}%`} />
          </div>
        ))}
      </div>
    </Skeleton>
  );
}

/** Eight rows in one tile on the dive-row grid (pages.css), with a block the size of the profile sketch. */
export function LogbookSkeleton() {
  return (
    <Skeleton>
      <div className="dive-list">
        <div className="dive-grid">
          <div className="dive-group">
            <div className="panel dive-tile">
            <div className="dive-rows">
              {Array.from({ length: 8 }, (_, i) => (
                <div className="dive-row" key={i}>
                  <span className="dive-no"><SkeletonLine width="4ch" /></span>
                  <div className="dive-main">
                    <SkeletonLine width={`${45 + (i % 3) * 10}%`} />
                    <p className="dive-facts"><SkeletonLine width={`${25 + (i % 2) * 10}%`} /></p>
                  </div>
                  <span className="skeleton-bar sketch" />
                  <span className="dive-buddies" />
                  <span className="dive-figures">
                    <span className="num"><SkeletonLine width="5.15ch" /></span>
                    <span className="num"><SkeletonLine width="5.15ch" /></span>
                  </span>
                </div>
              ))}
            </div>
            </div>
          </div>
        </div>
      </div>
    </Skeleton>
  );
}

/**
 * The dive page at its loaded geometry (states.md rule 3): the way back and the title, then the facts tile and the
 * profile tile with the real classes. The labels are real text, the values are grey blocks; the tiles below them come
 * with their content.
 */
export function DiveSkeleton() {
  const { t } = useTranslation();
  const fact = (label: string, className?: string, note = false, tall = false) => (
    <div {...(className && { className })}>
      <dt>{label}</dt>
      <dd>
        <span className={tall ? 'skeleton-bar skeleton-value skeleton-position' : 'skeleton-bar skeleton-value'} />
        {note && <span className="recorded-value"><span className="skeleton-bar skeleton-note" /></span>}
      </dd>
    </div>
  );
  return (
    <Skeleton>
      <div className="skeleton-dive">
        <div className="dive-head">
          <p><span className="back-link"><Icon name="back" />{t('dive.back')}</span></p>
          <div className="page-head">
            <div className="page-head-text">
              <div className="skeleton-title"><span className="skeleton-bar" /></div>
              <p className="title-meta"><span className="skeleton-bar skeleton-meta" /></p>
            </div>
            <div className="page-actions">
              <div className="neighbours"><span className="skeleton-bar skeleton-neighbour" /></div>
              <span className="skeleton-bar skeleton-action" />
              <span className="skeleton-bar skeleton-action" />
            </div>
          </div>
        </div>
        <section className="panel dive-facts-tile">
          <dl className="facts">
            {fact(t('dive.maxDepth'), 'fact-hero')}
            {fact(t('dive.duration'), 'fact-hero')}
            {fact(t('dive.waterTemperature'), 'fact-hero')}
            {fact(t('dive.gas'), 'fact-hero')}
            {fact(t('dive.avgDepth'))}
            {fact(t('dive.waterType'), undefined, true)}
            {fact(t('dive.position'), 'fact-wide', false, true)}
          </dl>
        </section>
        <section className="panel dive-profile-tile">
          <SkeletonBlock height="calc(var(--skeleton-profile-height) + var(--profile-readout-line) + var(--space-3))" />
        </section>
      </div>
    </Skeleton>
  );
}
