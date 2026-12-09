import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { Fragment, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { allButDive, api, ApiError, diveProvidersQuery, diveQuery, keys, unwrap, type DiveView } from './api.ts';
import { announce } from './lib/announce.ts';
import {
  deleteChoice, deleteResultNotice, sharedDeleteChoice, updateDeletion, type CopiesSummary, type CopyAt, type DeleteOutcome,
} from './lib/deletion.ts';
import { useErrorText } from './lib/display.ts';
import { useJoinNames, useProviderOf, useProviderText, type ProviderRef } from './lib/providers.ts';
import { Button, Dialog, Notice, RowsSkeleton } from './ui/index.ts';

/** What the dialog says about one copy: delete it there too, or it stays there (in the Provider's words where it has them). */
function CopySentence({ provider: p, copy, how }: { provider: ProviderRef; copy: CopyAt; how: 'ask' | 'cannot' | 'itself' }) {
  const pt = useProviderText(p);
  const key = { ask: 'deleteAsk', cannot: 'deleteCannot', itself: 'deletesItself' } as const;
  return <p>{pt(key[how], { number: copy.remoteNumber ?? '' })}</p>;
}

/**
 * Deletes the Dive after saying what happens (ADR 0026): it leaves the logbook and can be restored. When it is at
 * Providers (ADR 0027), the same dialog asks whether to delete it there too. Afterwards the logbook shows it with
 * "Undo"; if deleting at a Provider fails, nothing is deleted and the dialog says why.
 */
export function DeleteDiveDialog({ dive: d, name, onClose }: { dive: Pick<DiveView, 'id' | 'version'>; name: string; onClose: () => void }) {
  const { t } = useTranslation();
  const errorText = useErrorText();
  const joinNames = useJoinNames();
  const queryClient = useQueryClient();
  const providerOf = useProviderOf();
  const statuses = useQuery(diveProvidersQuery(d.id));
  // Without the state at the Providers the server still knows: a copy then stays there, with the reminder.
  const choice = deleteChoice(statuses.data) ?? (statuses.error ? { ask: [], cannot: [], itself: [] } : undefined);
  const remove = useMutation({
    mutationFn: async (alsoThere: boolean) => unwrap(await api.DELETE('/api/dives/{id}', {
      params: { path: { id: d.id } }, body: { version: d.version, alsoAt: alsoThere ? choice!.ask.map((c) => c.provider) : [] },
    })),
    onSuccess: async (result) => {
      const numberAt = (id: string) => [...(choice?.ask ?? []), ...(choice?.cannot ?? [])].find((c) => c.provider === id)?.remoteNumber ?? null;
      updateDeletion({
        justDeleted: [{
          id: d.id, name, byThemselves: (choice?.itself ?? []).map((c) => providerOf(c.provider).name),
          copies: result.providers.map((r) => ({ provider: r.provider, name: providerOf(r.provider).name, copy: r.copy, remoteNumber: numberAt(r.provider) })),
        }],
      });
      location.hash = '#/';
      // Every list and count changes; the deleted Dive itself would only answer "not found" now.
      await queryClient.invalidateQueries(allButDive(d.id));
      queryClient.removeQueries({ queryKey: keys.dive(d.id) });
    },
  });
  const asking = (choice?.ask.length ?? 0) > 0;
  const only = choice && choice.cannot.length > 0 ? t('dive.deleteHereOnly') : t('dive.deleteConfirm');

  return (
    <Dialog title={t('dive.deleteTitle', { name })} isOpen onOpenChange={(open) => !open && !remove.isPending && onClose()}>
      <p>{t('dive.deleteBody')}</p>
      {choice?.ask.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="ask" />)}
      {choice?.cannot.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="cannot" />)}
      {choice?.itself.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="itself" />)}
      {!choice && <RowsSkeleton rows={2} />}
      {remove.error && (
        <Notice tone="danger">
          {errorText(remove.error)}{remove.error instanceof ApiError && ` ${t('dive.deleteNothingDeleted')}`}
        </Notice>
      )}
      {/* The button pressed is pending, the others wait (page rules); `variables` says which: there too or not. */}
      <div className="form-actions">
        {asking && (
          <Button variant="danger" icon="delete" isPending={remove.isPending && remove.variables} isDisabled={remove.isPending && !remove.variables} onPress={() => remove.mutate(true)}>
            {t('dive.deleteBoth', { name: joinNames(choice!.ask.map((c) => providerOf(c.provider).name)) })}
          </Button>
        )}
        {choice && (
          <Button variant={asking ? 'secondary' : 'danger'} icon="delete" isPending={remove.isPending && !remove.variables} isDisabled={remove.isPending && remove.variables} onPress={() => remove.mutate(false)}>
            {asking ? t('dive.deleteHereOnly') : only}
          </Button>
        )}
        {/* Closing while it deletes would hide the outcome; the button pressed shows it's busy. */}
        <Button isDisabled={remove.isPending} onPress={onClose}>{t('common.cancel')}</Button>
      </div>
    </Dialog>
  );
}

