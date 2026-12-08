# Graph Report - dive_hub  (2026-12-08)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 13812 nodes · 42669 edges · 451 communities (256 shown, 195 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 1012 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `0cfd7c9b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Community 0
- Community 1
- Community 2
- Community 3
- Community 4
- Community 5
- Community 6
- Community 7
- Community 8
- Community 9
- Community 10
- Community 11
- Community 12
- Community 13
- Community 14
- Community 15
- Community 16
- Community 17
- Community 18
- Community 19
- Community 20
- Community 21
- Community 22
- Community 23
- Community 24
- Community 25
- Community 26
- Community 27
- Community 28
- Community 29
- Community 30
- Community 31
- Community 32
- Community 33
- Community 34
- Community 35
- Community 36
- Community 37
- Community 38
- Community 39
- Community 40
- Community 41
- Community 42
- Community 43
- Community 44
- Community 45
- Community 46
- Community 47
- Community 48
- Community 49
- Community 50
- Community 51
- Community 52
- Community 53
- Community 54
- Community 55
- Community 56
- Community 57
- Community 58
- Community 59
- Community 60
- Community 61
- Community 62
- Community 63
- Community 64
- Community 65
- Community 66
- Community 67
- Community 68
- Community 69
- Community 70
- Community 71
- Community 72
- Community 73
- Community 74
- Community 75
- Community 76
- Community 77
- Community 78
- Community 79
- Community 80
- Community 81
- Community 82
- Community 83
- Community 84
- Community 85
- Community 86
- Community 87
- Community 88
- Community 89
- Community 90
- Community 91
- Community 92
- Community 93
- Community 94
- Community 95
- Community 96
- Community 97
- Community 98
- Community 99
- Community 100
- Community 101
- Community 102
- Community 103
- Community 104
- Community 105
- Community 106
- Community 107
- Community 108
- Community 109
- Community 110
- Community 111
- Community 112
- Community 113
- Community 114
- Community 115
- Community 116
- Community 117
- Community 118
- Community 119
- Community 120
- Community 121
- Community 122
- Community 123
- Community 124
- Community 125
- Community 126
- Community 127
- Community 128
- Community 129
- Community 130
- Community 131
- Community 132
- Community 133
- Community 134
- Community 135
- Community 136
- Community 137
- Community 138
- Community 139
- Community 140
- Community 141
- Community 142
- Community 143
- Community 144
- Community 145
- Community 146
- Community 147
- Community 148
- Community 149
- Community 150
- Community 151
- Community 152
- Community 153
- Community 154
- Community 155
- Community 156
- Community 157
- Community 158
- Community 159
- Community 160
- Community 161
- Community 162
- Community 163
- Community 164
- Community 165
- Community 166
- Community 167
- Community 168
- Community 169
- Community 170
- Community 171
- Community 172
- Community 173
- Community 174
- Community 175
- Community 176
- Community 177
- Community 178
- Community 179
- Community 180
- Community 181
- Community 182
- Community 183
- Community 184
- Community 185
- Community 186
- Community 187
- Community 188
- Community 189
- Community 190
- Community 191
- Community 192
- Community 193
- Community 194
- Community 195
- Community 196
- Community 197
- Community 198
- Community 199
- Community 200
- Community 201
- Community 202
- Community 203
- Community 204
- Community 205
- Community 206
- Community 207
- Community 208
- Community 209
- Community 210
- Community 211
- Community 212
- Community 213
- Community 214
- Community 215
- Community 216
- Community 217
- Community 218
- Community 219
- Community 220
- Community 221
- Community 222
- Community 223
- Community 224
- Community 225
- Community 226
- Community 227
- Community 228
- Community 229
- Community 230
- Community 231
- Community 232
- Community 233
- Community 234
- Community 235
- Community 236
- Community 237
- Community 238
- Community 239
- Community 240
- Community 241
- Community 242
- Community 243
- Community 244
- Community 245
- Community 246
- Community 247
- Community 248
- Community 249
- Community 250
- Community 251
- Community 252
- Community 253
- Community 254
- Community 255
- Community 256
- Community 257
- Community 258
- Community 259
- Community 260
- Community 261
- Community 262
- Community 263
- Community 264
- Community 265
- Community 266
- Community 267
- Community 268
- Community 269
- Community 270
- Community 271
- Community 272
- Community 273
- Community 274
- Community 275
- Community 276
- Community 277
- Community 278
- Community 279
- Community 280
- Community 281
- Community 282
- Community 284
- Community 285
- Community 287
- Community 288
- Community 289
- Community 290
- Community 291
- Community 292
- Community 293
- Community 294
- Community 295
- Community 299

## God Nodes (most connected - your core abstractions)
1. `Notice()` - 218 edges
2. `Button()` - 209 edges
3. `useErrorText()` - 181 edges
4. `useDisplay()` - 168 edges
5. `drizzle-orm` - 162 edges
6. `unwrap()` - 145 edges
7. `Muted()` - 143 edges
8. `DiveStore` - 139 edges
9. `createTestDatabase()` - 121 edges
10. `TestDatabase` - 120 edges

## Surprising Connections (you probably didn't know these)
- `typescript@7.0.2` --declares--> `typescript`  [EXTRACTED]
  apps/server/package.json → package.json
- `typescript@7.0.2` --declares--> `typescript`  [EXTRACTED]
  apps/web/package.json → package.json
- `typescript@5.9.3` --declares--> `typescript`  [EXTRACTED]
  packages/api-client/package.json → package.json
- `RepositoryHarness` --calls--> `LogbookRepository`  [INFERRED]
  apps/android/shared/src/commonTest/kotlin/dev/divehub/shared/logbook/LogbookTest.kt → apps/android/shared/src/commonMain/kotlin/dev/divehub/shared/logbook/LogbookRepository.kt
- `ScanReplayTest` --calls--> `WriteQueue`  [INFERRED]
  apps/android/shared/src/jvmTest/kotlin/dev/divehub/shared/write/ScanReplayTest.kt → apps/android/shared/src/commonMain/kotlin/dev/divehub/shared/write/WriteQueue.kt

## Import Cycles
- None detected.

## Communities (451 total, 195 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.02
Nodes (232): createAuth(), loadAuthSecret(), acquireAppLock(), APP_LOCK_DIR, APP_LOCK_HEARTBEAT_MS, APP_LOCK_NAME, APP_LOCK_STALE_MS, AppLock (+224 more)

### Community 1 - "Community 1"
Cohesion: 0.02
Nodes (209): FcmConfig, account, accountRelations, apikey, rateLimit, session, sessionRelations, ADR-0011 (+201 more)

### Community 2 - "Community 2"
Cohesion: 0.02
Nodes (246): uplot@^1.6.32, DiveView, cylinderCatalogueQuery(), ToolsPlan, ToolsPlanDiver, CylinderFields(), MATERIALS, ADR-0034 (+238 more)

### Community 3 - "Community 3"
Cohesion: 0.02
Nodes (192): Queryable, continuationAppend, device, diver, diverManagement, equipmentItem, LeadPlacement, logbookCheckAnswer (+184 more)

### Community 4 - "Community 4"
Cohesion: 0.04
Nodes (206): DeleteUserDialog(), Invite(), LinkToPassOn(), UserRow(), Accesses(), AiAccessSetting(), CreateAccess(), bodyWeightsQuery() (+198 more)

### Community 5 - "Community 5"
Cohesion: 0.03
Nodes (59): DangerButton(), FieldButton(), InkButton(), SecondaryButton(), DiveRow(), Figures(), RowFacts(), EmptyState() (+51 more)

### Community 6 - "Community 6"
Cohesion: 0.03
Nodes (163): providerCylinderOf(), siteRef(), waitingOf(), leadTotalKg(), kindOfMode(), deviceDiver(), open(), close() (+155 more)

### Community 7 - "Community 7"
Cohesion: 0.03
Nodes (27): AppContainer, PreferencesPollingIntervalStore, MainActivity, followStoreWrites(), ScanErrors, SettingsQueueState, SettingsUiState, SettingsViewModel (+19 more)

### Community 8 - "Community 8"
Cohesion: 0.02
Nodes (130): VisibilityViewer, Assessment, FindingView, Row, ADR-0036, upload(), Accepted, Candidate (+122 more)

### Community 9 - "Community 9"
Cohesion: 0.03
Nodes (85): Section(), cylinderLine(), cylinderPressures(), Cylinders(), Direction, Back, Left, Right (+77 more)

