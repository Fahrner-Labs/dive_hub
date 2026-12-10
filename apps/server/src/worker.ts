import { run, type JobHelpers, type Runner } from 'graphile-worker';
import type pg from 'pg';
import type { FastifyBaseLogger } from 'fastify';
import { BACKUP_RUN_TASK, type BackupService } from './backups/backup-service.js';
import { backupTask } from './backups/backup-task.js';
import { EXPIRE_WAITING_IMPORTS_TASK, PROCESS_IMPORT_TASK, type ImportService } from './imports/import-service.js';
import { IMPORT_DIVE_SITES_TASK, type SiteImportService } from './sites/import/site-import-service.js';
import { PURGE_SITE_SOURCE_TASK, type SitePurgeService } from './sites/import/site-purge-service.js';
import { PUSH_RUN_STEP_TASK, type PushRunService } from './providers/push/push-run-service.js';
import { WAITING_PUSHES_TASK, waitingPushesKey } from './providers/waiting-push/waiting-push-queue.js';
import { AUTOMATION_TICK_TASK, type WaitingPushService } from './providers/waiting-push/waiting-push-service.js';
import { SCHEDULED_FETCH_TASK, type ScheduledFetch } from './providers/dive-import/scheduled-fetch.js';
import { CERTIFICATION_IMAGE_TASK, type CertificationService } from './certifications/certification-service.js';
import type { PurgeService } from './dives/purge-service.js';
import type { AiAccessService } from './mcp/access-service.js';
import type { AssessmentService } from './assessment/assessment-service.js';
import type { ClientDiagnosticsService } from './support/client-diagnostics-service.js';
import type { SyncService } from './sync/changes-service.js';
import { SEND_PUSH_TASK, type PushDispatcher } from './notifications/push-dispatcher.js';

// These two values stay kebab-case, unlike the snake_case of the others: queued jobs and the crontab's record carry them.

/** Assesses every Dive not yet assessed with the current rules (ADR 0036): after a first start with them, or a new engine version. */
const ASSESS_DIVES_TASK = 'assess-dives';

/** Drops AI access log entries older than 90 days (ADR 0035). */
const PURGE_AI_ACCESS_LOG_TASK = 'purge-ai-access-log';

/** Hard-deletes old deleted Dives that no longer track anything (ADR 0072). */
const PURGE_DELETED_DIVES_TASK = 'purge-deleted-dives';

/** Drops client-diagnostic rows older than 90 days (ADR 0080). */
const PURGE_CLIENT_DIAGNOSTICS_TASK = 'purge-client-diagnostics';

/** Drops change-feed entries older than 180 days (ADR 0083); a cursor that old answers 410 and resyncs. */
const PURGE_CHANGE_EVENTS_TASK = 'purge-change-events';

/** What the tasks log for the operator (the app's logger). */
export interface TaskLog {
  info(detail: object, message: string): void;
  warn(detail: object, message: string): void;
  error(detail: object, message: string): void;
}

/** The id a task's job carries; the payload comes from the job table, so a malformed one fails here, clearly. */
function idOf(payload: unknown, key: string): string {
  const id = (payload as Record<string, unknown> | null | undefined)?.[key];
  if (typeof id !== 'string' || id === '') throw new Error(`the job payload has no ${key}`);
  return id;
}

type WorkerTask = (payload: unknown, helpers: JobHelpers) => Promise<void>;

/**
 * What the job's stored `last_error` says. Graphile Worker keeps just the message, and a query error keeps the
 * database's own words in its cause (Drizzle's message names the query and its parameters only).
 */
export function failureMessage(error: unknown): string {
  const message = error instanceof Error ? error.message : String(error);
  const cause = error instanceof Error && error.cause instanceof Error ? error.cause.message : '';
  return cause !== '' && !message.includes(cause) ? `${message}\nCaused by: ${cause}` : message;
}

/** Wraps every task so a failure carries its cause into the stored error the operator reads a stuck job through. */
export function withFailureCause(tasks: Record<string, WorkerTask>): Record<string, WorkerTask> {
  return Object.fromEntries(Object.entries(tasks).map(([name, task]) => [name, async (payload: unknown, helpers: JobHelpers) => {
    try {
      await task(payload, helpers);
    } catch (error) {
      throw new Error(failureMessage(error), { cause: error });
    }
  }]));
}

