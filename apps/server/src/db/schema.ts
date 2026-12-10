// Database schema for the first slice: Garmin FIT import → Dive with Recording and samples.
// Terms follow docs/glossary.md; structure follows docs/spec/data-model.md.
// Users, sessions and credentials are Better Auth's tables in ./auth-schema.ts (ADR 0011).
import { sql } from 'drizzle-orm';
import {
  bigint,
  bigserial,
  boolean,
  check,
  customType,
  date,
  doublePrecision,
  type AnyPgColumn,
  index,
  integer,
  jsonb,
  numeric,
  pgEnum,
  pgTable,
  primaryKey,
  real,
  text,
  timestamp,
  uniqueIndex,
  uuid,
} from 'drizzle-orm/pg-core';
import {
  EQUIPMENT_CATEGORIES, EQUIPMENT_STATUSES, EQUIPMENT_USES, PUSH_PLATFORMS,
  WATER_TYPES, type DecoModel, type DiveMode, type GasCircuit, type ImportSource, type SiteWaterType, type WaterType,
} from '../vocabulary.js';
import { session, user } from './auth-schema.js';
import type { ImportArea, ImportedValues, SiteImportCounts, SitePurgeProgress, SitePurgeResult, StoredConflictField } from './import-types.js';

export * from './auth-schema.js';

const id = () => uuid('id').primaryKey().default(sql`uuidv7()`);
const createdAt = () => timestamp('created_at', { withTimezone: true }).notNull().defaultNow();
const updatedAt = () => timestamp('updated_at', { withTimezone: true }).notNull().defaultNow();
const deletedAt = () => timestamp('deleted_at', { withTimezone: true });

/**
 * A transaction ID as `pg_current_xact_id()` writes it (ADR 0083). Not a `bigint`: `xid8` is the type that compares
 * with `pg_snapshot_xmin(pg_current_snapshot())`, which is what keeps the change feed from skipping in-flight writes.
 */
const xid8 = customType<{ data: string; driverData: string }>({
  dataType: () => 'xid8',
});

/**
 * A person who dives (ADR 0016, 0028). Every User sees every Diver by name; one without managing Users is external
 * (a buddy), shared like a Dive site: anyone renames it, `created_by` or an admin deletes it while no Dive lists it.
 */
export const diver = pgTable('diver', {
  id: id(),
  name: text('name').notNull(),
  /**
   * What the person's SSI buddy code says about them besides the account (ADR 0043): first and last name as SSI spells
   * them, the e-mail, and the leader number of a professional. Personal data that every User sees, inside the code.
   * Each is one line without a semicolon, so it can stand in the code's text (the check writes the semicolon as \x3B:
   * drizzle-kit cuts a generated statement at a literal one).
   */
  firstName: text('first_name'),
  lastName: text('last_name'),
  email: text('email'),
  leaderNumber: text('leader_number'),
  /** The dives made before the first one in this logbook (ADR 0048): the first Dive here gets the next number. */
  divesBefore: integer('dives_before').notNull().default(0),
  /** Whether apnea sessions count in the Dive numbers (ADR 0048). */
  apneaCounts: boolean('apnea_counts').notNull().default(true),
  createdBy: uuid('created_by').references(() => user.id, { onDelete: 'set null' }),
  /**
   * Set when this external Diver was merged into another (ADR 0028, amended): claimed by its person's User through their
   * account at a Provider, or merged by an admin. It is deleted then, and kept for the history.
   */
  mergedInto: uuid('merged_into').references((): AnyPgColumn => diver.id),
  /** Increases with every change; clients name the version they started from (ADR 0083, optimistic locking). */
  version: integer('version').notNull().default(1),
  createdAt: createdAt(),
  updatedAt: updatedAt(),
  deletedAt: deletedAt(),
}, (t) => [
  check('diver_dives_before_ck', sql`${t.divesBefore} between 0 and 100000`),
  check('diver_code_parts_ck', sql`${t.firstName} ~ '^[^\\x3B\\r\\n]{1,100}$' and ${t.lastName} ~ '^[^\\x3B\\r\\n]{1,100}$' and ${t.email} ~ '^[^\\x3B\\s]{3,254}$' and ${t.leaderNumber} ~ '^[^\\x3B\\s]{1,20}$'`),
]);

/** Which User manages which Diver; `isOwn` marks the User's own Diver. */
export const diverManagement = pgTable(
  'diver_management',
  {
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    isOwn: boolean('is_own').notNull().default(false),
    createdAt: createdAt(),
  },
  (t) => [
    primaryKey({ columns: [t.userId, t.diverId] }),
    uniqueIndex('diver_management_own_uq').on(t.userId).where(sql`${t.isOwn}`),
  ],
);

export const userRole = pgEnum('user_role', ['user', 'admin']);

/**
 * An admin's offer to a person to become a User: a single-use, expiring link bound to an e-mail.
 * Only the SHA-256 of the token is stored; the link is shown once, when it is created.
 */
export const invitation = pgTable(
  'invitation',
  {
    id: id(),
    tokenSha256: text('token_sha256').notNull(),
    email: text('email').notNull(),
    role: userRole('role').notNull().default('user'),
    createdBy: uuid('created_by').notNull().references(() => user.id, { onDelete: 'cascade' }),
    createdAt: createdAt(),
    expiresAt: timestamp('expires_at', { withTimezone: true }).notNull(),
    acceptedAt: timestamp('accepted_at', { withTimezone: true }),
    acceptedBy: uuid('accepted_by').references(() => user.id, { onDelete: 'set null' }),
    revokedAt: timestamp('revoked_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('invitation_token_uq').on(t.tokenSha256),
    index('invitation_created_by_idx').on(t.createdBy),
  ],
);

/**
 * An admin-issued, single-use link with which a User sets a new password (ADR 0013).
 * Only the SHA-256 of the token is stored; the link is shown once, when it is created.
 */
export const passwordReset = pgTable(
  'password_reset',
  {
    id: id(),
    tokenSha256: text('token_sha256').notNull(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    createdBy: uuid('created_by').notNull().references(() => user.id, { onDelete: 'cascade' }),
    createdAt: createdAt(),
    expiresAt: timestamp('expires_at', { withTimezone: true }).notNull(),
    usedAt: timestamp('used_at', { withTimezone: true }),
    revokedAt: timestamp('revoked_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('password_reset_token_uq').on(t.tokenSha256),
    index('password_reset_user_idx').on(t.userId),
    index('password_reset_created_by_idx').on(t.createdBy),
  ],
);

export const unitSystem = pgEnum('unit_system', ['metric', 'imperial']);

/** The terms a self-registered User accepts (hosted plan §6.2): the Terms of Service and the Privacy Policy. */
export const consentKind = pgEnum('consent_kind', ['terms', 'privacy']);

/**
 * What a User accepted and when (hosted plan §6.2): provable consent for GDPR, one row per kind and version. The
 * server records the versions in force at signup; a later version accepted by the same User is another row.
 */
export const userConsent = pgTable(
  'user_consent',
  {
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    kind: consentKind('kind').notNull(),
    version: text('version').notNull(),
    acceptedAt: timestamp('accepted_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    primaryKey({ columns: [t.userId, t.kind, t.version] }),
    check('user_consent_version_ck', sql`length(${t.version}) between 1 and 100`),
  ],
);

/** A User's display settings (ADR 0014). Null means: follow the browser. */
export const userPreference = pgTable('user_preference', {
  userId: uuid('user_id').primaryKey().references(() => user.id, { onDelete: 'cascade' }),
  /** BCP 47 language tag such as "de" or "en-GB". */
  language: text('language'),
  units: unitSystem('units'),
  updatedAt: updatedAt(),
});

/**
 * A User's paid plan (hosted-DiveHub plan §4.2, ADR 0087): one row per User, written by the billing webhook. No row
 * means the free plan. `plan` is 'free' or 'pro'; `status` is 'none', 'active', 'past_due' or 'canceled'. Paid features
 * are `pro` and active/past due, or canceled until `current_period_end` (see entitlement/entitlement.ts). The customer
 * and subscription columns are provider-neutral so a future processor swap does not rename them. No column here
 * anticipates hubs: Phase-2 hub billing gets its own table.
 */
export const userEntitlement = pgTable(
  'user_entitlement',
  {
    userId: uuid('user_id').primaryKey().references(() => user.id, { onDelete: 'cascade' }),
    plan: text('plan').notNull(),
    status: text('status').notNull(),
    billingCustomerId: text('billing_customer_id'),
    billingSubscriptionId: text('billing_subscription_id'),
    currentPeriodEnd: timestamp('current_period_end', { withTimezone: true }),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('user_entitlement_billing_customer_uq').on(t.billingCustomerId),
    uniqueIndex('user_entitlement_billing_subscription_uq').on(t.billingSubscriptionId),
  ],
);

export const pushPlatform = pgEnum('push_platform', [...PUSH_PLATFORMS]);

/**
 * A client's registration for background push (ADR 0085): one row per push token, scoped to the User and the session
 * that registered it. Ending the session (sign-out, "sign out everywhere", a password change) deletes it by cascade,
 * so a signed-out device gets no more hints. Named `push_device` because "Device" already means the dive computer.
 */
export const pushDevice = pgTable(
  'push_device',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    sessionId: uuid('session_id').notNull().references(() => session.id, { onDelete: 'cascade' }),
    platform: pushPlatform('platform').notNull(),
    pushToken: text('push_token').notNull(),
    createdAt: createdAt(),
    lastSeenAt: timestamp('last_seen_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    uniqueIndex('push_device_token_uq').on(t.pushToken),
    index('push_device_user_idx').on(t.userId),
    index('push_device_session_idx').on(t.sessionId),
  ],
);

export const equipmentCategory = pgEnum('equipment_category', [...EQUIPMENT_CATEGORIES]);
export const equipmentStatus = pgEnum('equipment_status', [...EQUIPMENT_STATUSES]);
export const equipmentUseKind = pgEnum('equipment_use_kind', [...EQUIPMENT_USES]);

/**
 * A piece of a Diver's gear (ADR 0034): category, name, maker, model, serial, purchase and status. `on_every_dive`
 * items count every Dive of their Diver between `in_use_from` and `in_use_until` except the ones they were taken off;
 * other items count the Dives they were put on. A used item is retired, lost or sold, never deleted.
 */
export const equipmentItem = pgTable(
  'equipment_item',
  {
    id: id(),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    category: equipmentCategory('category').notNull(),
    name: text('name').notNull(),
    maker: text('maker'),
    model: text('model'),
    serial: text('serial'),
    purchaseDate: date('purchase_date', { mode: 'string' }),
    notes: text('notes'),
    status: equipmentStatus('status').notNull().default('in_use'),
    onEveryDive: boolean('on_every_dive').notNull().default(false),
    inUseFrom: date('in_use_from', { mode: 'string' }).notNull(),
    inUseUntil: date('in_use_until', { mode: 'string' }),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [
    index('equipment_item_diver_idx').on(t.diverId),
    check('equipment_item_window_ck', sql`${t.inUseUntil} is null or ${t.inUseUntil} >= ${t.inUseFrom}`),
  ],
);

/**
 * The exceptions to an item's mode on a Dive (ADR 0034): an every-Dive item taken off (rented gear on a holiday), or
 * another item put on. One row per Dive and item; deleted Dives count nowhere.
 */
export const equipmentUse = pgTable(
  'equipment_use',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    itemId: uuid('item_id').notNull().references(() => equipmentItem.id),
    use: equipmentUseKind('use').notNull(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.itemId] }), index('equipment_use_item_idx').on(t.itemId)],
);

/** A rule for one kind of service on an item (ADR 0034), due at whichever of months, dives or hours comes first. */
export const serviceSchedule = pgTable(
  'service_schedule',
  {
    id: id(),
    itemId: uuid('item_id').notNull().references(() => equipmentItem.id),
    name: text('name').notNull(),
    intervalMonths: integer('interval_months'),
    intervalDives: integer('interval_dives'),
    intervalHours: real('interval_hours'),
    startDate: date('start_date', { mode: 'string' }).notNull(),
    active: boolean('active').notNull().default(true),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    index('service_schedule_item_idx').on(t.itemId),
    check(
      'service_schedule_interval_ck',
      sql`(${t.intervalMonths} is not null or ${t.intervalDives} is not null or ${t.intervalHours} is not null)
        and coalesce(${t.intervalMonths}, 1) > 0 and coalesce(${t.intervalDives}, 1) > 0 and coalesce(${t.intervalHours}, 1) > 0`,
    ),
  ],
);

/** A service done to an item (ADR 0034): a fact; a schedule deleted later keeps its records. */
export const serviceRecord = pgTable(
  'service_record',
  {
    id: id(),
    itemId: uuid('item_id').notNull().references(() => equipmentItem.id),
    date: date('date', { mode: 'string' }).notNull(),
    byWhom: text('by_whom'),
    notes: text('notes'),
    costAmount: numeric('cost_amount', { precision: 12, scale: 2 }),
    costCurrency: text('cost_currency'),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    index('service_record_item_idx').on(t.itemId),
    check(
      'service_record_cost_ck',
      sql`(${t.costAmount} is null) = (${t.costCurrency} is null) and (${t.costAmount} is null or ${t.costAmount} >= 0) and (${t.costCurrency} is null or ${t.costCurrency} ~ '^[A-Z]{3}$')`,
    ),
  ],
);

/** Which service schedules a record resets (ADR 0034); a deleted schedule takes its join rows, not the record. */
export const serviceRecordSchedule = pgTable(
  'service_record_schedule',
  {
    recordId: uuid('record_id').notNull().references(() => serviceRecord.id, { onDelete: 'cascade' }),
    scheduleId: uuid('schedule_id').notNull().references(() => serviceSchedule.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.recordId, t.scheduleId] }), index('service_record_schedule_schedule_idx').on(t.scheduleId)],
);