### Community 10 - "Community 10"
Cohesion: 0.03
Nodes (135): replyCertificationError, STATUS, CertificationService, CertificationView, CertificationViewSchema, Day, ADR-0050, CardParams (+127 more)

### Community 11 - "Community 11"
Cohesion: 0.03
Nodes (127): diveSiteExternalId, DIVE_FIELDS, createSsiAdapter(), buddyListOf(), called(), confirmed(), keepRecord(), logbookOf() (+119 more)

### Community 12 - "Community 12"
Cohesion: 0.01
Nodes (141): AssessmentError, CHANNELS, requireManagedDive(), ADR-0036, actorType, aiAccessOutcome, backupRunKind, backupRunStatus (+133 more)

### Community 13 - "Community 13"
Cohesion: 0.03
Nodes (137): divesQuery(), DiveSummary, LogbookPage, PAGE_SIZE, pushRunActive(), pushRunBody(), PushRunChoices, PushRunPreview (+129 more)

### Community 14 - "Community 14"
Cohesion: 0.02
Nodes (128): CentreService, CentreRouteDeps, LEAD_PLACEMENTS, UTC_OFFSET_SOURCES, DiverService, CertificationHint, CertificationHintExpiry, DiveCertifications (+120 more)

### Community 15 - "Community 15"
Cohesion: 0.03
Nodes (125): label(), Me, AcceptedBuddySuggestionView, AnyLogbookCheck, BuddySuggestionOverlapView, BuddySuggestionPreviewView, buddySuggestionQuery(), buddySuggestionsQuery() (+117 more)

### Community 16 - "Community 16"
Cohesion: 0.03
Nodes (90): CylinderFields(), CylinderProblemText(), CylindersFields(), FieldPair(), GearEntryHeading(), GearNumberField(), LeadFields(), materialLabel() (+82 more)

### Community 17 - "Community 17"
Cohesion: 0.04
Nodes (126): EMPTY_SITE_IMPORT_COUNTS, ImportedValues, SiteImportCounts, SitePurgeProgress, SitePurgeResult, StoredConflictField, ADR-0021, ADR-0025 (+118 more)

### Community 18 - "Community 18"
Cohesion: 0.03
Nodes (118): AdminSettings(), ClientDiagnosticsSetting(), Invitations(), ProviderSiteData(), SiteDataPanel(), ADR-0012, ADR-0013, ADR-0030 (+110 more)

### Community 19 - "Community 19"
Cohesion: 0.03
Nodes (130): keys, buddiesForQuery(), buddiesQuery(), BuddyView, ConflictChoices, ConflictEntryView, ConflictFieldView, ConflictsOfConnection (+122 more)

### Community 20 - "Community 20"
Cohesion: 0.03
Nodes (110): CENTRE_SOURCE_NAME, CentreDisplayNames, CentreError, CentreExternalId, CentreSource, createCentreService(), holder(), liveSite() (+102 more)

### Community 21 - "Community 21"
Cohesion: 0.06
Nodes (13): DiveDetailScreen(), DiveDetailScreenshotTest, DiveViewCylindersItem, DiveViewCylindersItemGas, DiveViewLeadItem, DiveViewPosition, DiveViewRecordingsItemSummaryGasesItem, DiveViewSac (+5 more)

### Community 22 - "Community 22"
Cohesion: 0.06
Nodes (16): RevisionFollowTest, DiveViewSuitDraftSource, numberOrNull(), Dive, PendingWriteStatus, Awaiting, Conflicted, Failed (+8 more)

### Community 23 - "Community 23"
Cohesion: 0.03
Nodes (101): accountListEntry, diverExternalId, ParticipantRole, ProviderImportPlan, tidyName(), DiverDetails, foldName(), nameDiffers() (+93 more)

### Community 24 - "Community 24"
Cohesion: 0.04
Nodes (106): BottomTime, bottomTime(), BottomTimeInput, Limit, ADR-0032, ADR-0033, ADR-0071, ambientPressureBar() (+98 more)

### Community 25 - "Community 25"
Cohesion: 0.05
Nodes (77): Formats, formatSyncTime(), GasPlanRoute(), GasPlanScreen(), PlanAnswer(), PlanBody(), PlanDiverCard(), PlanDiverResult() (+69 more)

### Community 26 - "Community 26"
Cohesion: 0.03
Nodes (91): BackupServiceDeps, Db, PurgeReferencedSite, ComputerChoice, DiveImportMode, DiveKind, importOriginal, ImportOutcome (+83 more)

### Community 27 - "Community 27"
Cohesion: 0.02
Nodes (92): CertificationAccount, CertificationProviders, RemoteCertification, ADR-0050, ADR-0053, CERTIFICATION_IMAGE_ATTEMPTS, CERTIFICATION_IMAGE_TASK, CertificationError (+84 more)

### Community 28 - "Community 28"
Cohesion: 0.03
Nodes (90): Config, ImportArea, looksLikeZip(), coordinate(), createSsiSiteSource(), DEFAULT_SSI_SITES_URL, parseSsiSites(), sitesJson() (+82 more)

### Community 29 - "Community 29"
Cohesion: 0.04
Nodes (99): assessmentQuery(), AssessmentView, DiveValues, OverridableField, revisionsQuery(), RevisionView, samplesQuery(), UtcOffsetSource (+91 more)

### Community 30 - "Community 30"
Cohesion: 0.03
Nodes (90): ARGON2ID, hashPassword(), MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH, ADR-0011, verifyPassword(), invitation, passwordReset (+82 more)

### Community 31 - "Community 31"
Cohesion: 0.04
Nodes (17): CountingDispatcher, LogbookViewModelTest, DiveListView, DiveListViewDivesItem, DiveListViewDivesItemGasesItem, DiveListViewDivesItemParticipantsItem, DiveListViewDivesItemSite, DiveListViewTotals (+9 more)

### Community 32 - "Community 32"
Cohesion: 0.06
Nodes (5): Spacing, SectionTest, LoadingScreenshotTest, DiveViewFromRecording, DiveViewFromRecordingStartsAt

### Community 33 - "Community 33"
Cohesion: 0.03
Nodes (82): createGarminAdapter(), called(), tokenOf(), withToken(), DEFAULT_PAUSE_MS, GARMIN_KEY_PAGE, garminCapabilities(), providerError() (+74 more)

### Community 34 - "Community 34"
Cohesion: 0.04
Nodes (33): rememberReducedMotion(), rememberSkeletonAlpha(), SkeletonBar(), AvatarCircle(), Error(), FilterAction(), Filters(), FilterSheet() (+25 more)

### Community 35 - "Community 35"
Cohesion: 0.09
Nodes (6): DiveEditScreenshotTest, DiveViewParticipantsItem, DiveEditSuit, toDraft(), pressureSeriesOptions(), DiveEditDraftTest

### Community 36 - "Community 36"
Cohesion: 0.03
Nodes (95): @modelcontextprotocol/server@^2.3.1, aiAccessLog, aiAccessSetting, AccessRefusal, AI_ACCESS_SCOPES, AiAccessError, AiAccessScope, AiAccessService (+87 more)

### Community 37 - "Community 37"
Cohesion: 0.04
Nodes (20): AndroidDiveStore, SettingsDiagnosticsState, FakeDiagnostics, SettingsViewModelTest, ApiClientDiagnosticsPostRequest, ApiClientDiagnosticsPostRequestClient, ApiClientDiagnosticsPostRequestEntriesItem, DiagnosticHygiene (+12 more)

### Community 38 - "Community 38"
Cohesion: 0.04
Nodes (96): agreeInDepthAndDuration(), CheckedDive, DeletableDive, findChecks(), followsSoon(), inChains(), LOGBOOK_CHECK_RULES, LOGBOOK_CHECKS_VERSION (+88 more)

### Community 39 - "Community 39"
Cohesion: 0.04
Nodes (75): equipmentDueQuery(), CodeFigure(), DiveCodes(), showDiveCodes(), ADR-0043, EquipmentDueNotice(), ADR-0034, avatarTone() (+67 more)

### Community 40 - "Community 40"
Cohesion: 0.03
Nodes (79): BillingLog, createBillingService(), ADR-0013, ADR-0092, createStripeClient(), post(), isObject(), reasonOf() (+71 more)

