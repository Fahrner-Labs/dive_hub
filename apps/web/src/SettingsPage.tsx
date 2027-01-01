import { Suspense, useLayoutEffect } from 'react';
import { useTranslation } from 'react-i18next';
import type { Me } from './api.ts';
import { DisplaySettings, ReportProblemSettings, SecuritySettings } from './AccountSettings.tsx';
import { AiAccess } from './AiAccess.tsx';
import { Connections } from './Connections.tsx';
import { Devices } from './Devices.tsx';
import { PlanSettings } from './PlanSettings.tsx';
import { lazyWithReload } from './lib/lazy-reload.ts';
import { useRoomy, useWide } from './lib/narrow.ts';
import { usePageTitle } from './lib/page.ts';
import { isSettingsSection, SETTINGS_SECTIONS, settingsHref, type SettingsSection } from './lib/settings.ts';
import { Icon, Notice, PageHeader, Panel, RowsSkeleton } from './ui/index.ts';

// Administration loads on demand: most people never open it (it was a chunk of its own as a page).
const AdminSettings = lazyWithReload(() => import('./AdminSettings.tsx').then((m) => ({ default: m.AdminSettings })));

/**
 * Settings (UI overhaul, "The shell"): one area with a view per section, the section's name its h1. From 64rem
 * "#/settings" alone opens Display, and the sections are a row of tabs above the view; from 90rem, with room beside the
 * sidebar, they are a list beside it. Below 64rem "#/settings" is the list, and a section has its way back to it. An
 * address with no such section is replaced by what "#/settings" shows. Administration is listed for admins only; its
 * address tells anyone else so.
 * `section`: the address's part after "#/settings/". `params`: the address's query ("connection": the Connection whose
 * settings the Connections section goes to).
 */
export function SettingsPage({ section: asked, me, params }: { section: string | undefined; me: Me; params: URLSearchParams }) {
  const { t } = useTranslation();
  const wide = useWide();
  const roomy = useRoomy();
  const admin = me.user.role === 'admin';
  // The Plan section exists only where the server sells the Pro plan: without billing every feature is free (ADR 0087).
  // An older server omits `billing`; treat that as no billing.
  const plans = me.billing?.configured ?? false;
  const known = isSettingsSection(asked) ? asked : null;
  // A hidden section's address is no section at all: it goes where an unknown one goes.
  const hidden = (known === 'plan' && !plans);
  const unknown = (asked !== undefined && known === null) || hidden;
  const section = known !== null && !hidden ? known : null;
  const shown = section ?? (wide ? 'display' : null);
  const name = (s: SettingsSection) => t(`settings.section.${s}`);
  usePageTitle(shown ? name(shown) : t('settings.title'));
  useLayoutEffect(() => {
    if (unknown) location.replace(wide ? settingsHref('display') : '#/settings');
  }, [unknown, wide]);
  if (unknown) return null;

  const layout = !wide ? 'settings-rows' : roomy ? 'settings-list' : 'settings-tabs';
  const list = (
    <nav className={`settings-nav ${layout}`} aria-label={t('settings.title')}>
      <ul>
        {SETTINGS_SECTIONS.filter((s) => (s !== 'plan' || plans) && (s !== 'admin' || admin)).map((s) => (
          <li key={s}>
            <a href={settingsHref(s)} {...(s === shown && { 'aria-current': 'page' as const })}>
              {name(s)}{!wide && <Icon name="next" />}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  );
  if (!shown) return <><PageHeader title={t('settings.title')} /><Panel>{list}</Panel></>;
  const view = (
    <div className="settings-view">
      <PageHeader title={name(shown)} {...(!wide && { back: { href: '#/settings', label: t('settings.title') } })} />
      <SectionView section={shown} admin={admin} billing={me.billing} params={params} />
    </div>
  );
  if (!wide) return view;
  return <div className={roomy ? 'settings-beside' : 'settings-above'}>{list}{view}</div>;
}

function SectionView({ section, admin, billing, params }: {
  section: SettingsSection; admin: boolean; billing: Me['billing']; params: URLSearchParams;
}) {
  const { t } = useTranslation();
  switch (section) {
    case 'display': return <DisplaySettings />;
    case 'security': return <SecuritySettings />;
    case 'plan': return billing ? <PlanSettings billing={billing} /> : null;
    case 'connections': return <Connections focus={params.get('connection') ?? undefined} />;
    case 'ai-access': return <AiAccess />;
    case 'devices': return <Devices />;
    case 'report-problem': return <ReportProblemSettings />;
    case 'admin': return admin
      ? <Suspense fallback={<RowsSkeleton rows={3} />}><AdminSettings /></Suspense>
      : <Notice tone="danger">{t('errors.admins_only')}</Notice>;
  }
}