export const device = pgTable(
  'device',
  {
    id: id(),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    manufacturer: text('manufacturer').notNull(),
    product: text('product'),
    serialNumber: text('serial_number').notNull(),
    firmware: text('firmware'),
    /** The Equipment item this Device is (ADR 0034): its Dives count through the Device's Recordings. */
    equipmentItemId: uuid('equipment_item_id').notNull().references(() => equipmentItem.id),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [
    uniqueIndex('device_serial_uq')
      .on(t.manufacturer, t.serialNumber)
      .where(sql`${t.deletedAt} is null`),
    index('device_diver_idx').on(t.diverId),
  ],
);

/** A file exactly as received from a Source. Belongs to one User; never shared between Users. */
export const original = pgTable(
  'original',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id),
    sha256: text('sha256').notNull(),
    mediaType: text('media_type').notNull(),
    sizeBytes: bigint('size_bytes', { mode: 'number' }).notNull(),
    fileName: text('file_name'),
    storageKey: text('storage_key').notNull(),
    receivedAt: createdAt(),
  },
  (t) => [uniqueIndex('original_user_sha_uq').on(t.userId, t.sha256)],
);

/**
 * `awaiting_choice`: the upload is analysed and holds several kinds of dive; nothing is written until the User says which
 * to import. `cancelled`: the User, or seven days without an answer, ended that wait (ADR 0044).
 */
export const importStatus = pgEnum('import_status', ['pending', 'processing', 'done', 'failed', 'awaiting_choice', 'cancelled']);

/** The kinds of dive a User chooses between when an upload holds several (ADR 0044): everything with a gas, and apnea sessions. */
export const DIVE_KINDS = ['scuba', 'apnea'] as const;
export type DiveKind = (typeof DIVE_KINDS)[number];
/** What an upload was found to hold: dives per kind, and the files that are no dive (they are not kept). */
export type ImportFound = Record<DiveKind, number> & { otherFiles: number };

/**
 * Where a start time's UTC offset came from (ADR 0030): the device recorded it, the time zone at the dive's position, the
 * Diver's Dives nearby, or nothing (`unknown`: the wall-clock time is kept as if it were UTC, the offset is null, and
 * matching compares local times). `device` with a null offset is a true instant whose local offset isn't known.
 */
export const UTC_OFFSET_SOURCES = ['device', 'position', 'nearby', 'unknown'] as const;
export type UtcOffsetSource = (typeof UTC_OFFSET_SOURCES)[number];
export const utcOffsetSource = pgEnum('utc_offset_source', [...UTC_OFFSET_SOURCES]);

/** Why a file was skipped, failed or needs a decision; clients translate it (ADR 0014). */
export const OUTCOME_REASONS = [
  // `no_fit_file` is what `no_dive_file` was called before other formats were read (ADR 0037); old Imports keep it.
  'no_dive_file', 'no_fit_file', 'not_a_dive', 'not_your_diver', 'overlaps_several_dives', 'max_depth_differs', 'file_failed',
  // The Recording is probably no dive (under 2 minutes, above 3 m) and a Dive is in reach: never attached by itself (ADR 0030).
  'probably_no_dive',
  // The Recording is on a Dive the User deleted: it isn't created again (ADR 0026).
  'deleted_earlier',
  // The same dive is here from a file that holds more (Suunto's JSON beside its FIT, ADR 0037).
  'fuller_copy_here',
  // A Provider's dive (ADR 0030): sent by Dive Hub (already ours); a logbook entry matching no Dive while the import only
  // adds; several Dives and no decision that still fits; left out by the User; in an unattended fetch, a dive of a
  // computer the User hasn't chosen for yet.
  'sent_by_dive_hub', 'no_match', 'ambiguous', 'left_out', 'no_computer_choice',
  // A Provider's dive that comes as a file (ADR 0062): its Recording is here already (a fetch never replaces one);
  // entered by hand at the Provider, so no file is behind it; the Provider didn't answer its download (tried again next time).
  'already_here', 'entered_by_hand', 'unavailable',
  // A dive of a kind the Connection doesn't fetch (its `fetchKinds`): skipped, and not downloaded where the dive is a file.
  'kind_not_chosen',
] as const;
export type OutcomeReason = (typeof OUTCOME_REASONS)[number];

/**
 * Why a whole Import failed; anything unexpected is 'processing_failed', with what went wrong in `errorDetail`.
 * `choice_expired`: it waited seven days for the User's choice and its upload was removed (ADR 0044).
 */
export const IMPORT_ERROR_CODES = ['unsupported_file', 'processing_failed', 'choice_expired'] as const;
export type ImportErrorCode = (typeof IMPORT_ERROR_CODES)[number];
export const importErrorCode = pgEnum('import_error_code', [...IMPORT_ERROR_CODES]);

export type ImportOutcome = {
  fileName: string;
  /** `linked`: a Provider's logbook entry tied to a Dive here and filled where it was empty (ADR 0030). */
  result: 'created' | 'attached' | 'linked' | 'updated' | 'unchanged' | 'duplicate-candidate' | 'skipped' | 'failed';
  diveId?: string;
  recordingId?: string;
  reason?: OutcomeReason;
  /** Technical detail in English (e.g. a parser error), shown next to the translated reason. */
  message?: string;
  /** A Provider's dive: its ID and number there (ADR 0030). */
  remoteId?: string;
  remoteNumber?: number;
}[];

/** How a Provider's dives from one dive computer are used (ADR 0030). */
export type ComputerChoice = 'recordings' | 'entries';
/** What an import from a Provider may do (ADR 0030): nothing, only link and fill Dives here, or also create Dives. */
export const DIVE_IMPORT_MODES = ['off', 'add', 'create'] as const;
export type DiveImportMode = (typeof DIVE_IMPORT_MODES)[number];
/** Matching windows for a Provider's logbook entries, in minutes (ADR 0030). */
export const MATCHING_WINDOWS = [5, 15, 30, 60] as const;

/**
 * What an Import from a Provider keeps besides its Originals (ADR 0030): the context of the Provider's records (whose
 * account each person entry is, each site's name and position; no names of people), the choice per computer and per
 * ambiguous logbook entry, and the settings it ran with.
 */
export interface ProviderImportPlan {
  context: {
    people: Record<string, string>;
    /** Country: ISO 3166-1 alpha-2 when the Provider gives one we know. */
    sites: Record<string, {
      name: string; latitude: number | null; longitude: number | null; country: string | null;
      /** Missing on Imports made before it was kept. */
      waterType?: SiteWaterType | null;
    }>;
  };
  computers: Record<string, ComputerChoice>;
  /** Per remote dive ID: a Dive's ID, `new`, or `leave_out`. */
  decisions: Record<string, string>;
  /** Per `remoteId:field` changed in both places: whose value the Dive keeps (`hub` when missing). */
  conflicts?: Record<string, 'hub' | 'provider'>;
  mode: DiveImportMode;
  windowMinutes: number;
  /** The kinds of dive the Connection fetched with; missing on Imports made before it was kept (then both). */
  fetchKinds?: DiveKind[];
  /** The Connection's Diver: an import still runs after the Connection is gone. */
  diverId: string;
  /** A scheduled or on-opening fetch: it takes what is safe by itself and leaves the rest for the User. */
  unattended?: boolean;
  /**
   * A Provider whose dives come as files (ADR 0062): the remote dives whose files the worker downloads, oldest first,
   * and the outcome of the others (linked already, deleted here, entered by hand), decided when it started.
   */
  files?: string[];
  ended?: ImportOutcome;
}