### Community 41 - "Community 41"
Cohesion: 0.04
Nodes (84): ConnectionRow, providerLease, WaitingPushOptions, createEntitlementService(), EntitlementService, isEntitled(), PlanSummary, PRO_OFFER (+76 more)

### Community 42 - "Community 42"
Cohesion: 0.04
Nodes (28): DiveEditUiState, DiveEditViewModel, DiverChoice, DiverSearchState, EditSource, Failed, Found, Idle (+20 more)

### Community 43 - "Community 43"
Cohesion: 0.06
Nodes (79): ChangePassword(), DisplaySettings(), ReportProblemSettings(), SecuritySettings(), Sessions(), ADR-0080, useDescribeAgent(), authClient (+71 more)

### Community 44 - "Community 44"
Cohesion: 0.04
Nodes (48): GasPlanAnswer, ApiToolsGasPlanPost200Response, ApiToolsGasPlanPost200ResponseDiversItem, ApiToolsGasPlanPost200ResponseDiversItemRockBottomItem, ApiToolsGasPlanPost200ResponseDiversItemSacLpm, ApiToolsGasPlanPost200ResponseGas, ApiToolsGasPlanPost200ResponseRule, ApiToolsGasPlanPost200ResponseSegmentsItem (+40 more)

### Community 45 - "Community 45"
Cohesion: 0.05
Nodes (10): DiveStore, toBoolean(), toLong(), toModel(), Recording, SyncCheckpoint, PendingWriteQueue, queuedProfileCheckpoint() (+2 more)

### Community 46 - "Community 46"
Cohesion: 0.04
Nodes (75): AscentBand, ascentBandsOf(), ascentRate(), assessProfile(), ceiling(), descentRate(), judgedParts(), lastMetres() (+67 more)

### Community 47 - "Community 47"
Cohesion: 0.06
Nodes (19): PushState, ConfigFailed, InitFailed, NoPlayServices, NotSignedIn, Off, PermissionMissing, Registered (+11 more)

### Community 48 - "Community 48"
Cohesion: 0.03
Nodes (72): AssessmentView, AssessmentRouteDeps, AssessmentViewSchema, FindingView, Rule, STATUS, toView(), ADR-0036 (+64 more)

### Community 49 - "Community 49"
Cohesion: 0.05
Nodes (27): DiveDetailViewModel, NeighboursRead, ProfileRead, LogbookUiState, LogbookViewModel, DiveRepository, neighboursPath(), countOf() (+19 more)

### Community 50 - "Community 50"
Cohesion: 0.04
Nodes (62): AssessmentService, BACKUP_RUN_TASK, BackupService, backupTask(), ADR-0069, providerGoneDive, PurgeService, EXPIRE_WAITING_IMPORTS_TASK (+54 more)

### Community 51 - "Community 51"
Cohesion: 0.07
Nodes (24): QuietButton(), ChangesList(), ConflictChoice(), ConflictEntry(), ConflictsRoute(), ConflictsScreen(), diveTitle(), FieldDecision() (+16 more)

### Community 52 - "Community 52"
Cohesion: 0.09
Nodes (72): AppDeps, buildApp(), Server, ADR-0014, ADR-0035, ADR-0066, ADR-0076, ADR-0089 (+64 more)

### Community 53 - "Community 53"
Cohesion: 0.04
Nodes (72): centreQuery(), Position, purgeRunning(), running(), SiteImportArea, siteImportsQuery(), SiteImportView, sitePurgesQuery() (+64 more)

### Community 54 - "Community 54"
Cohesion: 0.04
Nodes (15): KeystoreTokenStore, PreferencesCachedMeStore, PreferencesInstanceUrlStore, UserCacheStore, FakeCachedMe, FakeInstances, SettingsRepository, CachedMeStore (+7 more)

### Community 55 - "Community 55"
Cohesion: 0.04
Nodes (67): pushRunItem, PushRunLeftOut, asksFor(), DIVE_ONLY, DiveListFilter, diveListFilter(), DiveOnly, FINDINGS_SHOWN (+59 more)

### Community 56 - "Community 56"
Cohesion: 0.09
Nodes (3): LogbookScreenshotTest, LogbookScreenTest, DiveListViewCounts

### Community 57 - "Community 57"
Cohesion: 0.04
Nodes (70): SUIT_TYPES, WEIGHTING_FELT, downsampleMinMax(), buddiesOf(), BuddySearch, count(), DIVE_COLUMNS, DIVE_FROM (+62 more)

### Community 58 - "Community 58"
Cohesion: 0.04
Nodes (51): diveLease, providerConflict, push, pushRun, waitingPush, kept(), PURGE_AFTER_DAYS, ADR-0072 (+43 more)

### Community 59 - "Community 59"
Cohesion: 0.06
Nodes (68): ANDROID_UI, AREAS, baseCandidates(), carryPassed(), changedSince(), chooseBase(), clearFailed(), clearPassed() (+60 more)

### Community 60 - "Community 60"
Cohesion: 0.09
Nodes (11): FakeCache, FakeCachedMe, FakeInstances, FakeQueue, FakeTokens, Harness, json(), SessionRepositoryTest (+3 more)

### Community 61 - "Community 61"
Cohesion: 0.06
Nodes (45): appliedMigrationHead(), BufferedLog, LOG_BUFFER_CAPACITY_BYTES, LOG_BUFFER_CAPACITY_ENTRIES, LogBufferStats, LogRingBuffer, LogRingBufferOptions, DENIED_KEY_PARTS (+37 more)

### Community 62 - "Community 62"
Cohesion: 0.05
Nodes (42): captureDiagnostic(), captureError(), cleanContext(), clearDiagnostics(), CLIENT_NAME, CLIENT_VERSION, DiagnosticEntry, diagnosticFromError() (+34 more)

### Community 63 - "Community 63"
Cohesion: 0.09
Nodes (62): processRuns(), browserPresent(), inspectDatabase(), launchBrowser(), androidGradle(), androidJava(), androidMemory(), androidPart() (+54 more)

### Community 64 - "Community 64"
Cohesion: 0.04
Nodes (56): billingHeaders, ADR-0087, headers, ADR-0030, globalSetup(), ADR-0023, ADR-0088, AiAccess (+48 more)

### Community 65 - "Community 65"
Cohesion: 0.07
Nodes (9): DiveHubTopBar(), titleLineHeight(), TitleSkeleton(), CameraChrome, DiveHubColors, DiveHubTheme(), isDarkScheme(), DiveHubTopBarTest (+1 more)

### Community 66 - "Community 66"
Cohesion: 0.08
Nodes (5): DiveDetailViewModelTest, GatedDispatcher, DiveEditViewModelTest, FakeSearch, FoundDiver

### Community 67 - "Community 67"
Cohesion: 0.05
Nodes (12): findActivity(), CameraFailure, cameraFailure(), Blocked, Busy, Missing, CameraScanner(), CameraScannerFrame() (+4 more)

### Community 68 - "Community 68"
Cohesion: 0.07
Nodes (61): Answer, answer(), baseFrom(), BodyWeight, Confidence, high, low, medium (+53 more)

### Community 69 - "Community 69"
Cohesion: 0.07
Nodes (14): Missing(), LeadAnswer, LeadCylinderInput, LeadInputs, PersonalizedScreenshotTest, ApiDiversIdLeadEstimateGet200Response, ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem, ApiDiversIdLeadEstimateGet200ResponseBasis (+6 more)

### Community 70 - "Community 70"
Cohesion: 0.12
Nodes (24): Body, BrokenBody, detailJson(), diveDetailsPage(), diveIdOf(), diveListItem(), divePage(), diverJson() (+16 more)

### Community 71 - "Community 71"
Cohesion: 0.06
Nodes (43): SsiClient, buildDeleteRecord(), DiveForSsi, writableRecord(), BuddySaved, deleteTestDive(), ClearChecks, clearDive() (+35 more)

### Community 72 - "Community 72"
Cohesion: 0.06
Nodes (9): MainViewModel, Unreachable, IntHolder, MainViewModelPendingWarningTest, WarningCache, WarningCachedMe, WarningInstances, WarningQueue (+1 more)

### Community 73 - "Community 73"
Cohesion: 0.12
Nodes (10): LiveHints, FeedEntry, RefreshData, refreshDetailJson(), refreshDiveListItem(), refreshDiverJson(), refreshRecordingJson(), refreshSiteJson() (+2 more)