/** What happened to the copies at each Provider of the just-deleted Dives (FAH-563): deleted, kept or deleting itself. */
export function ProviderCopyLines({ summary }: { summary: CopiesSummary }) {
  const { t } = useTranslation();
  return (
    <>
      {summary.providers.map((p) => (
        <Fragment key={p.provider}>
          {p.deleted > 0 && <p>{t('deleted.copiesDeleted', { count: p.deleted, provider: p.name })}</p>}
          {p.kept > 0 && <p>{t('deleted.copiesKept', { count: p.kept, provider: p.name })}</p>}
          {p.itself > 0 && <p>{t('deleted.copiesItself', { count: p.itself, provider: p.name })}</p>}
        </Fragment>
      ))}
    </>
  );
}

export interface DeleteTarget {
  id: string;
  /** "Dive 9", or its time when it has no number. */
  name: string;
}

/**
 * Deletes several Dives (FAH-563): one shared question about their Provider copies, then the existing delete per Dive,
 * one after another, with progress. A failed Dive does not stop the others and is listed with its reason; the dialog
 * cannot be closed while it runs. Afterwards the logbook's notice offers one "Undo" for all deleted Dives.
 */
export function DeleteDivesDialog({ dives, onClose, onDeleted }: {
  dives: readonly DeleteTarget[];
  onClose: () => void;
  /** The Dives the server deleted: the logbook drops them from the selection. */
  onDeleted: (succeeded: readonly string[]) => void;
}) {
  const { t } = useTranslation();
  const errorText = useErrorText();
  const joinNames = useJoinNames();
  const providerOf = useProviderOf();
  const queryClient = useQueryClient();
  // The logbook rows carry neither: each Dive's current version and its state at the Providers, as the single dialog asks.
  const versions = useQueries({ queries: dives.map((d) => diveQuery(d.id)) });
  const statuses = useQueries({ queries: dives.map((d) => diveProvidersQuery(d.id)) });
  const prepared = dives.map((d, index) => {
    const status = statuses[index]!;
    // Without the state at the Providers the server still knows: a copy then stays there, with the reminder.
    const choice = status.data ? deleteChoice(status.data) : status.error ? { ask: [], cannot: [], itself: [] } : undefined;
    return { ...d, version: versions[index]!.data?.version, versionError: versions[index]!.error, choice };
  });
  const shared = sharedDeleteChoice(prepared.map((p) => p.choice));
  const loading = versions.some((q) => q.isPending) || statuses.some((q) => q.isPending);
  const ready = !loading && shared !== undefined;
  const asking = (shared?.ask.length ?? 0) > 0;
  const [running, setRunning] = useState(false);
  const [done, setDone] = useState(0);
  const [result, setResult] = useState<ReturnType<typeof deleteResultNotice>>();
  const numberAt = (choice: NonNullable<(typeof prepared)[number]['choice']>, provider: string) =>
    [...choice.ask, ...choice.cannot].find((c) => c.provider === provider)?.remoteNumber ?? null;

  const removeAll = async (alsoThere: boolean) => {
    if (running) return;
    setRunning(true);
    setDone(0);
    const outcomes: DeleteOutcome[] = [];
    // One after another, not in parallel: the progress is true and the Providers are not flooded.
    for (const [index, dive] of prepared.entries()) {
      setDone(index + 1);
      const choice = dive.choice ?? { ask: [], cannot: [], itself: [] };
      if (dive.version === undefined) {
        outcomes.push({ status: 'failed', id: dive.id, name: dive.name, error: dive.versionError ?? new Error('missing version') });
        continue;
      }
      try {
        const answer = unwrap(await api.DELETE('/api/dives/{id}', {
          params: { path: { id: dive.id } },
          body: { version: dive.version, alsoAt: alsoThere ? choice.ask.map((c) => c.provider) : [] },
        }));
        outcomes.push({
          status: 'deleted',
          dive: {
            id: dive.id, name: dive.name, byThemselves: choice.itself.map((c) => providerOf(c.provider).name),
            copies: answer.providers.map((r) => ({
              provider: r.provider, name: providerOf(r.provider).name, copy: r.copy, remoteNumber: numberAt(choice, r.provider),
            })),
          },
        });
      } catch (error) {
        outcomes.push({ status: 'failed', id: dive.id, name: dive.name, error });
      }
    }
    const notice = deleteResultNotice(outcomes);
    setResult(notice);
    setRunning(false);
    const succeeded = outcomes.flatMap((outcome) => (outcome.status === 'deleted' ? [outcome.dive] : []));
    if (succeeded.length > 0) {
      updateDeletion({ justDeleted: succeeded });
      // Every list and count changes; the deleted Dives themselves would only answer "not found" now.
      await queryClient.invalidateQueries(allButDive(...succeeded.map((d) => d.id)));
      for (const dive of succeeded) queryClient.removeQueries({ queryKey: keys.dive(dive.id) });
    }
    onDeleted(succeeded.map((d) => d.id));
    announce(notice.failed.length === 0
      ? t('deleted.resultAll', { count: notice.deleted })
      : t('deleted.resultSome', { deleted: notice.deleted, total: notice.total }));
  };

  return (
    <Dialog
      title={t('deleted.bulkTitle', { count: dives.length })} isOpen
      onOpenChange={(open) => { if (!open && !running) onClose(); }}
    >
      {running ? (
        <p role="status">{t('deleted.progress', { done, total: dives.length })}</p>
      ) : result ? (
        <>
          <p>{t(result.key, { count: result.deleted, deleted: result.deleted, total: result.total })}</p>
          <ProviderCopyLines summary={result} />
          {result.failed.length > 0 && (
            <Notice tone="danger">
              <p>{t('deleted.resultFailed', { count: result.failed.length })}</p>
              <ul className="plain-list">
                {result.failed.map((f) => <li key={f.id}>{t('deleted.resultFailedDive', { name: f.name, reason: errorText(f.error) })}</li>)}
              </ul>
            </Notice>
          )}
          <div className="form-actions">
            <Button onPress={onClose}>{t('common.close')}</Button>
          </div>
        </>
      ) : (
        <>
          <p>{t('deleted.bulkBody')}</p>
          {!ready && <RowsSkeleton rows={2} />}
          {shared?.providers.filter((p) => p.asked > 0).map((p) => (
            <p key={`ask-${p.provider}`}>{t('deleted.bulkAlsoAt', { count: p.asked, provider: providerOf(p.provider).name })}</p>
          ))}
          {shared?.providers.filter((p) => p.stays > 0).map((p) => (
            <p key={`stay-${p.provider}`}>{t('deleted.bulkStays', { count: p.stays, provider: providerOf(p.provider).name })}</p>
          ))}
          {shared?.providers.filter((p) => p.itself > 0).map((p) => (
            <p key={`itself-${p.provider}`}>{t('deleted.bulkItself', { count: p.itself, provider: providerOf(p.provider).name })}</p>
          ))}
          <div className="form-actions">
            {ready && asking && (
              <Button variant="danger" icon="delete" onPress={() => removeAll(true)}>
                {t('dive.deleteBoth', { name: joinNames(shared!.ask.map((id) => providerOf(id).name)) })}
              </Button>
            )}
            {ready && (
              <Button variant={asking ? 'secondary' : 'danger'} icon="delete" onPress={() => removeAll(false)}>
                {asking ? t('dive.deleteHereOnly') : t('deleted.bulkConfirm')}
              </Button>
            )}
            <Button onPress={onClose}>{t('common.cancel')}</Button>
          </div>
        </>
      )}
    </Dialog>
  );
}