/** One ingestion of what a User delivered at once. */
export const importJob = pgTable(
  'import',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id),
    status: importStatus('status').notNull().default('pending'),
    /** Uploaded file (single FIT or archive) awaiting processing; removed once processed. A Provider's import: its name. */
    uploadName: text('upload_name').notNull(),
    /** Null for an import from a Provider, whose Originals are stored when it starts (ADR 0030). */
    uploadSha256: text('upload_sha256'),
    uploadStorageKey: text('upload_storage_key'),
    /** An import of a Provider's dives (ADR 0030): which Provider, through which Connection, and what it was told. */
    provider: text('provider'),
    connectionId: uuid('connection_id').references((): AnyPgColumn => connection.id, { onDelete: 'set null' }),
    plan: jsonb('plan').$type<ProviderImportPlan>(),
    /** An upload, once analysed (ADR 0044): what it holds. */
    found: jsonb('found').$type<ImportFound>(),
    /** The kinds of dive the User chose to import; null while nobody was asked (then all of them). */
    kinds: jsonb('kinds').$type<DiveKind[]>(),
    outcome: jsonb('outcome').$type<ImportOutcome>().notNull().default([]),
    errorCode: importErrorCode('error_code'),
    /** What went wrong, in English for the server log and the operator; never sent to clients (client contract §6). */
    errorDetail: text('error_detail'),
    createdAt: createdAt(),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [index('import_user_idx').on(t.userId, t.createdAt)],
);

/** Which Originals an Import delivered (an Original can be delivered again by a later Import). */
export const importOriginal = pgTable(
  'import_original',
  {
    importId: uuid('import_id').notNull().references(() => importJob.id),
    originalId: uuid('original_id').notNull().references(() => original.id),
  },
  (t) => [primaryKey({ columns: [t.importId, t.originalId] })],
);

export const waterType = pgEnum('water_type', [...WATER_TYPES]);

/**
 * A place where dives happen, shared by every User of the instance (ADR 0020). Any User edits it
 * (with `version` for optimistic locking, and Revisions); its creator or an admin deletes it while
 * no Dive is there. Position in WGS84 degrees, both or neither.
 */
export const diveSite = pgTable(
  'dive_site',
  {
    id: id(),
    name: text('name').notNull(),
    latitude: doublePrecision('latitude'),
    longitude: doublePrecision('longitude'),
    /** ISO 3166-1 alpha-2, e.g. "EG"; clients show the name in their language. */
    country: text('country'),
    /** Free text, e.g. "Red Sea" or "Attersee". */
    waterBody: text('water_body'),
    description: text('description'),
    /** Deepest point divers reach here, in metres (ADR 0021). */
    maxDepthM: doublePrecision('max_depth_m'),
    /**
     * Fresh, salt or brackish (ADR 0025): the water type of every Dive here. The device-only words of the enum
     * (en13319, custom) are the computer's setting, kept in the Recording's summary, never here.
     */
    waterType: waterType('water_type').$type<SiteWaterType>(),
    createdBy: uuid('created_by').references(() => user.id, { onDelete: 'set null' }),
    /** Set when this site was merged into another (merging comes later). */
    mergedInto: uuid('merged_into').references((): AnyPgColumn => diveSite.id),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [
    index('dive_site_position_idx').on(t.latitude, t.longitude),
    check('dive_site_position_ck', sql`(${t.latitude} is null) = (${t.longitude} is null) and ${t.latitude} between -90 and 90 and ${t.longitude} between -180 and 180`),
    check('dive_site_max_depth_ck', sql`${t.maxDepthM} > 0 and ${t.maxDepthM} <= 400`),
    check('dive_site_water_type_ck', sql`${t.waterType} in ('fresh', 'salt', 'brackish')`),
  ],
);

export const siteSource = pgEnum('site_source', ['osm', 'wikidata', 'ssi']);

/**
 * A Dive site's identifier at a Source (ADR 0021, 0057): unique per Source (a Source has one ID space). `accountId`
 * empty: public, every User and every send may use it, at most one per Source and site. `accountId` set: private to
 * that `diver_external_id` (one account at the Source), at most one per Source, site and account; only sends for that
 * Diver use it and only Users who manage the Diver see it. The row's Source equals the account's (checked in code).
 * `providesData`: the site was created or filled from this Source; `imported` holds what the Source
 * delivered last, the base of the next import's 3-way merge. Otherwise it is a reference only; on a
 * hand-made site an import still keeps the Source's values in `imported`, offered on the site page (ADR 0025).
 */
export const diveSiteExternalId = pgTable(
  'dive_site_external_id',
  {
    id: id(),
    siteId: uuid('site_id').notNull().references(() => diveSite.id),
    source: siteSource('source').notNull(),
    externalId: text('external_id').notNull(),
    accountId: uuid('account_id').references((): AnyPgColumn => diverExternalId.id, { onDelete: 'cascade' }),
    providesData: boolean('provides_data').notNull().default(false),
    imported: jsonb('imported').$type<ImportedValues>(),
    /** The Site import that last delivered it; null when a User entered it. */
    siteImportId: uuid('site_import_id').references((): AnyPgColumn => siteImport.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('dive_site_external_id_source_uq').on(t.source, t.externalId),
    uniqueIndex('dive_site_external_id_public_uq').on(t.siteId, t.source).where(sql`${t.accountId} is null`),
    uniqueIndex('dive_site_external_id_private_uq').on(t.siteId, t.source, t.accountId).where(sql`${t.accountId} is not null`),
    index('dive_site_external_id_account_idx').on(t.accountId),
    check('dive_site_external_id_imported_ck', sql`not ${t.providesData} or ${t.imported} is not null`),
  ],
);

/**
 * A business that runs dives, shared by every User of the instance like a Dive site (ADR 0043): any User creates and
 * edits it (with `version` and Revisions), its creator or an admin deletes it. The name is kept as typed, since
 * its SSI verification code is built from it.
 */
export const diveCentre = pgTable(
  'dive_centre',
  {
    id: id(),
    name: text('name').notNull(),
    createdBy: uuid('created_by').references(() => user.id, { onDelete: 'set null' }),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [check('dive_centre_name_ck', sql`${t.name} ~ '\\S' and length(${t.name}) <= 200`)],
);

export const centreSource = pgEnum('centre_source', ['ssi']);

/**
 * A Dive centre's identifier at a Source (ADR 0043), e.g. its SSI centre number: unique per Source, at most one per
 * Source and centre. Deleted with the centre, so the number is free again.
 */
export const diveCentreExternalId = pgTable(
  'dive_centre_external_id',
  {
    id: id(),
    centreId: uuid('centre_id').notNull().references(() => diveCentre.id, { onDelete: 'cascade' }),
    source: centreSource('source').notNull(),
    externalId: text('external_id').notNull(),
    createdAt: createdAt(),
  },
  (t) => [
    uniqueIndex('dive_centre_external_id_source_uq').on(t.source, t.externalId),
    uniqueIndex('dive_centre_external_id_centre_source_uq').on(t.centreId, t.source),
  ],
);

/** A Dive site a Dive centre is responsible for (ADR 0043), many to many. A Dive's centres are those of its site. */
export const diveCentreSite = pgTable(
  'dive_centre_site',
  {
    centreId: uuid('centre_id').notNull().references(() => diveCentre.id, { onDelete: 'cascade' }),
    siteId: uuid('site_id').notNull().references(() => diveSite.id, { onDelete: 'cascade' }),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.centreId, t.siteId] }), index('dive_centre_site_site_idx').on(t.siteId)],
);

export const siteImportStatus = pgEnum('site_import_status', ['queued', 'running', 'done', 'failed']);

export interface SiteImportProgress {
  /** What the import is doing now. */
  step: 'waiting' | 'osm' | 'wikidata' | 'ssi' | 'saving';
  /** While saving: sites done of all. */
  done: number;
  total: number;
}

export type SiteImportFinding =
  /** A new site within 200 m of one that was there before (merge it there, ADR 0022). */
  | { kind: 'near'; siteId: string; name: string; nearSiteId: string; nearName: string; distanceM: number }
  /** A hand-made site that a Source describes: its page offers the Source's data (ADR 0025). */
  | { kind: 'offer'; siteId: string; name: string; source: ImportSource };

/**
 * An admin's run that fetches Dive sites from open Sources (ADR 0021). Only one is queued or running at
 * a time; the partial unique index refuses a second.
 */
export const siteImport = pgTable(
  'site_import',
  {
    id: id(),
    startedBy: uuid('started_by').references(() => user.id, { onDelete: 'set null' }),
    sources: jsonb('sources').$type<ImportSource[]>().notNull(),
    area: jsonb('area').$type<ImportArea>().notNull(),
    /** Language of names where a Source has several (Wikidata labels). */
    language: text('language').notNull(),
    /** When the admin confirmed the ODbL explanation (OSM imports only). */
    odblConfirmedAt: timestamp('odbl_confirmed_at', { withTimezone: true }),
    /** When the admin confirmed that SSI gives no licence and importing is their risk (SSI imports only, ADR 0025). */
    ssiConfirmedAt: timestamp('ssi_confirmed_at', { withTimezone: true }),
    /** False: the run only matched and filled sites already in the hub. */
    createSites: boolean('create_sites').notNull().default(true),
    status: siteImportStatus('status').notNull().default('queued'),
    progress: jsonb('progress').$type<SiteImportProgress>().notNull().default({ step: 'waiting', done: 0, total: 0 }),
    counts: jsonb('counts').$type<SiteImportCounts>(),
    findings: jsonb('findings').$type<SiteImportFinding[]>().notNull().default([]),
    /** Why it failed, as a problem code (e.g. source_unavailable). */
    errorCode: text('error_code'),
    errorDetail: text('error_detail'),
    createdAt: createdAt(),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('site_import_one_active_uq').on(sql`(true)`).where(sql`${t.status} in ('queued', 'running')`),
    index('site_import_created_idx').on(t.createdAt),
  ],
);

/**
 * An admin removing every External ID of one Source, the pre-agreed remedy if a Source objects to its site data
 * (FAH-528). It is a worker job like a Site import: delete the Source's IDs, then import-created sites that no
 * remaining data-providing ID and no Dive holds. Sites with Dives are reported, never deleted. Only one runs at a
 * time, and never beside a Site import (the service takes a lock for both).
 */