### Community 74 - "Community 74"
Cohesion: 0.04
Nodes (55): EquipmentService, RecordInput, ScheduleInput, DiveGearItemViewSchema, DiveGearViewSchema, DueState, EquipmentDetailViewSchema, EquipmentDueViewSchema (+47 more)

### Community 75 - "Community 75"
Cohesion: 0.09
Nodes (30): BottomTime, bottomTime(), BottomTimeCylinder, BottomTimeInput, BottomTimeLimit, gas, ndl, oxygen (+22 more)

### Community 76 - "Community 76"
Cohesion: 0.06
Nodes (47): RequirementView, ExternalIdView, useAddressSearch(), holdLeave(), mayLeave(), useLeaveGuard(), needsOsmAttribution(), siteOrigin() (+39 more)

### Community 77 - "Community 77"
Cohesion: 0.05
Nodes (13): ApiDiverBodyWeightsGet200ResponseItem, ApiDiversFromCodePostRequest, ApiMeGet200ResponseBilling, ApiMeGet200ResponseOwnDiver, ApiToolsBottomTimeGet200ResponseResidualN2, ApiVerificationCodesReadPostRequest, CentreView, CentreViewExternalIdsItem (+5 more)

### Community 78 - "Community 78"
Cohesion: 0.07
Nodes (17): ApiMeGet200Response, ApiMeGet200ResponsePreferences, UserView, InstanceUrl, HealthView, InstanceProbeResult, Loading, PendingChanges (+9 more)

### Community 79 - "Community 79"
Cohesion: 0.11
Nodes (5): Complete, SessionEnded, Stopped, SyncEngine, SyncResult

### Community 80 - "Community 80"
Cohesion: 0.10
Nodes (40): ambientPressureBar(), bestMixPercent(), Conditions, depthOfPressure(), eadMetres(), endMetres(), GasMix, isHypoxic() (+32 more)

### Community 81 - "Community 81"
Cohesion: 0.06
Nodes (5): QrImageDecoder, LauncherIconTest, SplashTheme, SplashThemeTest, QrImageDecoderTest

### Community 82 - "Community 82"
Cohesion: 0.06
Nodes (40): createServer(), auth, PROBLEMS, fingerprint(), out, services, createSecretBox(), parseEncryptionKey() (+32 more)

### Community 83 - "Community 83"
Cohesion: 0.05
Nodes (39): AcceptedConsent, CONSENT_VERSIONS, ConsentKind, consentOf(), isObject(), EmailConfig, loadConfig(), readBillingConfig() (+31 more)

### Community 84 - "Community 84"
Cohesion: 0.07
Nodes (8): ApiClient, ApiErrorBody, WriteCapability, ApiClientTest, DiverSearchTest, json(), SearchHarness, WriteCapabilityTest

### Community 85 - "Community 85"
Cohesion: 0.05
Nodes (43): AIR, compressibility(), Cubic, HE, minusOne(), N2, O2, pressureForLitres() (+35 more)

### Community 86 - "Community 86"
Cohesion: 0.07
Nodes (47): diveModeOfSsi(), keepTraining(), ssiDiveType(), ssiInteger(), ADR-0057, asNumber(), asText(), buildCreateRecord() (+39 more)

### Community 87 - "Community 87"
Cohesion: 0.09
Nodes (48): devicesQuery(), DiveGearItemView, diveGearQuery(), DiveGearView, EquipmentCategory, EquipmentDetailView, EquipmentDueView, equipmentItemQuery() (+40 more)

### Community 88 - "Community 88"
Cohesion: 0.07
Nodes (24): LeadEstimateUiState, LeadEstimateViewModel, CylinderMaterial, aluminium, carbon, steel, EstimateDiveCylinder, SuitUndergarment (+16 more)

### Community 89 - "Community 89"
Cohesion: 0.05
Nodes (44): headers, ADR-0035, AREA_OF, areaOf(), areas, capture(), findings, headers (+36 more)

### Community 90 - "Community 90"
Cohesion: 0.06
Nodes (37): ADR-0051, ADR-0047, clearPushRuns(), clearQueue(), connectSsi(), deletableDive(), expireSsiTokens(), fetchState() (+29 more)

### Community 91 - "Community 91"
Cohesion: 0.04
Nodes (48): depends_on, environment, image, ports, restart, volumes, condition, environment (+40 more)

### Community 92 - "Community 92"
Cohesion: 0.06
Nodes (6): DiveHubApplication, DiveHubMessagingService, PushWorker, SyncWorker, WorkManagerPeriodicSync, PeriodicSyncScheduler

### Community 93 - "Community 93"
Cohesion: 0.08
Nodes (43): NoFly, getDiverLoadings, DEFAULT_GF_HIGH, residualSeedOf(), depthSamples(), DiverDiveRows, diverDiveRows(), DiveRow (+35 more)

### Community 94 - "Community 94"
Cohesion: 0.07
Nodes (26): headers, ADR-0043, ADR-0080, ADR-0016, ADR-0071, ADR-0062, ADR-0042, ADR-0021 (+18 more)

### Community 95 - "Community 95"
Cohesion: 0.05
Nodes (38): SUIT_UNDERGARMENTS, CertificationSummary, DiverCertifications, NO_CERTIFICATIONS, ADR-0050, ADR-0053, replyDiverError, STATUS (+30 more)

### Community 96 - "Community 96"
Cohesion: 0.08
Nodes (36): BottomTimeQuery, diverLogbook(), planBottomTime(), Source, ADR-0032, ADR-0033, ADR-0071, DEFAULT_PPO2 (+28 more)

### Community 97 - "Community 97"
Cohesion: 0.07
Nodes (31): headers, ADR-0031, diveWith(), ADR-0028, ADR-0043, buddySite(), Dive, OTHER (+23 more)

### Community 98 - "Community 98"
Cohesion: 0.09
Nodes (12): gasPlanAnswer(), GasPlanDiverInput, GasPlanDiverInputValues, GasPlanInputs, GasPlanLevelInput, GasPlanViewModel, number(), Answers (+4 more)

### Community 99 - "Community 99"
Cohesion: 0.04
Nodes (44): env, runs-on, services, steps, timeout-minutes, concurrency, cancel-in-progress, group (+36 more)

### Community 100 - "Community 100"
Cohesion: 0.08
Nodes (12): ApiToolsBottomTimeGet200Response, ApiToolsBottomTimeGet200ResponseGas, ApiToolsBottomTimeGet200ResponseLimits, ApiToolsBottomTimeGet200ResponseUsed, ApiToolsBottomTimeGet200ResponseUsedAltitudeM, ApiToolsBottomTimeGet200ResponseUsedGasRule, ApiToolsBottomTimeGet200ResponseUsedGasRuleValue, ApiToolsBottomTimeGet200ResponseUsedGfHigh (+4 more)

### Community 101 - "Community 101"
Cohesion: 0.06
Nodes (41): Change(), Changes(), historyRoute, Made(), REVISION_CAUSES, PositionSchema, AdoptBody, Country (+33 more)

### Community 103 - "Community 103"
Cohesion: 0.05
Nodes (42): components, $defs, operations, paths, ADR-0014, ADR-0020, ADR-0022, ADR-0024 (+34 more)

### Community 104 - "Community 104"
Cohesion: 0.09
Nodes (16): LogbookPaging, AscentBand, SketchCurve, SketchGeometry, sketchGeometry(), SketchPoint, SketchProfile, sketchScale() (+8 more)

### Community 105 - "Community 105"
Cohesion: 0.07
Nodes (35): JOINT_FILL_FIELDS, SUGGESTION_STATUSES, DiveProfileView, DiveProfileViewSchema, ADR-0041, OfferRouteDeps, STATUS, ADR-0070 (+27 more)

### Community 106 - "Community 106"
Cohesion: 0.14
Nodes (3): PendingWrite, ScanResult, WriteQueue

### Community 107 - "Community 107"
Cohesion: 0.10
Nodes (12): ApiDiversIdLoadingsGet200Response, ApiDiversIdLoadingsGet200ResponseBasis, ApiDiversIdLoadingsGet200ResponseCns, ApiDiversIdLoadingsGet200ResponseN2, ApiDiversIdLoadingsGet200ResponseNoFly, ApiDiversIdLoadingsGet200ResponseNoFlySource, ApiDiversIdLoadingsGet200ResponseOtu, cnsDecayed() (+4 more)