/**
 * One Connection's scheduled fetch: an unattended Import, which PROCESS_IMPORT_TASK then runs. Every fetch is Dive Hub's
 * work, by interval or on opening, so a job left with the old `userInitiated` field is treated the same (F3).
 */
export const scheduledFetchTask = (scheduledFetch: Pick<ScheduledFetch, 'fetch'>) => async (payload: unknown) => {
  await scheduledFetch.fetch(idOf(payload, 'connectionId'));
};

/**
 * The Import's task: processes it, logs its files that failed, then hands its new Dives to the queue of Waiting pushes
 * (imports/ can't reach it). A failure there is logged, not thrown: the Import is done, and running it again changes
 * nothing; the operator sees which Import's new Dives weren't queued.
 */
export function processImportTask(
  imports: Pick<ImportService, 'processImport'>, waitingPushes: Pick<WaitingPushService, 'afterImport'>,
  scheduledFetch: Pick<ScheduledFetch, 'finished'>, log: TaskLog,
) {
  return async (payload: unknown) => {
    const importId = idOf(payload, 'importId');
    log.info({ importId }, 'processing import');
    const outcome = await imports.processImport(importId);
    // The detail Users don't see (they get the reason code): here for the operator.
    for (const o of outcome) if (o.result === 'failed') log.warn({ importId, file: o.fileName, reason: o.reason, detail: o.message }, 'import file failed');
    // A scheduled fetch's Import becomes its Connection's summary; a fault there loses only the summary's update.
    try {
      await scheduledFetch.finished(importId);
    } catch (error) {
      log.error({ err: error, importId }, "an Import's fetch could not be kept as the Connection's last");
    }
    if (outcome.length === 0) return;
    try {
      await waitingPushes.afterImport(importId);
    } catch (error) {
      log.error({ err: error, importId }, "an Import's new Dives could not be queued for sending");
    }
  };
}

export interface WorkerDeps {
  backups: BackupService;
  imports: ImportService;
  siteImports: SiteImportService;
  sitePurges: SitePurgeService;
  aiAccesses: AiAccessService;
  assessments: AssessmentService;
  pushRuns: PushRunService;
  waitingPushes: WaitingPushService;
  scheduledFetch: ScheduledFetch;
  certifications: CertificationService;
  purges: PurgeService;
  clientDiagnostics: ClientDiagnosticsService;
  sync: SyncService;
  push: PushDispatcher;
  log: FastifyBaseLogger;
}