export const sitePurge = pgTable(
  'site_purge',
  {
    id: id(),
    startedBy: uuid('started_by').references(() => user.id, { onDelete: 'set null' }),
    source: siteSource('source').notNull(),
    status: siteImportStatus('status').notNull().default('queued'),
    progress: jsonb('progress').$type<SitePurgeProgress>().notNull().default({ step: 'waiting', done: 0, total: 0 }),
    /** Null until done; then what it deleted and the sites it had to leave for the admin. */
    result: jsonb('result').$type<SitePurgeResult>(),
    errorCode: text('error_code'),
    errorDetail: text('error_detail'),
    createdAt: createdAt(),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('site_purge_one_active_uq').on(sql`(true)`).where(sql`${t.status} in ('queued', 'running')`),
    index('site_purge_created_idx').on(t.createdAt),
  ],
);

/**
 * Dive values that come from the Primary recording unless the User overrode them (ADR 0015).
 * `startsAt` covers the start time and its UTC offset together.
 */
export const OVERRIDABLE_FIELDS = [
  'startsAt', 'durationSeconds', 'maxDepthM', 'avgDepthM', 'waterTemperatureC',
] as const;
export type OverridableField = (typeof OVERRIDABLE_FIELDS)[number];

/** How the weighting felt on a Dive (ADR 0031). */
export const WEIGHTING_FELT = ['right', 'too_heavy', 'too_light'] as const;
export type WeightingFelt = (typeof WEIGHTING_FELT)[number];
export const weightingFelt = pgEnum('weighting_felt', [...WEIGHTING_FELT]);

/** The exposure suit of a Dive (ADR 0031); `none` is a dive without one. */
export const SUIT_TYPES = ['none', 'skin', 'wetsuit', 'semidry', 'drysuit'] as const;
export type SuitType = (typeof SUIT_TYPES)[number];
export const suitType = pgEnum('suit_type', [...SUIT_TYPES]);
export const SUIT_UNDERGARMENTS = ['light', 'medium', 'heavy'] as const;
export type SuitUndergarment = (typeof SUIT_UNDERGARMENTS)[number];
export const suitUndergarment = pgEnum('suit_undergarment', [...SUIT_UNDERGARMENTS]);

/**
 * The shared facts of one descent and the member Dives of several Divers (ADR 0070). It exists before anything is
 * linked into it: accepting a Buddy suggestion creates or links the Diver's own Dive here in a later slice.
 */
export const jointDive = pgTable('joint_dive', {
  id: id(),
  createdAt: createdAt(),
});

/**
 * One Diver's logbook entry. The recording-derived columns hold the value in effect: the User's
 * Override for the fields listed in `overrides`, the Primary recording's value for all others.
 */
export const dive = pgTable(
  'dive',
  {
    id: id(),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    /**
     * The Dive's place in its Diver's logbook (ADR 0048): computed, never typed. Written only by `renumber`
     * (src/divers/dive-numbers.ts); null for a Dive that doesn't count (deleted, or apnea the Diver doesn't count).
     */
    number: integer('number'),
    startsAt: timestamp('starts_at', { withTimezone: true }).notNull(),
    /** Local UTC offset at the dive, in seconds (gap A8). */
    utcOffsetSeconds: integer('utc_offset_seconds'),
    /** Where the offset came from (ADR 0030); follows the Primary recording like the start time. */
    utcOffsetSource: utcOffsetSource('utc_offset_source').notNull().default('device'),
    durationSeconds: real('duration_seconds').notNull(),
    maxDepthM: real('max_depth_m'),
    avgDepthM: real('avg_depth_m'),
    /** Lowest water temperature (UDDF: lowesttemperature). */
    waterTemperatureC: real('water_temperature_c'),
    /** The Dive's own notes; not a recording value. */
    notes: text('notes'),
    /** Where the Dive was (ADR 0020); the Dive's own value, not an Override. */
    siteId: uuid('site_id').references(() => diveSite.id),
    /** How the weighting felt (ADR 0031), with by how much where the User said; the Dive's own values. */
    weightingFelt: weightingFelt('weighting_felt'),
    weightingAmountKg: real('weighting_amount_kg'),
    /** The exposure suit (ADR 0031), the Dive's own values: no type means unknown, `none` means dived without one. */
    suitType: suitType('suit_type'),
    suitThicknessMm: real('suit_thickness_mm'),
    suitHood: boolean('suit_hood'),
    suitUndergarment: suitUndergarment('suit_undergarment'),
    /** Fields whose value the User set by hand; they win over the Primary recording. */
    overrides: text('overrides').array().$type<OverridableField[]>().notNull().default(sql`'{}'`),
    primaryRecordingId: uuid('primary_recording_id'),
    /**
     * The Provider whose logbook entry this Dive was made from, without a Recording (ADR 0030): its values are that
     * entry's until a Recording attaches and becomes primary.
     */
    fromProvider: text('from_provider'),
    /** The Joint dive this Dive is a member of (ADR 0070); at most one, and null until a Buddy suggestion is accepted. */
    jointDiveId: uuid('joint_dive_id').references(() => jointDive.id),
    /** Increases with every change; edits name the version they started from (optimistic locking). */
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [index('dive_diver_start_idx').on(t.diverId, t.startsAt), index('dive_site_idx').on(t.siteId)],
);

export const PARTICIPANT_ROLES = ['buddy', 'guide', 'instructor'] as const;
export type ParticipantRole = (typeof PARTICIPANT_ROLES)[number];
export const participantRole = pgEnum('participant_role', [...PARTICIPANT_ROLES]);

/** A Diver on a Dive besides its own Diver, with a role (ADR 0028): one role per Diver and Dive. */
export const participant = pgTable(
  'participant',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    role: participantRole('role').notNull(),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.diverId] }), index('participant_diver_idx').on(t.diverId)],
);

export const SUGGESTION_STATUSES = ['pending', 'accepted', 'declined', 'cancelled'] as const;
export type SuggestionStatus = (typeof SUGGESTION_STATUSES)[number];
export const suggestionStatus = pgEnum('suggestion_status', [...SUGGESTION_STATUSES]);

/**
 * A proposal that a Diver was a Participant on someone else's Dive (ADR 0070), raised when that Participant is added and
 * read by the Users who manage the invited Diver at that moment. `diverId` is never the Dive's own Diver; the audience is
 * never stored, so claiming or merging the Diver re-targets it for free.
 */