### Community 108 - "Community 108"
Cohesion: 0.10
Nodes (9): Applied, Conflicted, Dropped, EntryOutcome, Failed, RetryLater, SessionEnded, WriteConflict (+1 more)

### Community 109 - "Community 109"
Cohesion: 0.17
Nodes (37): withBuddies(), APP_KEYS, appRow(), byId(), changedKeys(), deleteTestEntries(), entryNamed(), flag() (+29 more)

### Community 110 - "Community 110"
Cohesion: 0.06
Nodes (37): concurrency, cancel-in-progress, group, if, runs-on, steps, timeout-minutes, jobs (+29 more)

### Community 111 - "Community 111"
Cohesion: 0.08
Nodes (34): args, browser, browserFailed(), browserListStep(), browserSteps(), byHand(), CACHE, code (+26 more)

### Community 113 - "Community 113"
Cohesion: 0.07
Nodes (32): CENTRE_SOURCES, CentreView, CentreViewSchema, Row, Source, toCentreView(), ADR-0043, CentreChanged (+24 more)

### Community 114 - "Community 114"
Cohesion: 0.11
Nodes (3): SettingsRouteTest, WritesViewModelTest, WriteQueueSnapshot

### Community 115 - "Community 115"
Cohesion: 0.17
Nodes (13): DiveDetailText, conflictCylindersText(), conflictCylinderText(), conflictFeedbackText(), conflictFieldLabel(), conflictFieldValue(), conflictLeadText(), conflictStartText() (+5 more)

### Community 116 - "Community 116"
Cohesion: 0.11
Nodes (8): AppNavHost(), AppScreens, clearSavedTabStates(), isShowing(), leaveDiveForLogbook(), MainShell(), navigateToTab(), tabOf()

### Community 117 - "Community 117"
Cohesion: 0.11
Nodes (28): bar(), celsius(), Context, contextOf(), declaredTankDataOf(), Dialect, DIVE_MODES, divesOf() (+20 more)

### Community 118 - "Community 118"
Cohesion: 0.13
Nodes (34): DEFAULT_SSI_URL, acceptedFormat(), Answer, Ask, dateTime(), deleteAndCheck(), describe(), findNewId() (+26 more)

### Community 119 - "Community 119"
Cohesion: 0.22
Nodes (9): leadAnswer(), EstimateCylinder, PlannedConditions, Suit, assemblePersonalizedSources(), epochMs(), gasOf(), leadEstimate() (+1 more)

### Community 120 - "Community 120"
Cohesion: 0.08
Nodes (16): HINT_CHANNEL, createHub(), HEARTBEAT_MS, LiveHub, MAX_STREAMS_PER_USER, ADR-0066, createListener(), connect() (+8 more)

### Community 121 - "Community 121"
Cohesion: 0.13
Nodes (31): importsQuery(), Logbook(), ImportContext, ImportFilesButton(), ImportHistory(), ImportList(), ImportNotices(), ImportPanel() (+23 more)

### Community 122 - "Community 122"
Cohesion: 0.11
Nodes (4): FakeCache, FakeInstances, FakeTokens, MainViewModelTest

### Community 123 - "Community 123"
Cohesion: 0.13
Nodes (7): GateCachedMe, GateCall, GateClient, GateInstances, GateServer, GateTokens, WriteExitGateTest

### Community 124 - "Community 124"
Cohesion: 0.08
Nodes (27): computerEventOf(), ADR-0036, CIRCUIT, circuitFromFit, computerEventFromFit(), DECO_MODEL, decoModelFromFit, DIVE_ALERT (+19 more)

### Community 125 - "Community 125"
Cohesion: 0.09
Nodes (8): ApiDiveSitesGet200Response, SiteView, SiteViewExternalIdsItem, SiteViewExternalIdsItemAttribution, SiteViewExternalIdsItemOffered, SiteViewExternalIdsItemOfferedPosition, SiteViewExternalIdsItemPrivateTo, SiteViewPosition

### Community 126 - "Community 126"
Cohesion: 0.12
Nodes (8): InstanceProbeTest, json(), probe(), ProbeCache, ProbeCachedMe, ProbeInstances, probeRepository(), ProbeTokens

### Community 127 - "Community 127"
Cohesion: 0.14
Nodes (27): DiveOrigin, asBool(), DIVE_ROW, SENT_KEYS, SsiValueType, ADR-0027, aboveZero(), cylinderOf() (+19 more)

### Community 128 - "Community 128"
Cohesion: 0.06
Nodes (19): addedTotal, bands, bc, br, bt, carryTotal, files, fmt() (+11 more)

### Community 129 - "Community 129"
Cohesion: 0.18
Nodes (3): FakeFirebase, PushControllerTest, RecordingDiagnostics

### Community 130 - "Community 130"
Cohesion: 0.20
Nodes (4): DiveMergeTest, diveObject(), participant(), participants()

### Community 131 - "Community 131"
Cohesion: 0.09
Nodes (29): devDependencies, axe-core@^4.13.0, @axe-core/playwright@^4.13.0, jsdom@^30.1.3, @playwright/cli@^0.1.22, playwright-core@^1.63.0, @playwright/test@^1.63.0, @testing-library/dom@^10.4.2 (+21 more)

### Community 132 - "Community 132"
Cohesion: 0.12
Nodes (26): REPO_MAP_STALE, byText(), checkRepoMap(), definitionsOf(), generateRepoMap(), isDeclaredName(), KIND_WEIGHT, localNamesOf() (+18 more)

### Community 133 - "Community 133"
Cohesion: 0.13
Nodes (16): DiveHubApp(), DiveHubScreens, ErrorText(), Gate(), InstanceForm(), InstanceStatus(), LoadingScreen(), PasswordField() (+8 more)

### Community 134 - "Community 134"
Cohesion: 0.10
Nodes (7): ToolPage, Gas, Index, Lead, Loadings, Plan, FakeScreens

### Community 136 - "Community 136"
Cohesion: 0.13
Nodes (11): WriteDrain, Drained, Empty, Stopped, WriteReplayResult, SyncDrainTest, WriteDrain, WriteDrain (+3 more)

### Community 137 - "Community 137"
Cohesion: 0.18
Nodes (10): Body, buddyAnswer(), centreAnswer(), centreView(), diverView(), Offline, ScanCall, ScanHarness (+2 more)

### Community 138 - "Community 138"
Cohesion: 0.09
Nodes (26): devDependencies, auth@1.7.7, drizzle-kit@^0.31.11, @garmin/fitsdk@^21.217.0, @modelcontextprotocol/client@^2.3.1, tsup@^8.5.1, tsx@^4.23.15, @types/node@^22.20.4 (+18 more)

### Community 139 - "Community 139"
Cohesion: 0.08
Nodes (23): DELETE_QUIET_MS, Candidate, Deleted, DiveView, Outcome, ADR-0038, Candidate, Check (+15 more)

### Community 140 - "Community 140"
Cohesion: 0.11
Nodes (7): ConnectionView, ConnectionViewDiveImport, ConnectionViewDiveNumbers, ConnectionViewLastFetch, ConnectionViewOffers, ConnectionViewOffersOffer, ConnectionViewWaiting

### Community 141 - "Community 141"
Cohesion: 0.11
Nodes (7): ProviderSummaryData, ProviderSummaryDataBuddies, ProviderSummaryDataBuddiesImport, ProviderSummaryDataCertifications, ProviderSummaryDataCertificationsImport, ProviderSummaryDataDiveSites, ProviderSummaryDataDiveSitesImport

### Community 142 - "Community 142"
Cohesion: 0.11
Nodes (24): date(), FitAdapter, FitMessage, FitMessages, GARMIN_PRODUCTS, num(), parseWithFitFileParser(), position() (+16 more)

### Community 143 - "Community 143"
Cohesion: 0.10
Nodes (22): ADR-0036, ADR-0063, diveRow(), rowOf(), ADR-0026, ADR-0048, ADR-0038, ADR-0048 (+14 more)

### Community 144 - "Community 144"
Cohesion: 0.17
Nodes (26): ADR-0060, className(), escape(), fileFor(), flattenSchema(), generateModels(), registerClass(), registerUnionClass() (+18 more)

### Community 145 - "Community 145"
Cohesion: 0.16
Nodes (3): FirebaseRuntime, hasPlayServices(), FirebaseRuntimeTest