export async function startWorker(pool: pg.Pool, deps: WorkerDeps): Promise<Runner> {
  const { backups, imports, siteImports, sitePurges, aiAccesses, assessments, pushRuns, waitingPushes, scheduledFetch, certifications, purges, clientDiagnostics, sync, push, log } = deps;
  // A backup still "running" now was cut off when the worker last stopped; its passphrase is gone with the process.
  await backups.reconcileOrphans();
  // An import still "running" now was cut off when the worker last stopped.
  await siteImports.failInterrupted();
  // A Source purge still "running" now was cut off when the worker last stopped.
  await sitePurges.failInterrupted();
  // A run that was going when the worker stopped goes on: its next step is queued again (ADR 0047).
  await pushRuns.requeueActive();
  const runner = await run({
    pgPool: pool,
    concurrency: 2,
    noHandleSignals: true,
    // Every night at 03:17, 03:37, 03:57 and 04:07 (UTC), the waiting Imports every hour, and automation every minute (ADR 0056).
    crontab: `17 3 * * * ${PURGE_AI_ACCESS_LOG_TASK}\n37 3 * * * ${PURGE_DELETED_DIVES_TASK}\n57 3 * * * ${PURGE_CLIENT_DIAGNOSTICS_TASK}\n7 4 * * * ${PURGE_CHANGE_EVENTS_TASK}\n47 * * * * ${EXPIRE_WAITING_IMPORTS_TASK}\n* * * * * ${AUTOMATION_TICK_TASK}`,
    taskList: withFailureCause({
      [BACKUP_RUN_TASK]: backupTask(backups, log),
      [PROCESS_IMPORT_TASK]: processImportTask(imports, waitingPushes, scheduledFetch, log),
      [IMPORT_DIVE_SITES_TASK]: async (payload) => {
        const siteImportId = idOf(payload, 'siteImportId');
        log.info({ siteImportId }, 'importing dive sites');
        await siteImports.run(siteImportId);
        log.info({ siteImportId }, 'dive site import finished');
      },
      [PURGE_SITE_SOURCE_TASK]: async (payload) => {
        const sitePurgeId = idOf(payload, 'sitePurgeId');
        log.info({ sitePurgeId }, 'purging a site source');
        await sitePurges.run(sitePurgeId);
        log.info({ sitePurgeId }, 'site source purge finished');
      },
      // One Dive of a Push run; the next step is queued after the Provider's pause, so no job sleeps (ADR 0047).
      [PUSH_RUN_STEP_TASK]: async (payload, helpers) => {
        const runId = idOf(payload, 'runId');
        const next = await pushRuns.step(runId);
        if (next) await helpers.addJob(PUSH_RUN_STEP_TASK, { runId }, { runAt: new Date(Date.now() + next.afterMs), jobKey: `push-run:${runId}`, maxAttempts: 1 });
      },
      // One due Waiting push of a Connection (ADR 0056): again after the Provider's pause while more are due; else the
      // step has scheduled the job for the next due entry itself.
      [WAITING_PUSHES_TASK]: async (payload, helpers) => {
        const connectionId = idOf(payload, 'connectionId');
        const next = await waitingPushes.step(connectionId);
        if (next) {
          await helpers.addJob(WAITING_PUSHES_TASK, { connectionId }, {
            runAt: new Date(Date.now() + next.afterMs), jobKey: waitingPushesKey(connectionId), queueName: waitingPushesKey(connectionId), maxAttempts: 1,
          });
        }
      },
      // Wakes Waiting pushes, queues the scheduled fetches that are due, and a backup whose interval passed (ADR 0056).
      [AUTOMATION_TICK_TASK]: async () => {
        await waitingPushes.tick();
        await scheduledFetch.tick();
        await backups.tick();
      },
      // One Connection's scheduled fetch: an unattended Import, which PROCESS_IMPORT_TASK then runs.
      [SCHEDULED_FETCH_TASK]: scheduledFetchTask(scheduledFetch),
      // One card's picture (ADR 0050); three attempts, the last one ends as `failed`.
      [CERTIFICATION_IMAGE_TASK]: async (payload, helpers) => {
        const certificationId = idOf(payload, 'certificationId');
        const final = helpers.job.attempts >= helpers.job.max_attempts;
        const outcome = await certifications.fetchImage(certificationId, { final });
        if (outcome === 'failed') log.warn({ certificationId }, 'a certification card picture could not be fetched');
      },
      [EXPIRE_WAITING_IMPORTS_TASK]: async () => {
        const ended = await imports.expireWaiting();
        if (ended > 0) log.info({ ended }, 'ended Imports nobody answered, and removed their uploads');
      },
      [PURGE_AI_ACCESS_LOG_TASK]: async () => {
        const purged = await aiAccesses.purgeLog();
        if (purged > 0) log.info({ purged }, 'purged old AI access log entries');
      },
      [PURGE_DELETED_DIVES_TASK]: async () => {
        const purged = await purges.purge();
        if (purged > 0) log.info({ purged }, 'purged deleted Dives');
      },
      [PURGE_CLIENT_DIAGNOSTICS_TASK]: async () => {
        const purged = await clientDiagnostics.purge();
        if (purged > 0) log.info({ purged }, 'purged old client diagnostics');
      },
      [PURGE_CHANGE_EVENTS_TASK]: async () => {
        const purged = await sync.purge();
        if (purged > 0) log.info({ purged }, 'purged old change feed entries');
      },
      // One Dive hint to every device of one User (ADR 0085). Graphile retries with backoff; polling is the safety net.
      [SEND_PUSH_TASK]: async (payload) => {
        await push.send(payload);
      },
      [ASSESS_DIVES_TASK]: async () => {
        const divers = await assessments.refreshAll();
        log.info({ divers }, 'dive assessments are up to date');
      },
    }),
  });
  // Once per start; the job key keeps it to one queued job however many workers start.
  await runner.addJob(ASSESS_DIVES_TASK, {}, { jobKey: ASSESS_DIVES_TASK });
  return runner;
}