export const buddySuggestion = pgTable(
  'buddy_suggestion',
  {
    id: id(),
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    /** The invited Diver, never the Dive's own Diver. */
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    status: suggestionStatus('status').notNull().default('pending'),
    createdAt: createdAt(),
    /** When the suggestion was accepted, declined or cancelled; null while pending. */
    resolvedAt: timestamp('resolved_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('buddy_suggestion_dive_diver_uq').on(t.diveId, t.diverId),
    index('buddy_suggestion_diver_idx').on(t.diverId),
  ],
);

/**
 * The shared facts a Joint dive may fill from another member (ADR 0070; FAH-411). Each is offered only where the
 * receiving Dive's own value is empty and never overwrites one it has.
 */
export const JOINT_FILL_FIELDS = ['siteId', 'startsAt', 'durationSeconds', 'maxDepthM', 'avgDepthM'] as const;
export type JointFillField = (typeof JOINT_FILL_FIELDS)[number];

/**
 * A field the User said no to for one Dive of a Joint dive (FAH-411): the offer is derived from the members' shared
 * facts, so a dismissal is the only thing stored. The unique key makes answering twice a no-op, and the rows go with the
 * Joint dive.
 */
export const jointDiveDismissal = pgTable(
  'joint_dive_dismissal',
  {
    id: id(),
    jointDiveId: uuid('joint_dive_id').notNull().references(() => jointDive.id, { onDelete: 'cascade' }),
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    field: text('field').$type<JointFillField>().notNull(),
    createdAt: createdAt(),
  },
  (t) => [uniqueIndex('joint_dive_dismissal_uq').on(t.jointDiveId, t.diveId, t.field)],
);

/** A Device's own summary of a Recording, in our vocabulary (ADR 0015). */
export type RecordingSummary = {
  diveNumber?: number;
  diveMode?: DiveMode;
  decoModel?: DecoModel;
  gfLow?: number;
  gfHigh?: number;
  /** The computer's salinity setting; the water of the Dive is its site's (ADR 0025). */
  waterType?: WaterType;
  /** Density the computer computed depths with, kg/m³. */
  waterDensity?: number;
  /** The mixes the computer knew; with a tank pod also the tank's size and its pressures at the start and the end. */
  gases?: { o2: number; he: number; circuit?: GasCircuit; tankVolumeL?: number; startPressureBar?: number; endPressureBar?: number }[];
  minTemperatureC?: number;
  maxTemperatureC?: number;
  avgHeartRate?: number;
  surfaceIntervalSeconds?: number;
  cnsStart?: number;
  cnsEnd?: number;
  /** The oxygen dose in OTU. */
  otuStart?: number;
  otuEnd?: number;
  /** Gas consumption at the surface as a tank pod measured it, L/min. */
  sacLpm?: number;
  /** Respiratory minute volume at the surface as the computer reports it (FIT avg_rmv), L/min (ADR 0032). */
  rmvLpm?: number;
  /** The computer's personal setting where its model has one (Suunto: −2 to +2). */
  conservatism?: number;
  /** Air pressure at the surface as the computer measured it, bar. */
  surfacePressureBar?: number;
  n2Start?: number;
  n2End?: number;
  avgAscentRateMps?: number;
  /** Source values we have no word for yet, by source field name (data model: extension area). */
  extras?: Record<string, string>;
  /** Where a Continuation's parts meet: the time on the Recording clock a Surface break covers, in seconds (ADR 0063). */
  surfaceBreaks?: { startS: number; endS: number }[];
};

/** The data one Device captured for one Dive. */
export const recording = pgTable(
  'recording',
  {
    id: id(),
    diveId: uuid('dive_id').references(() => dive.id),
    deviceId: uuid('device_id').references(() => device.id),
    /** Null only for a Continuation's joined Recording, which is derived (ADR 0063). */
    originalId: uuid('original_id').references(() => original.id),
    importId: uuid('import_id').references(() => importJob.id),
    /** A part of a Continuation: the joined Recording it went into, the append that did it, and the Dive it came from. */
    joinedRecordingId: uuid('joined_recording_id').references((): AnyPgColumn => recording.id),
    appendId: uuid('append_id').references((): AnyPgColumn => continuationAppend.id),
    fromDiveId: uuid('from_dive_id').references(() => dive.id),
    /** Identity for re-imports: device serial + device start time (or source + external id). */
    recordingKey: text('recording_key').notNull(),
    parser: text('parser').notNull(),
    parserVersion: text('parser_version').notNull(),
    startsAt: timestamp('starts_at', { withTimezone: true }).notNull(),
    utcOffsetSeconds: integer('utc_offset_seconds'),
    /** Where the offset came from (ADR 0030): a Provider's copy without a time zone gets it from its position or nearby. */
    utcOffsetSource: utcOffsetSource('utc_offset_source').notNull().default('device'),
    durationSeconds: real('duration_seconds').notNull(),
    maxDepthM: real('max_depth_m'),
    avgDepthM: real('avg_depth_m'),
    /** Where the Device placed the start and the end of the dive, WGS84 degrees (B6, ADR 0020). */
    entryLatitude: doublePrecision('entry_latitude'),
    entryLongitude: doublePrecision('entry_longitude'),
    exitLatitude: doublePrecision('exit_latitude'),
    exitLongitude: doublePrecision('exit_longitude'),
    summary: jsonb('summary').$type<RecordingSummary>().notNull().default({}),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [
    uniqueIndex('recording_key_uq').on(t.recordingKey).where(sql`${t.deletedAt} is null`),
    index('recording_dive_idx').on(t.diveId),
    index('recording_original_idx').on(t.originalId),
    index('recording_joined_idx').on(t.joinedRecordingId),
    check('recording_derived_ck', sql`(${t.parser} = 'continuation') = (${t.originalId} is null and ${t.importId} is null)`),
    check('recording_part_ck', sql`(${t.joinedRecordingId} is null) = (${t.appendId} is null) and (${t.appendId} is null) = (${t.fromDiveId} is null)`),
  ],
);

/** One Appending: the Dives it took parts from went into a joined Recording; an undo reverses it (ADR 0063). */
export const continuationAppend = pgTable('continuation_append', {
  id: id(),
  joinedRecordingId: uuid('joined_recording_id').notNull().references((): AnyPgColumn => recording.id),
  keptDiveId: uuid('kept_dive_id').notNull().references(() => dive.id),
  userId: uuid('user_id').references(() => user.id, { onDelete: 'set null' }),
  createdAt: createdAt(),
});

/**
 * One channel of a Recording's samples (depth, temperature, …) as parallel arrays:
 * offsets from the Recording start in milliseconds, and values in SI-based display units
 * (m, °C, bar, bpm). A cache that can always be re-derived from the Original.
 */
export const sampleSeries = pgTable(
  'sample_series',
  {
    recordingId: uuid('recording_id').notNull().references(() => recording.id, { onDelete: 'cascade' }),
    channel: text('channel').notNull(),
    offsetsMs: integer('offsets_ms').array().notNull(),
    values: real('values').array().notNull(),
  },
  (t) => [primaryKey({ columns: [t.recordingId, t.channel] })],
);

export const CYLINDER_MATERIALS = ['aluminium', 'steel', 'carbon'] as const;
export type CylinderMaterial = (typeof CYLINDER_MATERIALS)[number];
export const cylinderMaterial = pgEnum('cylinder_material', [...CYLINDER_MATERIALS]);

/**
 * A Cylinder of a Dive (ADR 0031, 0045): the Dive's own values, set as one list, part of its version and its history.
 * It may be tied to one pressure series of one of the Dive's Recordings (`recording_id` with `channel`).
 */
export const cylinder = pgTable(
  'cylinder',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    position: integer('position').notNull(),
    volumeL: real('volume_l'),
    workingPressureBar: real('working_pressure_bar'),
    material: cylinderMaterial('material'),
    /** The gas in percent; both null when it isn't known. */
    o2: real('o2'),
    he: real('he'),
    startPressureBar: real('start_pressure_bar'),
    endPressureBar: real('end_pressure_bar'),
    /** An import made it from a tank pod's data; it stays so while the Cylinder keeps the pod's series. */
    fromPod: boolean('from_pod').notNull().default(false),
    recordingId: uuid('recording_id').references(() => recording.id),
    channel: text('channel'),
    /** The Diver's cylinder item this Cylinder is (ADR 0034); a rental cylinder stays plain. */
    equipmentItemId: uuid('equipment_item_id').references(() => equipmentItem.id),
  },
  (t) => [
    primaryKey({ columns: [t.diveId, t.position] }),
    index('cylinder_recording_idx').on(t.recordingId),
    index('cylinder_equipment_idx').on(t.equipmentItemId),
    check('cylinder_series_ck', sql`(${t.recordingId} is null) = (${t.channel} is null)`),
    check('cylinder_gas_ck', sql`(${t.o2} is null) = (${t.he} is null)`),
  ],
);

export const LEAD_PLACEMENTS = ['belt', 'integrated', 'trim', 'ankle', 'backplate', 'other'] as const;
export type LeadPlacement = (typeof LEAD_PLACEMENTS)[number];
export const leadPlacement = pgEnum('lead_placement', [...LEAD_PLACEMENTS]);

/**
 * One entry of the Lead a Dive was dived with (ADR 0031): the Dive's own values, set as one list, part of its version
 * and its history. No entries means unknown; one entry of 0 means no lead.
 */
export const lead = pgTable(
  'lead',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    position: integer('position').notNull(),
    amountKg: real('amount_kg').notNull(),
    /** Where it was carried; null when not given. */
    placement: leadPlacement('placement'),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.position] }), check('lead_amount_ck', sql`${t.amountKg} >= 0`)],
);

export const recordingEvent = pgTable(
  'recording_event',
  {
    id: id(),
    recordingId: uuid('recording_id').notNull().references(() => recording.id, { onDelete: 'cascade' }),
    offsetMs: integer('offset_ms').notNull(),
    type: text('type').notNull(),
    data: jsonb('data').$type<Record<string, unknown>>().notNull().default({}),
  },
  (t) => [index('recording_event_recording_idx').on(t.recordingId)],
);

export const candidateResolution = pgEnum('candidate_resolution', ['attached', 'new_dive', 'discarded']);

/**
 * A Recording that might belong to more than one Dive, or doesn't clearly match one, waiting for
 * the User (ADR 0016). Open while `resolution` is null. A discarded Recording stays, detached and
 * hidden, so importing the same file again doesn't bring the question back; it can be reopened.
 */
export const duplicateCandidate = pgTable(
  'duplicate_candidate',
  {
    id: id(),
    recordingId: uuid('recording_id').notNull().references(() => recording.id),
    candidateDiveIds: uuid('candidate_dive_ids').array().notNull(),
    reason: text('reason').notNull(),
    resolution: candidateResolution('resolution'),
    resolvedAt: timestamp('resolved_at', { withTimezone: true }),
    createdAt: createdAt(),
  },
  (t) => [index('duplicate_candidate_recording_idx').on(t.recordingId)],
);

export const diverSource = pgEnum('diver_source', ['ssi', 'padi']);

/**
 * A Diver's account at a service (ADR 0024), e.g. the SSI user master ID: unique per Source, at most one per
 * Source and Diver. Certification and membership numbers are not External IDs.
 */
export const diverExternalId = pgTable(
  'diver_external_id',
  {
    id: id(),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    source: diverSource('source').notNull(),
    externalId: text('external_id').notNull(),
    createdAt: createdAt(),
  },
  (t) => [
    uniqueIndex('diver_external_id_source_uq').on(t.source, t.externalId),
    uniqueIndex('diver_external_id_diver_source_uq').on(t.diverId, t.source),
  ],
);

/**
 * Who a Diver is in one account's own list of people at a Source (ADR 0057, piece 5; SSI's buddy list): the entry's ID
 * there. The list belongs to that account (`accountId`, the list owner's `diver_external_id`, so its Source is the
 * row's Source), not to a Connection; removed with it, and with a deleted Diver. At most one entry per account and
 * Diver, an entry ID at most once per account. Needed for entries without an account of their own (added from
 * scratch); set by a link, an add and an import. Only Users who manage the list owner's Diver see it; writing it writes no Revision.
 */
export const accountListEntry = pgTable(
  'account_list_entry',
  {
    id: id(),
    accountId: uuid('account_id').notNull().references((): AnyPgColumn => diverExternalId.id, { onDelete: 'cascade' }),
    diverId: uuid('diver_id').notNull().references(() => diver.id, { onDelete: 'cascade' }),
    entryId: text('entry_id').notNull(),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('account_list_entry_diver_uq').on(t.accountId, t.diverId),
    uniqueIndex('account_list_entry_entry_uq').on(t.accountId, t.entryId),
    index('account_list_entry_diver_idx').on(t.diverId),
  ],
);

export const connectionState = pgEnum('connection_state', ['active', 'needs_sign_in']);
export const diveImportMode = pgEnum('dive_import_mode', [...DIVE_IMPORT_MODES]);

/**
 * One User's link to a Provider for one of their Divers (ADR 0024, 0027): the account there, and what lets Dive Hub
 * act for it. `credentials` is sealed (src/secrets/secret-box.ts) and shaped by the Provider's sign-in kind; a
 * password is in it only when the User chose "Keep me signed in".
 */