### Community 147 - "Community 147"
Cohesion: 0.13
Nodes (22): addMonths(), CountDue, countReason(), dimensionState(), divesLeft(), divesReached(), DueInput, DueSchedule (+14 more)

### Community 148 - "Community 148"
Cohesion: 0.09
Nodes (19): Cylinder, Dive, getDive(), headers, setCylinders(), ADR-0045, getDive(), headers (+11 more)

### Community 149 - "Community 149"
Cohesion: 0.14
Nodes (24): input, ADR-0039, path, targets, baselineEntries(), baselineGrowth(), BASELINES, LINT_CONFIG (+16 more)

### Community 151 - "Community 151"
Cohesion: 0.20
Nodes (8): DiveViewRecordingsItemSummary, summaryOf(), assembleToolSources(), epochMs(), recentDiveEnd(), sacOf(), summaryOf(), ToolSourcesStoreTest

### Community 152 - "Community 152"
Cohesion: 0.17
Nodes (20): invoiceMetadataOwner(), invoicePeriodEnd(), invoiceSubscriptionId(), isObject(), LifecycleEvent, ParsedSubscription, parseLifecycle(), parsePaymentFailed() (+12 more)

### Community 153 - "Community 153"
Cohesion: 0.14
Nodes (21): FcmServiceAccount, accessToken(), detailsSayGone(), FcmProviderOptions, Fetch, goneCode(), isObject(), pemOf() (+13 more)

### Community 154 - "Community 154"
Cohesion: 0.12
Nodes (22): equipmentUse, DiveGear, GearItem, ItemDetailView, ItemEdit, ItemInput, ItemRow, ItemView (+14 more)

### Community 155 - "Community 155"
Cohesion: 0.10
Nodes (21): siteImportStatus, PROBLEM_CODES, Area, Counts, countsOf(), Latitude, Longitude, SiteImportView (+13 more)

### Community 156 - "Community 156"
Cohesion: 0.08
Nodes (24): concurrency, cancel-in-progress, group, jobs, map, permissions, runs-on, steps (+16 more)

### Community 157 - "Community 157"
Cohesion: 0.12
Nodes (10): Acquired, asTokenResult(), Failed, FirebaseStart, NoConfig, NoPlayServices, NotReady, PushFirebase (+2 more)

### Community 159 - "Community 159"
Cohesion: 0.21
Nodes (4): GasPlanScreenshotTest, GasPlanToolDiver, GasPlanToolInput, GasPlanToolLevel

### Community 161 - "Community 161"
Cohesion: 0.13
Nodes (6): DeletedDivesPage, DeletedDivesPageDivesItem, DeletedDivesPageDivesItemSite, DeletedDivesPageDivesItemStillAtItem, DeletedDivesPageStillAtItem, WaitingPushView

### Community 162 - "Community 162"
Cohesion: 0.17
Nodes (7): Connected, Hint, HintFrame, LiveEvent, LiveHint, SseLiveHints, LiveHintsTest

### Community 163 - "Community 163"
Cohesion: 0.24
Nodes (6): Body, Call, Harness, Offline, Reply, WriteReplayerTest

### Community 164 - "Community 164"
Cohesion: 0.13
Nodes (21): createAssessmentService(), assessRows(), readSeries(), refreshDiver(), replaceFindings(), isRule(), read(), same() (+13 more)

### Community 165 - "Community 165"
Cohesion: 0.12
Nodes (22): answer(), CylinderTerm, detail(), EMPTY_BUOYANCY_POINTS, inUnit(), roundedTotal(), roundTo(), RULE_CYLINDER (+14 more)

### Community 166 - "Community 166"
Cohesion: 0.17
Nodes (21): build(), byId(), callersOf(), dependentsOf(), fileNode(), git(), GRAPH, metaFor() (+13 more)

### Community 170 - "Community 170"
Cohesion: 0.23
Nodes (5): Body, ConflictCall, ConflictHarness, ConflictReply, WriteConflictResolutionTest

### Community 171 - "Community 171"
Cohesion: 0.09
Nodes (23): dependencies, @better-auth/api-key@1.7.7, drizzle-orm@^0.45.3, fastify@^5.12.5, @fastify/multipart@^10.1.2, @fastify/static@^10.1.5, @fastify/swagger@^9.9.1, @fastify/type-provider-typebox@^6.1.0 (+15 more)

### Community 172 - "Community 172"
Cohesion: 0.15
Nodes (22): EquipmentError, checkCost(), checkDates(), checkWindow(), createEquipmentService(), assemble(), checkResets(), checkSchedule() (+14 more)

### Community 173 - "Community 173"
Cohesion: 0.09
Nodes (20): compilerOptions, types, extends, include, compilerOptions, allowImportingTsExtensions, jsx, lib (+12 more)

### Community 174 - "Community 174"
Cohesion: 0.14
Nodes (4): FakeCachedMe, FakeInstances, FakeTokens, SyncAuthTest

### Community 178 - "Community 178"
Cohesion: 0.15
Nodes (16): AuthOptions, ADR-0012, MailMessage, MailProvider, ADR-0053, day(), invitationMail(), InvitationMailInput (+8 more)

### Community 179 - "Community 179"
Cohesion: 0.14
Nodes (17): createFileFormats(), createFitAdapter(), looksLikeFit(), createSuuntoJsonAdapter(), looksLikeSuuntoJson(), ADR-0037, createUddfAdapter(), looksLikeUddf() (+9 more)

### Community 180 - "Community 180"
Cohesion: 0.13
Nodes (19): ADR-0023, devDependencies, dependency-cruiser@18.7.0, eslint@10.13.0, @eslint/js@10.0.1, eslint-plugin-sonarjs@4.2.2, typescript@6.0.3, typescript-eslint@8.72.0 (+11 more)

### Community 181 - "Community 181"
Cohesion: 0.15
Nodes (5): ApiToolsGasGet200Response, ApiToolsGasGet200ResponseAtDepth, ApiToolsGasGet200ResponseConditions, ApiToolsGasGet200ResponseGas, ApiToolsGasGet200ResponsePpO2Limits

### Community 182 - "Community 182"
Cohesion: 0.15
Nodes (5): ProviderSummaryDataDives, ProviderSummaryDataDivesExport, ProviderSummaryDataDivesExportNumbers, ProviderSummaryDataDivesExportRequirementsItem, ProviderSummaryDataDivesImport

### Community 184 - "Community 184"
Cohesion: 0.23
Nodes (9): decode(), ENTITIES, localName(), Open, parseXml(), Reader, ADR-0003, XmlElement (+1 more)

### Community 185 - "Community 185"
Cohesion: 0.15
Nodes (18): ProviderStatusView, copyKey(), DeleteChoice, deletionState(), JustDeleted, keepCopies(), listeners, parseKeptCopies() (+10 more)

### Community 186 - "Community 186"
Cohesion: 0.10
Nodes (16): StrayOverride, english, flatten(), Tree, ADR-0014, ADR-0028, ADR-0029, ADR-0032 (+8 more)

### Community 187 - "Community 187"
Cohesion: 0.11
Nodes (15): ADR-0054, baselineSize(), cycleEdges(), days, hotspots(), lines, ADR-0039, ADR-0053 (+7 more)

### Community 188 - "Community 188"
Cohesion: 0.20
Nodes (17): git(), describeAttempt(), eachSpec(), failedTestsFromReport(), flakyTestsFromReport(), localTime(), REPORT, appendRun() (+9 more)

### Community 190 - "Community 190"
Cohesion: 0.16
Nodes (17): Body, Hold, Offline, refreshDeletedJson(), refreshDivePage(), refreshFeedPage(), RefreshHarness, refreshJson() (+9 more)

### Community 191 - "Community 191"
Cohesion: 0.11
Nodes (19): better-auth@1.7.7, dependencies, better-auth@1.7.7, @dive-hub/api-client@workspace:*, @fontsource/poppins@^5.3.0, i18next@^26.4.2, @internationalized/date@^3.12.4, lucide-react@^1.51.0 (+11 more)

### Community 192 - "Community 192"
Cohesion: 0.16
Nodes (3): PushPreferences, ApiPushConfigGet200Response, ApiPushConfigGet200ResponseAndroid