export const connection = pgTable(
  'connection',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    /** The Provider's id (src/providers/registry.ts knows which exist). */
    provider: text('provider').notNull(),
    /** The account at the Provider (SSI: user master ID) and what the User recognises it by (SSI: the e-mail). */
    accountId: text('account_id').notNull(),
    accountLabel: text('account_label').notNull(),
    /** Dive Hub may sign in again by itself (the password is kept). */
    keepSignedIn: boolean('keep_signed_in').notNull(),
    credentials: text('credentials').notNull(),
    state: connectionState('state').notNull().default('active'),
    /**
     * Pacing (src/providers/leases.ts): the next action may start from then on. An action holds its turn by setting
     * it a lease ahead, and sets it the Provider's pause after its end when done.
     */
    nextActionAt: timestamp('next_action_at', { withTimezone: true }),
    lastUsedAt: timestamp('last_used_at', { withTimezone: true }),
    /** What an import of the account's dives may do (ADR 0030), and the window for matching logbook entries, in minutes. */
    importMode: diveImportMode('import_mode').notNull().default('off'),
    importWindowMinutes: integer('import_window_minutes').notNull().default(15),
    /** The User's choice per dive computer found at the Provider, by `manufacturer:serial`; kept here, not on the Device. */
    importComputers: jsonb('import_computers').$type<Record<string, ComputerChoice>>().notNull().default({}),
    /** Whether dives are numbered at the Provider as in Dive Hub (ADR 0048); off until the User turns it on. */
    followNumbers: boolean('follow_numbers').notNull().default(false),
    /** The kinds of dive an import fetches (ADR 0062): both unless the User narrows it; a dive of another kind is skipped. */
    fetchKinds: text('fetch_kinds').array().$type<DiveKind[]>().notNull().default(sql`'{scuba,apnea}'`),
    /** When the User's API key expires, as they gave it (ADR 0062); only for a Provider whose token sign-in declares `expires`. */
    keyExpiresOn: date('key_expires_on', { mode: 'string' }),
    /** Automation (ADR 0056): send a changed Dive, send a new one, delete at the Provider when deleted here; all off until chosen. */
    sendChanges: boolean('send_changes').notNull().default(false),
    sendNewDives: boolean('send_new_dives').notNull().default(false),
    deleteAtProvider: boolean('delete_at_provider').notNull().default(false),
    /** A scheduled fetch every 60, 360 or 1440 minutes; null for none. */
    fetchEveryMinutes: integer('fetch_every_minutes'),
    lastFetchedAt: timestamp('last_fetched_at', { withTimezone: true }),
    /** The Import of the last fetch, for the summary. */
    lastFetchImportId: uuid('last_fetch_import_id').references(() => importJob.id, { onDelete: 'set null' }),
    /**
     * The Imports whose new Dives weren't queued (too many at once): the offer to send them, oldest first, each once. An
     * Import deleted since offers nothing (its outcome is gone), so no foreign key is needed.
     */
    unsentImportIds: uuid('unsent_import_ids').array().notNull().default(sql`'{}'`),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('connection_user_diver_provider_uq').on(t.userId, t.diverId, t.provider),
    check('connection_import_window_ck', sql`${t.importWindowMinutes} in (5, 15, 30, 60)`),
    check('connection_fetch_every_ck', sql`${t.fetchEveryMinutes} in (60, 360, 1440)`),
    check('connection_fetch_kinds_ck', sql`cardinality(${t.fetchKinds}) > 0 and ${t.fetchKinds} <@ array['scuba', 'apnea']`),
  ],
);

/** A Connection as stored: the one row type every provider module uses. */
export type ConnectionRow = typeof connection.$inferSelect;

/**
 * An admin's permission (ADR 0030) to create Dive sites from a Provider's site data when Users import their dives: the
 * sites their dives name that no site here matches. SSI gives no licence for its site data (ADR 0024), so it is the
 * operator's decision, confirmed once, like an SSI site import. Without it, an import only links sites already here.
 */
export const providerSiteData = pgTable('provider_site_data', {
  provider: text('provider').primaryKey(),
  allowedAt: timestamp('allowed_at', { withTimezone: true }).notNull().defaultNow(),
  allowedBy: uuid('allowed_by').references(() => user.id, { onDelete: 'set null' }),
});

export const pushMode = pgEnum('push_mode', ['api', 'qr']);
export const pushAction = pgEnum('push_action', ['create', 'update', 'link', 'delete', 'number']);
export const pushState = pgEnum('push_state', ['pending', 'handed_over', 'confirmed', 'failed']);

/** A field the Provider stored differently from what was sent (read back after saving). */
export interface PushDifference {
  field: string;
  sent: string | number | null;
  stored: string | number | null;
}

/**
 * A Participant a Push left out (ADR 0029). `no_reference`: nothing tells the Provider who they are (an advisory
 * requirement unmet). `not_at_provider`: the Provider doesn't have them (SSI: not in the User's buddy list).
 */
export interface PushLeftOut {
  diverId: string;
  name: string;
  reason: 'no_reference' | 'not_at_provider';
}

/**
 * One Dive sent to one Provider (ADR 0024, 0027): what was done (create, update, link to a dive already there,
 * delete), the Provider's own ID and number for it, what was sent and what it stored. Whether a Push is
 * outdated is worked out from `fingerprint`, not stored.
 */
export const push = pgTable(
  'push',
  {
    id: id(),
    diveId: uuid('dive_id').notNull().references(() => dive.id),
    connectionId: uuid('connection_id').references(() => connection.id, { onDelete: 'set null' }),
    userId: uuid('user_id').references(() => user.id, { onDelete: 'set null' }),
    provider: text('provider').notNull(),
    mode: pushMode('mode').notNull(),
    action: pushAction('action').notNull(),
    state: pushState('state').notNull(),
    /** The Provider's ID and number of the dive (SSI dive ID, SSI dive number). */
    remoteId: text('remote_id'),
    remoteNumber: integer('remote_number'),
    /** What we sent to find the dive again (SSI: the dive computer's dive reference). */
    remoteReference: text('remote_reference'),
    diveVersion: integer('dive_version').notNull(),
    /** A hash of the Dive's values as sent; the Push is outdated when the Dive's differs. */
    fingerprint: text('fingerprint'),
    /** The record sent, without its sample datasets. */
    payload: jsonb('payload').$type<Record<string, unknown>>(),
    differences: jsonb('differences').$type<PushDifference[]>(),
    /** Why it failed, as a problem code. */
    errorCode: text('error_code'),
    /** The remote dive was found gone (deleted at the Provider): the Dive has none there from here on. */
    remoteGone: boolean('remote_gone').notNull().default(false),
    /** Participants this Push couldn't carry (ADR 0029): an advisory requirement unmet, or not at the Provider. */
    leftOut: jsonb('left_out').$type<PushLeftOut[]>(),
    createdAt: createdAt(),
  },
  (t) => [index('push_dive_idx').on(t.diveId, t.createdAt)],
);

/**
 * What a Dive fingerprints as now at one Provider (ADR 0040, amended 2026-11-17): kept where the Dive changes, so the
 * logbook's "changed since sent" chip compares it with the Push's `fingerprint` in SQL instead of working out every
 * Dive's fingerprint per request. `dive_version` catches a change the refresh after it missed (a stale row is dirty).
 */
export const diveFingerprint = pgTable(
  'dive_fingerprint',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    diveVersion: integer('dive_version').notNull(),
    fingerprint: text('fingerprint').notNull(),
    updatedAt: updatedAt(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.provider] })],
);

/**
 * One action per Dive and Provider at a time (src/providers/leases.ts), across every app process: held until
 * `locked_until` by `holder`, removed when the action ends. A row left by a process that crashed runs out by itself.
 */
export const diveLease = pgTable(
  'dive_lease',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    holder: uuid('holder').notNull(),
    lockedUntil: timestamp('locked_until', { withTimezone: true }).notNull(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.provider] })],
);

/**
 * One holder per key at a time (src/providers/lease-service.ts, `keyLease`), across every app process: a site's
 * find-or-make at a Provider (`site-for-send:<site>:<account>`) or an account's buddy list (`buddies:<account>`). Held
 * until `locked_until` by `holder`, removed when the work ends. A row left by a process that crashed runs out by itself.
 */
export const providerLease = pgTable('provider_lease', {
  key: text('key').primaryKey(),
  holder: uuid('holder').notNull(),
  lockedUntil: timestamp('locked_until', { withTimezone: true }).notNull(),
});

/**
 * A Dive whose remote dive was not in the Provider's logbook at a complete, fresh read (ADR 0051): waits for the User's
 * choice. One per Dive and Provider. Whether it still waits (the Dive is live, this remote dive is still its current
 * one) is worked out on reading; a later read that lists the dive removes it.
 */
export const providerGoneDive = pgTable(
  'provider_gone_dive',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    connectionId: uuid('connection_id').notNull().references(() => connection.id, { onDelete: 'cascade' }),
    remoteId: text('remote_id').notNull(),
    remoteNumber: integer('remote_number'),
    foundAt: timestamp('found_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.provider] }), index('provider_gone_dive_connection_idx').on(t.connectionId)],
);

export const pushRunStatus = pgEnum('push_run_status',['queued', 'running', 'done', 'cancelled', 'stopped']);
export const pushRunItemState = pgEnum('push_run_item_state', ['waiting', 'sending', 'sent', 'skipped', 'failed']);

/** What a Push run left out when it started, as counts (ADR 0047, 0048). */
export interface PushRunLeftOut {
  upToDate: number;
  requirementsUnmet: number;
  updateNotChosen: number;
  removesVerification: number;
  updateUnsupported: number;
  beyondCeiling: number;
  notFound: number;
  numberNotChosen: number;
  numberTaken: number;
  /** Number changes whose number a dive only at the Provider holds (ADR 0052). */
  numberHeldAtProvider: number;
}

/**
 * One User's request to send many Dives of one Diver to one Provider (ADR 0047). The worker sends one item at a time
 * through the ordinary Push; only one is queued or running per Connection (the partial unique index).
 */
export const pushRun = pgTable(
  'push_run',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    connectionId: uuid('connection_id').notNull().references(() => connection.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    diverId: uuid('diver_id').notNull().references(() => diver.id),
    status: pushRunStatus('status').notNull().default('queued'),
    updates: boolean('updates').notNull(),
    updatesRemovingVerification: boolean('updates_removing_verification').notNull(),
    numbers: boolean('numbers').notNull().default(false),
    /** Confirmed once for the run: number changes that can remove a verification (ADR 0052). */
    numbersRemovingVerification: boolean('numbers_removing_verification').notNull().default(false),
    leftOut: jsonb('left_out').$type<PushRunLeftOut>().notNull(),
    /** Failures in a row; the second stops the run. */
    consecutiveFailures: integer('consecutive_failures').notNull().default(0),
    /** Why it stopped, as a problem code. */
    stopCode: text('stop_code'),
    cancelRequestedAt: timestamp('cancel_requested_at', { withTimezone: true }),
    createdAt: createdAt(),
    startedAt: timestamp('started_at', { withTimezone: true }),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
    /** When the User put the ended run away from the logbook's strip; null while it is shown. Cleared when the run is taken up again. */
    dismissedAt: timestamp('dismissed_at', { withTimezone: true }),
  },
  (t) => [
    uniqueIndex('push_run_one_active_uq').on(t.connectionId).where(sql`${t.status} in ('queued', 'running')`),
    index('push_run_user_idx').on(t.userId, t.createdAt),
  ],
);

/**
 * A Conflict found while sending a Dive to a Provider: the same field changed on both sides, differently. Waits for the
 * User's choice. One per Dive and Provider. Whether it still waits (the Dive is live, this remote dive is still its
 * current one) is worked out on reading; a send that settles every field removes it.
 */
export const providerConflict = pgTable(
  'provider_conflict',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    connectionId: uuid('connection_id').notNull().references(() => connection.id, { onDelete: 'cascade' }),
    remoteId: text('remote_id').notNull(),
    fields: jsonb('fields').$type<StoredConflictField[]>().notNull(),
    runId: uuid('run_id').references(() => pushRun.id, { onDelete: 'set null' }),
    foundAt: timestamp('found_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.provider] }), index('provider_conflict_connection_idx').on(t.connectionId),
    // A run's report counts its entries by run.
    index('provider_conflict_run_idx').on(t.runId)],
);

export const waitingPushAction = pgEnum('waiting_push_action', ['send', 'delete']);
export const waitingPushState = pgEnum('waiting_push_state', ['waiting', 'held', 'stopped']);
/** Who started the queued work: the User (a decision, a kept field, a Retry) or Dive Hub (a setting, a delete, an Import). */
export const waitingPushStartedBy = pgEnum('waiting_push_started_by', ['user', 'dive_hub']);

/** What a queued send was decided with: what to do on an `exists` answer, and the choice per Conflict field. */
export interface WaitingPushOptions {
  onExisting?: 'link' | 'create';
  conflicts?: Record<string, 'hub' | 'provider'>;
}

/**
 * A Dive waiting to go to a Provider by itself (ADR 0056): one entry per Dive and Provider. `waiting` is due at
 * `dueAt`; `held` needs the User (`reason`: requirements, sign_in, exists, removes_verification); `stopped` failed
 * for good (`reason` is the problem code).
 */
export const waitingPush = pgTable(
  'waiting_push',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    provider: text('provider').notNull(),
    connectionId: uuid('connection_id').notNull().references(() => connection.id, { onDelete: 'cascade' }),
    action: waitingPushAction('action').notNull(),
    state: waitingPushState('state').notNull().default('waiting'),
    /** The origin recorded when the entry was queued; no backfill: a row from before the column is Dive Hub's. */
    startedBy: waitingPushStartedBy('started_by').notNull().default('dive_hub'),
    reason: text('reason'),
    options: jsonb('options').$type<WaitingPushOptions>().notNull().default({}),
    /** The dive already at the Provider, when known: for a delete and for an `exists` answer. */
    detail: jsonb('detail').$type<{ remoteId: string; remoteNumber: number | null; startsAt: string }>(),
    dueAt: timestamp('due_at', { withTimezone: true }).notNull(),
    attempts: integer('attempts').notNull().default(0),
    firstFailedAt: timestamp('first_failed_at', { withTimezone: true }),
    stoppedAt: timestamp('stopped_at', { withTimezone: true }),
    /** The last note of a change to the Dive: the quiet period counts from it. */
    changedAt: timestamp('changed_at', { withTimezone: true }).notNull(),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.provider] }), index('waiting_push_due_idx').on(t.connectionId, t.state, t.dueAt)],
);

/** One Dive of a Push run: what is done with it, where it stands, and the Push it made. */
export const pushRunItem = pgTable(
  'push_run_item',
  {
    runId: uuid('run_id').notNull().references(() => pushRun.id, { onDelete: 'cascade' }),
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    position: integer('position').notNull(),
    /** `create`, `update` or `number`. */
    action: text('action').notNull(),
    /** A `number` item that takes the number another Dive of the run still holds, for one save (ADR 0052). */
    sharesWithDiveId: uuid('shares_with_dive_id').references(() => dive.id, { onDelete: 'set null' }),
    state: pushRunItemState('state').notNull().default('waiting'),
    /** `created`, `updated`, `linked` or `numbered`. */
    outcome: text('outcome'),
    /** A skip reason, or the problem code of a failure. */
    reason: text('reason'),
    pushId: uuid('push_id').references(() => push.id, { onDelete: 'set null' }),
    attempts: integer('attempts').notNull().default(0),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [primaryKey({ columns: [t.runId, t.diveId] }), index('push_run_item_order_idx').on(t.runId, t.position)],
);

export const actorType = pgEnum('actor_type', ['user', 'import', 'system', 'site_import']);

/** A recorded change to logbook data: who or what changed which values, and when. */
export const revision = pgTable(
  'revision',
  {
    id: id(),
    entityType: text('entity_type').notNull(),
    entityId: uuid('entity_id').notNull(),
    actorType: actorType('actor_type').notNull(),
    actorId: text('actor_id').notNull(),
    cause: text('cause').notNull(),
    changes: jsonb('changes').$type<Record<string, { from: unknown; to: unknown }>>().notNull(),
    at: createdAt(),
  },
  (t) => [index('revision_entity_idx').on(t.entityType, t.entityId)],
);

export const changeEventKind = pgEnum('change_event_kind', ['changed', 'deleted']);

/**
 * The change feed's append-only hint log (ADR 0083): one row per Revision, in the same transaction, naming the entity and
 * whether it changed or is gone. It carries no payload — clients refetch through the normal API — and `(xid, seq)` is
 * the feed position. `seq` alone cannot be the cursor: it is allocated when the hint is inserted, while `xid` binds at the
 * transaction's first write, so two writes can commit in the opposite order to their `seq`s. Ordering by `xid` first,
 * and filtering by `xmin`, stops a cursor passing a still-running transaction. Kept 180 days; older cursors answer 410.
 */
export const changeEvent = pgTable(
  'change_event',
  {
    seq: bigserial('seq', { mode: 'number' }).primaryKey(),
    xid: xid8('xid').notNull().default(sql`pg_current_xact_id()`),
    entityType: text('entity_type').notNull(),
    entityId: uuid('entity_id').notNull(),
    kind: changeEventKind('kind').notNull(),
    at: timestamp('at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('change_event_xid_seq_idx').on(t.xid, t.seq)],
);

/**
 * The change feed's retention floor (ADR 0083): one row holding the position of the last event the sweep deleted. It is
 * what lets an empty log answer 410 instead of pretending nothing was missed. The sweep only deletes a feed-order
 * prefix, so the retained log is always the suffix after this position.
 */
export const changeFeedFloor = pgTable('change_feed_floor', {
  /** Always true: the table holds one row. */
  id: boolean('id').primaryKey().default(true),
  xid: xid8('xid').notNull().default(sql`'0'::xid8`),
  seq: bigint('seq', { mode: 'number' }).notNull().default(0),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

/**
 * Whether this instance offers the MCP endpoint (ADR 0035): one row once an admin decided, none means off. Switching
 * it off rejects every AI access at once; the accesses stay, so switching it on again restores those not revoked.
 */
export const aiAccessSetting = pgTable(
  'ai_access_setting',
  {
    /** Always true: the table holds one row. */
    id: boolean('id').primaryKey().default(true),
    enabled: boolean('enabled').notNull(),
    changedAt: timestamp('changed_at', { withTimezone: true }).notNull().defaultNow(),
    changedBy: uuid('changed_by').references(() => user.id, { onDelete: 'set null' }),
  },
  (t) => [check('ai_access_setting_one_row_ck', sql`${t.id}`)],
);

/** How a tool call ended: `error` carries a code in `error_code` (dive_not_found, invalid_input, timeout, …). */
export const aiAccessOutcome = pgEnum('ai_access_outcome', ['ok', 'error']);

/**
 * The AI access log (ADR 0035): one row per tool call through the MCP endpoint, shown to its User and kept 90 days.
 * `access_id` is the AI access (an `apikey` row) without a foreign key, and its name is copied, so the entries of a
 * revoked access stay readable. `arguments` never holds free text (search words are replaced, src/mcp/tools.ts).
 */
export const aiAccessLog = pgTable(
  'ai_access_log',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    accessId: uuid('access_id').notNull(),
    accessName: text('access_name').notNull(),
    tool: text('tool').notNull(),
    arguments: jsonb('arguments').$type<Record<string, unknown>>().notNull().default({}),
    /** Dives, sites or Divers returned. */
    rows: integer('rows').notNull().default(0),
    outcome: aiAccessOutcome('outcome').notNull(),
    errorCode: text('error_code'),
    durationMs: integer('duration_ms').notNull(),
    at: createdAt(),
  },
  (t) => [index('ai_access_log_user_idx').on(t.userId, t.at), index('ai_access_log_at_idx').on(t.at)],
);

export const findingSeverity = pgEnum('finding_severity', ['info', 'note', 'caution']);

/**
 * That a Dive was assessed (ADR 0036), and from what: the engine version and the Primary recording as it was then.
 * A Dive is assessed again when either differs (src/assessment/assessment-service.ts). `applies` is false for dives
 * the rules don't cover (apnea, rebreathers): they have no findings.
 */
export const diveAssessment = pgTable('dive_assessment', {
  diveId: uuid('dive_id').primaryKey().references(() => dive.id, { onDelete: 'cascade' }),
  engineVersion: integer('engine_version').notNull(),
  recordingId: uuid('recording_id'),
  /** The Recording's `updated_at` when it was read: a re-import changes it. */
  recordingStamp: timestamp('recording_stamp', { withTimezone: true }),
  applies: boolean('applies').notNull(),
  /** The computer's no-decompression limit reached zero; the series rules read it. */
  enteredDeco: boolean('entered_deco').notNull().default(false),
  /** Typical seconds between depth samples; at 5 s and more short bursts can be missed. */
  sampleIntervalS: real('sample_interval_s'),
  /** Stretches of the ascent by speed, for colouring the profile: [start s, end s, band 1–3]. */
  ascentBands: jsonb('ascent_bands').$type<[number, number, 1 | 2 | 3][]>().notNull().default([]),
  /** The depth profile reduced for the logbook's rows (ADR 0041); null without a Recording or a profile to draw. */
  profile: jsonb('profile').$type<{ depthsM: number[]; spanSeconds: number }>(),
  computedAt: timestamp('computed_at', { withTimezone: true }).notNull().defaultNow(),
});

/**
 * One thing the dive assessment noticed on a Dive (ADR 0036): at most one per rule. `values` holds what was measured
 * and the threshold it was held against; clients render the text from them. Kept on deleted Dives, which count nowhere.
 */
export const diveFinding = pgTable(
  'dive_finding',
  {
    id: id(),
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    /** The Recording whose samples gave it; null for a finding from the Diver's dives around this one. */
    recordingId: uuid('recording_id'),
    rule: text('rule').notNull(),
    severity: findingSeverity('severity').notNull(),
    /** The stretch of the profile, seconds from the Recording's start. */
    startS: real('start_s'),
    endS: real('end_s'),
    values: jsonb('values').$type<Record<string, number | string | boolean | null>>().notNull(),
    engineVersion: integer('engine_version').notNull(),
    createdAt: createdAt(),
  },
  (t) => [uniqueIndex('dive_finding_dive_rule_uq').on(t.diveId, t.rule)],
);

/** A User put a finding on a Dive aside (ADR 0036). It goes when the finding does. */
export const findingDismissal = pgTable(
  'finding_dismissal',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    rule: text('rule').notNull(),
    dismissedBy: uuid('dismissed_by').references(() => user.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.rule] })],
);

/**
 * A User's answer to a logbook check (ADR 0038): these two Dives, which a rule found at the same time, are two dives.
 * The checks themselves are computed, never stored. The answer holds while both Dives start when they did (`startsA`,
 * `startsB`); `diveA` is the smaller id.
 */
export const logbookCheckAnswer = pgTable(
  'logbook_check_answer',
  {
    rule: text('rule').notNull(),
    diveA: uuid('dive_a').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    diveB: uuid('dive_b').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    startsA: timestamp('starts_a', { withTimezone: true }).notNull(),
    startsB: timestamp('starts_b', { withTimezone: true }).notNull(),
    answeredBy: uuid('answered_by').references(() => user.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diveA, t.diveB] }), index('logbook_check_answer_b_idx').on(t.diveB)],
);