### Community 193 - "Community 193"
Cohesion: 0.13
Nodes (17): typescript@7.0.2, typescript@7.0.2, typescript, dependencies, openapi-fetch@^0.17.0, devDependencies, openapi-typescript@^7.13.0, typescript@5.9.3 (+9 more)

### Community 194 - "Community 194"
Cohesion: 0.16
Nodes (13): BOM, Json, num(), obj(), positive(), scaled(), suuntoFitKey(), SuuntoJsonAdapter (+5 more)

### Community 195 - "Community 195"
Cohesion: 0.12
Nodes (16): PlanningService, BottomTimeQuery, BottomTimeView, Depth, Fraction, GasPlanBody, GasPlanView, GasQuery (+8 more)

### Community 196 - "Community 196"
Cohesion: 0.16
Nodes (14): execPnpm(), FORBIDDEN, isPermissive(), licenseProblems(), main(), ADR-0006, ADR-0086, PERMISSIVE (+6 more)

### Community 199 - "Community 199"
Cohesion: 0.23
Nodes (15): jsRound(), powInt(), roundTo(), Sac, SacCylinder, SacDive, SacMissing, cylinder_incomplete (+7 more)

### Community 200 - "Community 200"
Cohesion: 0.13
Nodes (14): AL80, asEstimateInput(), EstimateDiveCylinder, LEAD_CASES, leadInput(), LeadVectorInput, planOf(), STEEL_12 (+6 more)

### Community 201 - "Community 201"
Cohesion: 0.21
Nodes (14): clientVersionGate(), ADR-0076, ClientVersionRegistry, MIN_CLIENT_VERSIONS, MinClientVersion, ADR-0076, compareIdentifier(), compareNumeric() (+6 more)

### Community 202 - "Community 202"
Cohesion: 0.15
Nodes (10): androidVersionCode(), main(), ADR-0077, parseAndroidTag(), ADR-0077, rejected, script, ADR-0068 (+2 more)

### Community 203 - "Community 203"
Cohesion: 0.18
Nodes (12): killTree(), ADR-0023, runLanes(), runStep(), takeLock(), meeting(), ADR-0023, sleep() (+4 more)

### Community 205 - "Community 205"
Cohesion: 0.19
Nodes (4): DiveDetailsListView, DiveDetailsListViewCounts, DiveDetailsListViewMonthsItem, DiveDetailsListViewTotals

### Community 206 - "Community 206"
Cohesion: 0.19
Nodes (4): ProviderSummary, ProviderSummaryLimits, ProviderSummaryLimitsRun, ProviderSummarySignIn

### Community 207 - "Community 207"
Cohesion: 0.24
Nodes (15): apneaDive(), DATASET_KEYS, datasetSummary(), findIn(), finishValuesChecks(), GAS, minutes(), NEW_KEYS (+7 more)

### Community 208 - "Community 208"
Cohesion: 0.19
Nodes (15): accept(), addCentre(), addCrowd(), dataFile(), importEgypt(), makeLinks(), offerSsiData(), PreparedData (+7 more)

### Community 209 - "Community 209"
Cohesion: 0.15
Nodes (10): LoadingsView, CustomTypeOptions, i18next, resources, ADR-0014, LOADING_SOURCES, LoadingValues, ADR-0071 (+2 more)

### Community 210 - "Community 210"
Cohesion: 0.12
Nodes (15): environment, healthcheck, image, ports, volumes, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER (+7 more)

### Community 212 - "Community 212"
Cohesion: 0.27
Nodes (7): LeadInputTest, SuitType, drysuit, none, semidry, skin, wetsuit

### Community 213 - "Community 213"
Cohesion: 0.16
Nodes (14): serviceRecord, serviceRecordSchedule, serviceSchedule, ScheduleDue, DueEntry, ScheduleView, equipmentList(), EquipmentListFilter (+6 more)

### Community 214 - "Community 214"
Cohesion: 0.18
Nodes (15): baseFrom(), cylindersAtReserve(), densityRatio(), diveWeight(), emptyBuoyancyKg(), estimateLead(), median(), neededIn() (+7 more)

### Community 215 - "Community 215"
Cohesion: 0.21
Nodes (12): evaluateLeadVectorCase(), LEAD_VECTOR_KERNEL, leadVectorFile(), VECTOR_KERNELS, VectorFile, vectorFile(), assertMatch(), checkVectors() (+4 more)

### Community 216 - "Community 216"
Cohesion: 0.19
Nodes (11): decimal(), dive(), makeOceanicPlusUddf(), OCEANIC_DIVES, OceanicDive, site(), waypoint(), exported (+3 more)

### Community 217 - "Community 217"
Cohesion: 0.13
Nodes (6): FakeBroadcastChannel, FakeEventSource, Listener, locks, start(), ADR-0066

### Community 218 - "Community 218"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, env, RELEASE_TAG, jobs, publish, name (+6 more)

### Community 220 - "Community 220"
Cohesion: 0.27
Nodes (5): ApiVerificationCodesReadPost200Response, ApiVerificationCodesReadPost200ResponseCandidatesItem, ReadChange, ReadCode, ReadExisting

### Community 221 - "Community 221"
Cohesion: 0.18
Nodes (11): dayNumber(), enteredDecoFromNdl(), minNdlSeconds(), NoFly, NoFlyReason, decompression, several, single (+3 more)

### Community 222 - "Community 222"
Cohesion: 0.33
Nodes (4): ConflictField, DiveMerge, MergeOutcome, ParticipantsMergeOutcome

### Community 223 - "Community 223"
Cohesion: 0.22
Nodes (11): fromOsm(), fromSsi(), fromWd(), HOUSE_REEF, osm(), site(), ssi(), ADR-0021 (+3 more)

### Community 224 - "Community 224"
Cohesion: 0.14
Nodes (5): Dive, OTHER, ADR-0012, ADR-0023, ADR-0070

### Community 225 - "Community 225"
Cohesion: 0.20
Nodes (11): created, headers, importFixture(), ADR-0066, uploadFixture(), Status, ADR-0056, conflictAtSsi() (+3 more)

### Community 226 - "Community 226"
Cohesion: 0.15
Nodes (13): ADR-0023, ADR-0053, ADR-0066, ADR-0070, ADR-0071, ADR-0076, ADR-0083, ADR-0085 (+5 more)

### Community 227 - "Community 227"
Cohesion: 0.14
Nodes (13): if, runs-on, steps, timeout-minutes, jobs, dco-check, name, on (+5 more)

### Community 228 - "Community 228"
Cohesion: 0.14
Nodes (14): with, build-args, cache-from, cache-to, context, fetch-depth, load, password (+6 more)

### Community 229 - "Community 229"
Cohesion: 0.14
Nodes (13): compilerOptions, exactOptionalPropertyTypes, isolatedModules, lib, module, moduleResolution, noEmit, noUncheckedIndexedAccess (+5 more)

### Community 230 - "Community 230"
Cohesion: 0.17
Nodes (10): EstimateInput, AL80, input(), inSameConditions(), SAME_CONDITIONS, STEEL_12, TODAY, ADR-0031 (+2 more)

### Community 231 - "Community 231"
Cohesion: 0.18
Nodes (10): createItem(), daysFromNow(), Diver, headers, iso(), Item, made, ownDiver() (+2 more)

### Community 232 - "Community 232"
Cohesion: 0.48
Nodes (3): UiState, sessionDestination(), SessionDestinationTest

### Community 233 - "Community 233"
Cohesion: 0.32
Nodes (10): ConflictsRoute, DiveEditRoute, InstanceRoute, LogbookRoute, MainRoute, ScanRoute, SettingsDebugRoute, SettingsRoute (+2 more)

### Community 236 - "Community 236"
Cohesion: 0.26
Nodes (3): DiverDetailsView, DiverDetailsViewAccountsItem, DiverDetailsViewCodesItem

### Community 237 - "Community 237"
Cohesion: 0.26
Nodes (3): DiverView, DiverViewCertifications, DiverViewCertificationsNewest

### Community 238 - "Community 238"
Cohesion: 0.26
Nodes (3): DiveViewVerificationCodesItem, DiveViewVerificationCodesItemCentre, DiveViewVerificationCodesItemDiver

### Community 239 - "Community 239"
Cohesion: 0.18
Nodes (10): BUDDY, headers, ownDiver(), Person, personSession(), STRANGER, ADR-0012, ADR-0028 (+2 more)