/**
 * The User's answer to a logbook check about one Dive (ADR 0038, `short_shallow_dive`): "keep it". It holds while the
 * Dive has the duration and depth it was given for.
 */
export const logbookCheckDiveAnswer = pgTable(
  'logbook_check_dive_answer',
  {
    diveId: uuid('dive_id').notNull().references(() => dive.id, { onDelete: 'cascade' }),
    rule: text('rule').notNull(),
    durationSeconds: real('duration_seconds').notNull(),
    maxDepthM: real('max_depth_m'),
    answeredBy: uuid('answered_by').references(() => user.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diveId, t.rule] })],
);

/** A rule a Diver's Users don't want to see on any of the Diver's Dives (ADR 0036). The findings stay as computed. */
export const mutedRule = pgTable(
  'muted_rule',
  {
    diverId: uuid('diver_id').notNull().references(() => diver.id, { onDelete: 'cascade' }),
    rule: text('rule').notNull(),
    mutedBy: uuid('muted_by').references(() => user.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [primaryKey({ columns: [t.diverId, t.rule] })],
);

/** A Diver's body weight on a date (ADR 0031): seen and set only by the Users who manage the Diver; goes with the Diver. */
export const diverBodyWeight = pgTable(
  'diver_body_weight',
  {
    diverId: uuid('diver_id').notNull().references(() => diver.id, { onDelete: 'cascade' }),
    date: date('date', { mode: 'string' }).notNull(),
    kg: real('kg').notNull(),
  },
  (t) => [primaryKey({ columns: [t.diverId, t.date] }), check('diver_body_weight_kg_ck', sql`${t.kg} between 20 and 400`)],
);

/** How sure a Certification is (ADR 0050): only an import from a Provider's own record is `verified_with_agency`. */
export const CERTIFICATION_VERIFICATIONS = ['self_declared', 'card_seen', 'verified_with_agency'] as const;
export type CertificationVerification = (typeof CERTIFICATION_VERIFICATIONS)[number];
/** Where a Certification's card image is: none (manual card or no image), pending (a job will fetch it), stored, failed. */
export const CERTIFICATION_IMAGE_STATES = ['none', 'pending', 'stored', 'failed'] as const;
export type CertificationImageState = (typeof CERTIFICATION_IMAGE_STATES)[number];
export const certificationVerification = pgEnum('certification_verification', [...CERTIFICATION_VERIFICATIONS]);
export const certificationImageState = pgEnum('certification_image_state', [...CERTIFICATION_IMAGE_STATES]);

/**
 * A Diver's certification card (ADR 0050): seen and changed only by the Users who manage the Diver (external Divers have
 * none); goes with the Diver. `source` and `external_id` (the Provider's card ID) are set for an imported card, which is
 * the key of a re-import; a deleted card keeps its row so a re-import leaves it deleted.
 */
export const certification = pgTable(
  'certification',
  {
    id: id(),
    diverId: uuid('diver_id').notNull().references(() => diver.id, { onDelete: 'cascade' }),
    agency: text('agency').notNull(),
    level: text('level').notNull(),
    number: text('number'),
    issuedOn: date('issued_on', { mode: 'string' }),
    expiresOn: date('expires_on', { mode: 'string' }),
    divesAtIssue: integer('dives_at_issue'),
    instructorName: text('instructor_name'),
    instructorNumber: text('instructor_number'),
    centreName: text('centre_name'),
    centreNumber: text('centre_number'),
    centreCity: text('centre_city'),
    centreCountry: text('centre_country'),
    verification: certificationVerification('verification').notNull().default('self_declared'),
    notes: text('notes'),
    /** The Provider's ID (`ssi`) for an imported card; null for one typed by hand. */
    source: text('source'),
    externalId: text('external_id'),
    remoteCourseId: text('remote_course_id'),
    category: text('category'),
    /** Where the worker fetches the image from; only ever written by an adapter. */
    imageUrl: text('image_url'),
    imageKey: text('image_key'),
    imageSha256: text('image_sha256'),
    imageBytes: integer('image_bytes'),
    imageState: certificationImageState('image_state').notNull().default('none'),
    importedAt: timestamp('imported_at', { withTimezone: true }),
    version: integer('version').notNull().default(1),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: deletedAt(),
  },
  (t) => [
    index('certification_diver_idx').on(t.diverId),
    uniqueIndex('certification_card_uq').on(t.diverId, t.source, t.externalId).where(sql`${t.externalId} is not null and ${t.deletedAt} is null`),
    check('certification_source_ck', sql`(${t.source} is null) = (${t.externalId} is null)`),
    check('certification_dives_ck', sql`${t.divesAtIssue} between 0 and 100000`),
  ],
);

/** A backup's trigger (ADR 0069): one the admin starts by hand, or the scheduled one. */
export const backupRunKind = pgEnum('backup_run_kind', ['manual', 'scheduled']);

/** A backup run's life: queued, being written, downloadable, or failed. */
export const backupRunStatus = pgEnum('backup_run_status', ['queued', 'running', 'ready', 'failed']);

/**
 * One full-instance backup (ADR 0069, plan FAH-175): the worker writes one encrypted `.divehub-backup` archive under
 * `backups/`, and the row is what the admin page lists. The partial unique index keeps at most one run in flight, so
 * a manual and a scheduled backup never write at the same time.
 */
export const backupRun = pgTable(
  'backup_runs',
  {
    id: id(),
    kind: backupRunKind('kind').notNull(),
    status: backupRunStatus('status').notNull().default('queued'),
    bytes: bigint('bytes', { mode: 'number' }),
    sha256: text('sha256'),
    /** Why the run failed, as a code or a short operator-facing message; never a passphrase. */
    error: text('error'),
    createdBy: uuid('created_by').references(() => user.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    startedAt: timestamp('started_at', { withTimezone: true }),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [
    index('backup_run_created_idx').on(t.createdAt),
    // One in-flight backup at a time, manual or scheduled.
    uniqueIndex('backup_run_in_flight_uq').on(sql`(1)`).where(sql`${t.status} in ('queued', 'running')`),
    check('backup_run_bytes_ck', sql`${t.bytes} is null or ${t.bytes} >= 0`),
  ],
);

/**
 * The instance's scheduled-backup setting (plan FAH-175 slice 4): one row once an admin decides. A scheduled
 * backup encrypts to the operator-held X25519 recipient, so the private key never reaches the server; the manual
 * backup's passphrase stays in the request and the worker's memory.
 */
export const backupSettings = pgTable(
  'backup_settings',
  {
    /** Always true: the table holds one row. */
    id: boolean('id').primaryKey().default(true),
    enabled: boolean('enabled').notNull().default(false),
    /** How often a scheduled backup runs, in hours. */
    intervalHours: integer('interval_hours').notNull().default(24),
    /** How many scheduled runs retention keeps; manual runs are never deleted. */
    retentionCount: integer('retention_count').notNull().default(7),
    /** An age-style X25519 recipient (`age1…`); required while scheduling is on. */
    recipientPublicKey: text('recipient_public_key'),
    updatedAt: updatedAt(),
  },
  (t) => [
    check('backup_settings_one_row_ck', sql`${t.id}`),
    check('backup_settings_interval_ck', sql`${t.intervalHours} between 1 and 168`),
    check('backup_settings_retention_ck', sql`${t.retentionCount} between 1 and 365`),
    check('backup_settings_recipient_ck', sql`not ${t.enabled} or ${t.recipientPublicKey} is not null`),
  ],
);

/**
 * Whether this instance accepts client diagnostics (ADR 0080): one row once an admin decides, none means off.
 * Off refuses every upload at once; stored entries stay until their 90-day purge or the next bundle.
 */
export const clientDiagnosticsSettings = pgTable(
  'client_diagnostics_settings',
  {
    /** Always true: the table holds one row. */
    id: boolean('id').primaryKey().default(true),
    enabled: boolean('enabled').notNull().default(false),
    updatedAt: updatedAt(),
  },
  (t) => [check('client_diagnostics_settings_one_row_ck', sql`${t.id}`)],
);

/**
 * One error or warning a client reported from its local ring buffer (ADR 0080), stored only while an admin enabled
 * client diagnostics. Fields are truncated and redacted before they get here; the table keeps the 500 newest rows
 * and the worker purges rows older than 90 days. The row goes when its User does.
 */
export const clientDiagnostic = pgTable(
  'client_diagnostic',
  {
    id: id(),
    userId: uuid('user_id').notNull().references(() => user.id, { onDelete: 'cascade' }),
    /** The client that reported it: `web` or `android` (validated by the route; native clients share this table). */
    clientName: text('client_name').notNull(),
    clientVersion: text('client_version').notNull(),
    /** When the client took the upload's snapshot. */
    capturedAt: timestamp('captured_at', { withTimezone: true }).notNull(),
    /** When the reported error or warning happened. */
    occurredAt: timestamp('occurred_at', { withTimezone: true }).notNull(),
    level: text('level').notNull(),
    /** A stable client code, e.g. `sync_failed`; clients translate what they know. */
    code: text('code'),
    message: text('message').notNull(),
    stack: text('stack'),
    /** Client-supplied context, already redacted by the server; keys such as `token` hold `‹redacted›`. */
    contextJson: jsonb('context_json').$type<Record<string, string>>(),
    createdAt: createdAt(),
  },
  (t) => [
    check('client_diagnostic_level_ck', sql`${t.level} in ('error', 'warn')`),
    index('client_diagnostic_created_idx').on(sql`${t.createdAt} desc`),
  ],
);