### Community 240 - "Community 240"
Cohesion: 0.20
Nodes (8): qr@0.7.2, browserDetector(), Detector, DetectorClass, Picture, ADR-0043, ADR-0043, qr

### Community 241 - "Community 241"
Cohesion: 0.17
Nodes (11): concurrency, cancel-in-progress, group, env, IMAGE, RELEASE_TAG, jobs, name (+3 more)

### Community 242 - "Community 242"
Cohesion: 0.17
Nodes (12): scripts, build, check, check:env, check:full, check:log, dev, hooks:install (+4 more)

### Community 243 - "Community 243"
Cohesion: 0.29
Nodes (3): pushFoundNewDive(), PushHint, PushHintTest

### Community 244 - "Community 244"
Cohesion: 0.18
Nodes (9): Buddy, KAI, MIA, NAMELESS, SAM, Status, ADR-0029, ADR-0043 (+1 more)

### Community 245 - "Community 245"
Cohesion: 0.25
Nodes (5): cameraShowing(), headers, ADR-0043, modules(), picture()

### Community 246 - "Community 246"
Cohesion: 0.20
Nodes (6): Dive, getDive(), headers, NOTHING, patchDive(), ADR-0031

### Community 247 - "Community 247"
Cohesion: 0.33
Nodes (10): cameraAtStart(), cameraFailure(), cameras(), CameraScan(), CameraState, FINAL, ADR-0043, pictureOf() (+2 more)

### Community 248 - "Community 248"
Cohesion: 0.18
Nodes (11): verify, major, minor, prerelease, sha, tag, version, name (+3 more)

### Community 250 - "Community 250"
Cohesion: 0.22
Nodes (6): contrast(), css, darkRoot, lightRoot, luminance(), schemes

### Community 251 - "Community 251"
Cohesion: 0.20
Nodes (10): verify, prerelease, sha, tag, versionCode, versionName, name, outputs (+2 more)

### Community 252 - "Community 252"
Cohesion: 0.20
Nodes (10): with, cache, distribution, fetch-depth, if-no-files-found, java-version, name, path (+2 more)

### Community 253 - "Community 253"
Cohesion: 0.29
Nodes (10): steps, GH_TOKEN, steps, env, id, if, name, run (+2 more)

### Community 257 - "Community 257"
Cohesion: 0.22
Nodes (9): scripts, auth:generate, build, db:generate, dev, openapi, start, test (+1 more)

### Community 258 - "Community 258"
Cohesion: 0.22
Nodes (8): DUE_STATES, DueCount, DueState, Item, ListInput, Record, Schedule, ADR-0035

### Community 259 - "Community 259"
Cohesion: 0.28
Nodes (7): ProfileSummary, round1(), Series, summariseProfile(), ADR-0035, s(), ADR-0035

### Community 261 - "Community 261"
Cohesion: 0.25
Nodes (7): stubDive(), ADR-0015, ADR-0023, ADR-0025, ADR-0040, guardedRoute(), openFilters()

### Community 262 - "Community 262"
Cohesion: 0.22
Nodes (9): ANDROID_RELEASE_KEY_ALIAS, ANDROID_RELEASE_KEY_PASSWORD, ANDROID_RELEASE_KEYSTORE_BASE64, ANDROID_RELEASE_KEYSTORE_PASSWORD, ANDROID_VERSION_CODE, ANDROID_VERSION_NAME, GH_REPO, GH_TOKEN (+1 more)

### Community 263 - "Community 263"
Cohesion: 0.22
Nodes (9): services, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, image, options, ports (+1 more)

### Community 264 - "Community 264"
Cohesion: 0.22
Nodes (8): allowBuilds, esbuild, peerDependencies, minimumReleaseAgeExclude, packageExtensions, dependency-cruiser, packages, typescript

### Community 268 - "Community 268"
Cohesion: 0.36
Nodes (6): headers, open(), ownId(), ownRow(), sectionButton(), ADR-0050

### Community 269 - "Community 269"
Cohesion: 0.36
Nodes (6): css, files(), read(), src, tsx, withoutComments()

### Community 270 - "Community 270"
Cohesion: 0.39
Nodes (8): steps, steps, id, name, run, uses, working-directory, steps

### Community 271 - "Community 271"
Cohesion: 0.29
Nodes (6): itemIds(), ADR-0026, ADR-0034, Usage, UsageDive, UsageRow

### Community 272 - "Community 272"
Cohesion: 0.29
Nodes (7): scripts, build, dev, review:capture, test, test:e2e, typecheck

### Community 273 - "Community 273"
Cohesion: 0.29
Nodes (7): version, on, workflow_dispatch, description, required, type, inputs

### Community 274 - "Community 274"
Cohesion: 0.29
Nodes (7): version, on, workflow_dispatch, description, required, type, inputs

### Community 275 - "Community 275"
Cohesion: 0.47
Nodes (4): ownersParts(), parse(), toPart(), ADR-0063

### Community 276 - "Community 276"
Cohesion: 0.53
Nodes (3): mergeEdits(), Revision, same()

### Community 277 - "Community 277"
Cohesion: 0.40
Nodes (5): DivePhase, Dive, Error, Loading, Offline

### Community 279 - "Community 279"
Cohesion: 0.40
Nodes (5): name, needs, runs-on, timeout-minutes, build

### Community 280 - "Community 280"
Cohesion: 0.40
Nodes (5): name, needs, runs-on, timeout-minutes, build-smoke

### Community 281 - "Community 281"
Cohesion: 0.40
Nodes (5): publish, name, needs, runs-on, timeout-minutes

### Community 282 - "Community 282"
Cohesion: 0.40
Nodes (4): TAGS, ADR-0023, { stdout, stderr }, total

### Community 289 - "Community 289"
Cohesion: 0.50
Nodes (4): SyncPhase, Details, Meta, Profiles

### Community 291 - "Community 291"
Cohesion: 0.50
Nodes (3): interface, display_name, short_description

### Community 292 - "Community 292"
Cohesion: 0.50
Nodes (3): interface, display_name, short_description

### Community 293 - "Community 293"
Cohesion: 0.50
Nodes (3): match, ADR-0068, values

## Knowledge Gaps
- **1488 isolated node(s):** `Failed`, `Reachable`, `Unknown`, `NoConfig`, `NoPlayServices` (+1483 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 4332 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **195 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `drizzle-orm` connect `Community 1` to `Community 0`, `Community 3`, `Community 6`, `Community 8`, `Community 138`, `Community 139`, `Community 12`, `Community 11`, `Community 14`, `Community 271`, `Community 17`, `Community 20`, `Community 23`, `Community 26`, `Community 154`, `Community 27`, `Community 30`, `Community 33`, `Community 36`, `Community 38`, `Community 40`, `Community 41`, `Community 171`, `Community 50`, `Community 52`, `Community 55`, `Community 57`, `Community 58`, `Community 61`, `Community 82`, `Community 83`, `Community 213`, `Community 93`, `Community 96`, `Community 244`?**
  _High betweenness centrality (0.016) - this node is a cross-community bridge._
- **What connects `Failed`, `Reachable`, `Unknown` to the rest of the system?**
  _1488 weakly-connected nodes found - possible missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.016349661281917664 - nodes in this community are weakly interconnected._
- **Why does `AppContainer` connect `Community 7` to `Community 5`, `Community 133`, `Community 145`, `Community 31`, `Community 162`, `Community 37`, `Community 169`, `Community 42`, `Community 45`, `Community 175`, `Community 47`, `Community 49`, `Community 54`, `Community 192`, `Community 197`, `Community 78`, `Community 79`, `Community 84`, `Community 88`, `Community 92`, `Community 106`, `Community 108`, `Community 243`?**
  _High betweenness centrality (0.016) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.01867109634551495 - nodes in this community are weakly interconnected._
- **Why does `DiveStore` connect `Community 45` to `Community 7`, `Community 136`, `Community 137`, `Community 22`, `Community 151`, `Community 31`, `Community 163`, `Community 37`, `Community 167`, `Community 168`, `Community 42`, `Community 170`, `Community 174`, `Community 54`, `Community 183`, `Community 190`, `Community 66`, `Community 70`, `Community 73`, `Community 79`, `Community 88`, `Community 98`, `Community 106`, `Community 108`, `Community 114`, `Community 119`, `Community 123`?**
  _High betweenness centrality (0.014) - this node is a cross-community bridge._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.020079677013983582 - nodes in this community are weakly interconnected._