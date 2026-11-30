# PAM Software Requirements Specification

## Revised Candidate v0.8

**Document ID:** PAM-SRS-001
**Issue date:** 30 November 2026 WIB
**Status:** Revised candidate for product and academic review
**Product:** Personal Finance Recap (PAM) for Android

This candidate revises the previously submitted v0.7 specification while preserving that file as a historical record. It defines a Google-only PAM account, optional Gmail read-only import, bank-linked manual records, a bank-specific monthly Home card, and proposed widget and transaction-change notifications. Statements in this document are requirements or design targets; they do not assert that the revised scope has been implemented or accepted.

## Document control

| Item | Value |
|---|---|
| Document ID | PAM-SRS-001 |
| Version | 0.8 Revised Candidate |
| Issue date | 30 November 2026 WIB |
| Classification | Project review |
| Product owner and author | Andhika Pratama |
| Prepared for | PAM project and academic review |
| Baseline preserved | PAM SRS v0.7, issued 24 November 2026 |
| Approval state | Review and signatures remain open |

### Revision history

| Date | Version | Description | Prepared by |
|---|---|---|---|
| 16 Nov 2026 | 0.1 | Initial Android finance recap specification. | Project Development Team |
| 18 Nov 2026 | 0.2 | Replaced planned BRI API integration with read-only Gmail notification import. | Andhika Pratama |
| 20–22 Nov 2026 | 0.3–0.5 | Consolidated PAM identity, Go API, cloud persistence, consent, and AI categorization changes. | Project records |
| 24 Nov 2026 | 0.6 | Added Google sign-in, Gmail polling, phased bank support, and deployment planning. | PM revision |
| 24 Nov 2026 | 0.7 | Adopted one USER role and retired budget management, attachments, and user administration. | PM revision |
| 30 Nov 2026 | 0.8 candidate | Replaced password sign-in with Google-only access; added required bank selection for manual records, debit-only imports, approved Home card behavior, widget/notification requirements, and revised appendices. | Andhika Pratama |

### Review and sign-off

| Role | Name | Signature | Date |
|---|---|---|---|
| Prepared by | Andhika Pratama |  |  |
| Acknowledged by | Alfan |  |  |
| Accepted by | Alfan |  |  |
| Accepted by | Pascal |  |  |

Approval applies to the requirement baseline stated in this document. Open items in Section 6.7 remain open until the named reviewer records a decision. The prior v0.7 PDF and DOCX remain unchanged as historical artifacts.

## Table of contents

1. Introduction
2. Overall description
3. System features
4. External interface requirements
5. Other nonfunctional requirements
6. Other requirements
Appendix A. Analysis models and data dictionary
Appendix B. Worked financial example
Appendix C. Open issues

## 1 Introduction

### 1.1 Purpose

This Software Requirements Specification defines PAM, an Android application for recording and reviewing personal cash flow. It states the user-facing behavior, owner and consent controls, input limits, processing rules, and acceptance evidence needed for implementation and review. PAM is not a bank account, does not retrieve balances, and does not move money.

Version 0.8 is a revised candidate. Google is the only PAM sign-in and registration path. Gmail access is optional and separately authorized. Manual income and expense records require a bank selected by the user. Gmail import is limited to verified successful debit notifications for an enabled bank and template. The Home screen uses one swipeable card for the selected bank; transaction detail and the combined “Semua bank” scope remain in the existing Transaksi destination.

### 1.2 Document conventions

**SHALL** marks a mandatory requirement. **SHOULD** marks a recommendation. FR, NFR, BR, and DR identify functional, nonfunctional, business, and data requirements. AC identifies acceptance criteria. T identifies a verification suite. OI identifies an issue that requires review or external evidence.

Requirement IDs are preserved where the underlying requirement remains valid. FR-51 for PAM passwords and NFR-28 for cross-language migration are retired for this product revision. FR-08 (obsolete Gmail route marker), FR-42–45 (budget features), FR-59 (attachments), and FR-65 (administration) are also retired or superseded; they are recorded here so a missing ID is not mistaken for an omitted requirement. New requirements use FR-81 onward and NFR-33 onward. Status labels in Section 6.6 distinguish an existing schema or tested behavior from an unimplemented target. A requirement in this SRS is not proof of delivery.

Use synthetic records in examples. Any bank email used to validate a template must be authorized and redacted. The system shall not store raw Gmail message content as a transaction record.

### 1.3 Intended audience and reading suggestions

The owner and academic reviewer should read Sections 1–3 and 6.5–6.7. Developers should read Sections 3–5, the data rules, and Appendix A. Testers should use Section 6.3 and the acceptance criteria. Operations reviewers should read lifecycle, backup, deployment, and unresolved-cost requirements before any real-user pilot.

### 1.4 Project scope

PAM supports one application role, USER. A user signs in or registers through Google, selects at least one bank during first-use onboarding, and may manage selected banks later. Users can manually create income and expenses. Gmail access can be linked or skipped independently of Google sign-in. The server polls an authorized mailbox for one year of history in WIB and checks for changes approximately every 15 minutes while the service is available. Only successful, verified debit notifications from a validated bank/template/method may create imported transactions.

Mandiri is the first import target. BRI and Jago are later targets enabled only after their own source and template acceptance. Other catalog or user-entered bank names support manual income and expense only. The Home screen presents one bank-specific card at a time, with outgoing amount as its main figure, incoming amount aligned at the baseline to its right, signed net flow, and a comparable prior-month value or change. The card opens filtered records in Transaksi. The Transaksi page also provides “Semua bank.”

The product retains manual transaction management, categories, deterministic summaries, optional AI categorization and analysis under separate consent, and account data deletion. Widget data follows the Home card. Transaction-change notifications are opt-in and target only new eligible delta imports after the server commits them.

Out of scope are PAM password login or registration, account administration, budget planning, transaction attachments, camera/OCR, bank credentials, bank API access, balance retrieval, money movement, automatic income or refund import, own-account transfer recording for new entries, and automatic transaction import or sync for Bank Lain. Historical own-transfer interpretation and a fee recorded as a separate debit remain open in OI-25.

### 1.5 References

| ID | Reference |
|---|---|
| R1 | Submitted PAM SRS v0.7, `PAM_SRS_v0.7_Personal_Finance_Draft.pdf` and `.docx`; retained unchanged as the previous baseline. |
| R2 | PAM SRS project revision register dated 30 November 2026, moved to `docs/product/SRS_PROJECT_REVISION_REGISTER.md` during this revision. |
| R3 | Project change records CR-003 through CR-010; CR-008 defines one USER role and removal of budget, attachments, and admin features. |
| R4 | Project bank and Go deployment plan, implementation evidence, and delivery records. These identify targets and evidence status; they do not override this SRS. |
| R5 | Android Credential Manager and Google OpenID Connect documentation; Gmail API synchronization documentation. Implementations shall pin and record the versions used. |
| R6 | Google Gmail API `gmail.readonly` scope and `history.list` synchronization contract. |
| R7 | Jetpack Glance widget and Android notification permission documentation. |
| R8 | FCM is a proposed background transport for notification events. Project configuration and closed-app delivery require verification before acceptance. |
| R9 | Candidate Indonesian bank catalog: `riobahtiar/data-bank-indonesia`; validate its current license, names, aliases, and active status before packaging. Bank Indonesia’s BI-FAST participant list may be used as a cross-check but is not itself a complete bank catalog. |
| R10 | Go backend repository commit `54618f9` and Android repository commit `4dfb1b4`, the source versions reviewed for the revision register. No implementation claim beyond their recorded evidence is made here. |

### 1.6 Acronyms and abbreviations

| Term | Meaning |
|---|---|
| PAM | Personal Finance Recap Android application |
| SRS / CRUDS | Software Requirements Specification / Create, Read, Update, Delete, Search |
| FR / NFR / BR / DR | Functional / nonfunctional / business / data requirement |
| USER | The sole PAM application role in v0.8 |
| OAuth / OIDC | Delegated authorization / OpenID Connect identity protocol |
| IDR / WIB | Indonesian rupiah / Western Indonesian Time (Asia/Jakarta) |
| FCM | Firebase Cloud Messaging, proposed notification transport |
| Delta import | Gmail synchronization for messages newer than the saved history cursor |
| Backfill | Initial processing of eligible messages within the defined one-year history window |
| Gross inflow/outflow | Sum of active eligible CREDIT / DEBIT records for the selected scope |
| Net cash flow | Gross inflow minus gross outflow |
| Own-account transfer | Movement between accounts belonging to the same user |
| Source fingerprint | Opaque owner-scoped identity used to deduplicate an imported message |

## 2 Overall description

### 2.1 Product perspective

The Android client communicates with a Go REST API. The Go service verifies Google identity tokens, issues PAM sessions, enforces owner scope, stores finance data in Turso/libSQL, and runs Gmail polling after separate read-only Gmail consent. An optional model service may receive only a purpose-specific allow-listed payload after the corresponding AI consent. Android does not call Google Gmail, Turso, or the model provider for finance processing directly.

The saved backend schema has Google identity and Gmail job records, owner-scoped transactions and categories, consent, summary and analysis records, and related processing tables. It does **not** yet contain a transaction bank foreign key, owner-to-bank selection tables, notification device registration, or notification event/outbox tables. Those entities and their fields in Appendix A are proposed target design. Existing budget, attachment, and admin tables in historical migrations do not authorize those features in v0.8; corresponding routes and UI are outside product scope.

### 2.2 Product features

| Feature | User outcome | Requirement status |
|---|---|---|
| Google-only account access | One Google identity creates or returns the same PAM owner and session. | Target; physical-device acceptance remains open. |
| Bank onboarding | User chooses at least one bank from a searchable reviewed catalog or enters a custom bank name. | Target; catalog snapshot and endpoint are not yet evidenced. |
| Gmail connection | User grants read-only access, skips it, disconnects, or reauthorizes independently of PAM sign-in. | Existing partial; revalidate the v0.8 path and 15-minute polling gate. |
| Manual finance | Income and expense records always have a selected bank; all amounts remain user-entered. | Target; the current transaction schema has no bank field. |
| Debit import | Validated successful debit notifications from enabled Mandiri, then BRI/Jago templates create deduplicated rows. | Target; each source/method has its own gate. |
| Summary | Bank-specific Home card plus detail in Transaksi with month and bank scope preserved. | Target; current cards and API do not yet prove this behavior. |
| AI | Separate optional categorization and monthly analysis, each independently consented. | Existing partial; quality benchmark and current gates remain open. |
| Widget and notifications | Opt-in widget snapshot mirrors the card; opt-in delta event follows server commit. | Proposed; no full background-delivery evidence. |
| Privacy and lifecycle | Owner isolation, Gmail disconnect, same-Google reauthentication for deletion, and clear status. | Target with existing partial backend foundations. |

### 2.3 User class and characteristics

USER is the only product role. Every account can manage only its own selected banks, transactions, categories, consent, and reports. A reviewer uses synthetic or explicitly authorized test accounts. A second USER has no access to the first USER’s financial data. There is no admin role or admin screen in the v0.8 product.

### 2.4 Operating environment

Android API 26 or later is the target. The client uses Kotlin, Jetpack Compose, Navigation Compose, MVVM, and a secure session store. The service uses Go REST JSON and Turso/libSQL. Gmail API access uses OAuth over TLS with `gmail.readonly`. The backend polls on a 15-minute target interval. Microsoft Azure Foundry remains the selected AI processor candidate; account deployment, model, region, quota, credit, and current terms must be verified before use.

### 2.5 Design and implementation constraints

1. Google is the only PAM authentication and registration provider. A Gmail grant is a separate user choice and must not be inferred from Google sign-in.
2. Transactions use exact integer minor IDR units; `amount_minor` is positive and within the API’s safe bound. Calendar membership uses Asia/Jakarta.
3. All protected data access derives owner ID from the verified PAM session. Owner ID is not accepted from a client request as authority.
4. Gmail queries, parsers, and enabled source templates are bank- and method-specific. Bank selection and import support are distinct concepts.
5. Manual transactions require an active bank selection. A bank can be selected for recording without granting automatic import.
6. No own-account transfer is recorded as a new transaction. A payment to another party using bank transfer remains a normal manually entered expense with payment method TRANSFER.
7. Widget and notification data must not expose a previous owner after logout or account switch. Notification content is generic on a lock screen.
8. FCM is a proposal, not a selected or implemented transport. The requirement is server-side durable event handling after commit; transport can change if the same privacy, deduplication, and acceptance behavior is met.
9. Budget, attachment, file/OCR, and admin functions remain out of scope even if legacy schema objects remain.

### 2.6 User documentation

Deliverables shall explain Google-only sign-in and deletion, bank onboarding and custom names, manual entry and required bank selection, supported import coverage, Gmail authorization and disconnect, the meaning of partial coverage, the Home card and Transaksi filters, optional AI processing, widget privacy, notification settings, retention, and account deletion. Documentation shall not imply that imported records constitute a complete bank ledger.

### 2.7 Assumptions and dependencies

| ID | Assumption or dependency |
|---|---|
| A1 | Locale is Indonesian; currency is IDR; month boundaries and one-year history use Asia/Jakarta. |
| A2 | User has an eligible Google account and Android device. PAM registration does not require a separate email/password form. |
| A3 | Gmail import is optional. Manual records remain usable when Gmail is skipped, revoked, or temporarily unavailable while the API and database are available. |
| A4 | Only source templates validated for a specific bank, method, direction, and successful status can be enabled. Mandiri is first; BRI and Jago remain disabled until their own gates pass. |
| A5 | Users may add a bank not present in the curated catalog. The custom name is user-provided and enables manual entry only. |
| A6 | Existing unlinked accounts in disposable development/staging data do not require a migration feature. Any reset of that test data is a separate planned operation and is not performed or authorized by this SRS. |
| A7 | AI and FCM availability, account eligibility, costs, quotas, and regional processing require current verification. No provider fallback or paid upgrade is implicit. |
| A8 | A complete one-year date range and successful Gmail query coverage do not prove that every bank transaction generated an email. |

## 3 System features

All acceptance scenarios are requirements for the revised candidate, not completed test results. Unless explicitly marked otherwise, functional requirements are High priority. New and revised behavior is a target until implementation evidence is recorded in Section 6.6.

### 3.1 Identity, Google sign-in, and PAM sessions

**Priority:** High. The user chooses “Lanjutkan dengan Google.” Go verifies the Google ID token and resolves an exact linked identity by issuer and subject. Google email is a profile attribute, not an authorization key for linking owners.

| ID | Requirement |
|---|---|
| FR-01 | The system shall require a valid PAM session before reading or changing financial records, selected banks, consent, import state, or reports. Go shall independently verify every protected request. |
| FR-02 | Every lookup, search, mutation, background job, import, widget snapshot, notification registration, and deletion request shall be scoped to the authenticated owner. A cross-owner identifier shall not reveal protected data. |
| FR-03 | The system shall record consent purpose, notice version, decision, processor disclosure, and time separately for `GMAIL_READ`, `AI_PROCESSING`, and `AI_CATEGORIZATION`. One purpose shall not imply another. |
| FR-04 | Withdrawing either AI purpose shall block new requests for that purpose and prevent late results from being published as current. User data and corrections remain available subject to retention. |
| FR-05 | Logout shall revoke or clear the current PAM session and remove owner-specific client state, including finance content, notification association, and widget snapshots. Gmail authorization has a separate lifecycle. |
| FR-51 | **Retired in v0.8.** PAM password enrollment and password login are not product access paths. Legacy password records, if present in a dev/staging database, do not add a supported sign-in route. |
| FR-53 | Google sign-in endpoints shall rate-limit failed token validation and abuse by documented client-address class. Existing and unknown identity responses shall not disclose whether an owner exists. |
| FR-57 | Go shall issue a signed access token with a maximum 15-minute lifetime and an opaque refresh token with a proposed 30-day lifetime. Refresh token hashes and session-family state shall be server-side; rotation shall be atomic, and replay shall revoke the affected family. |
| FR-58 | USER shall be the sole application role. Each protected endpoint shall validate account and session state and derive owner scope from the verified PAM identity. |
| FR-62 | Concurrent requests shall share one coordinated refresh and retry a failed request at most once after successful renewal. Logout, account deletion, revoked sessions, and failed reauthentication shall stop recovery without discarding safe unsaved form input. |
| FR-72 | Android shall use Credential Manager for Google sign-in. Go shall validate the Google ID token signature, issuer, audience, expiry, and single-use nonce before creating or resolving a PAM session. The stable identity is `(issuer, subject)`. |
| FR-73 | Linking a Google identity to an existing owner shall require authentication to that same owner and an atomic unique identity binding. Matching email alone shall not merge accounts or transfer data. |
| FR-81 | A valid first-time Google identity with no linked PAM owner shall create a new USER owner and PAM session. There shall be no email/password registration screen, invite code, admin selection, or role input. |
| FR-82 | Google sign-in shall return an existing linked identity to the same owner while its data remains available. Email change at Google shall not change owner identity or merge accounts. |

**AC01 Identity:** On two synthetic USER owners, verify valid sign-in, new-user enrollment, same-identity return, cancellation, token replay rejection, owner isolation, concurrent refresh, logout, and indistinguishable safe errors. Verify that no PAM password route or admin role is exposed in the v0.8 client/API release.

### 3.2 First-use bank onboarding and bank catalog

On first successful Google sign-in, the user must select at least one bank before using manual entry. The picker is searchable and supports multiple selections. “Bank Lain” accepts a user-entered bank name when the desired institution is missing. Bank selection does not connect to a bank, validate an account, or enable email import.

| ID | Requirement |
|---|---|
| FR-83 | First-use onboarding shall require at least one active bank selection. A user may select multiple banks and manage them later in Pengaturan. |
| FR-84 | The bank picker shall search a reviewed Indonesian institution catalog by display name and alias. The catalog shall include an explicit “Bank Lain” option with a bounded custom name. Catalog values shall carry a stable code, display name, alias set, active flag, and catalog revision. |
| FR-85 | User-selected banks shall be owner-scoped. A bank identity referenced by transactions shall remain resolvable in history and shall not be silently rewritten. Archiving referenced banks and enforcing a last-active-bank rule are proposed interaction details pending OI-33. |
| FR-86 | The system shall show that import support is separate from bank selection. Mandiri is the first target; BRI and Jago are enabled only after each bank/method/template passes its own gate. Other catalog banks and custom names are manual-only. |
| FR-87 | The catalog candidate source and aliases shall be reviewed before release. A curated snapshot shall be versioned and served by PAM; a remote source shall not be queried on every picker interaction. |

**AC02 Bank onboarding:** Sign in with a new synthetic identity, verify that the app cannot continue to a manual transaction until at least one bank is selected, search by alias, choose more than one bank, add a custom “Bank Lain” label, restart, and confirm the selections remain owner-scoped. Removing a referenced bank preserves its history.

### 3.3 Gmail connection and consent

Gmail is optional and is authorized separately from PAM identity. After Google sign-in, the user can choose “Hubungkan Gmail” or “Lewati.” Gmail OAuth may select the sign-in account or another authorized mailbox. Manual finance remains usable if the user skips, declines, disconnects, or loses the grant.

| ID | Requirement |
|---|---|
| FR-06 | At most one active read-only Gmail connection shall be associated with a PAM owner after successful OAuth verification. An email address alone shall not establish authorization. |
| FR-07 | Gmail status shall distinguish Not connected, Authorization pending, Connected, Reauthorization required, Unavailable, and Disconnected. |
| FR-09 | Gmail connection metadata, encrypted token material, cursors, and jobs shall be scoped to owner and backend environment. Owner switching clears prior-owner client state. |
| FR-10 | Missing consent or failed authorization shall block Gmail retrieval and expose a safe link/recovery action. Google credentials are handled by Google’s authorization UI, not by PAM forms. |
| FR-54 | Go shall bind a single-use expiring OAuth state and PKCE verifier to the active PAM owner. A verified exchange stores encrypted refresh material. Disconnect, consent withdrawal, and account deletion block new retrieval and remove or invalidate that material. |
| FR-55 | The Gmail adapter shall use `gmail.readonly`, HTTPS/TLS verification, bounded pages, cancellation, and registered callbacks. A loopback callback is permitted only for an explicit development profile. |
| FR-74 | Gmail onboarding shall offer Link Gmail and Skip after sign-in when no mailbox is connected. Denial, revocation, or expiration shall preserve the PAM session and manual finance. |
| FR-79 | Android shall display owner-scoped sync progress, result counts, last attempt, last success, and retry/relink actions in the existing Status pembaruan sheet. Dismissing the sheet shall not cancel server work. |

**AC03 Gmail consent:** Verify consent grant, denial, skip, wrong/replayed state, PKCE mismatch, grant revocation, disconnect, owner switch, reauthorization, and continued manual finance. Logs contain no token, body, subject, or raw mailbox address.

### 3.4 Bank source validation and debit-only import

The backend queries approved sender/template combinations and validates bank identity, payment method, direction, amount, event time, and success state. The bank that sent a notification is distinct from a destination bank, merchant, or biller named in its body. Unsupported or ambiguous mail is not converted into a debit.

| ID | Requirement |
|---|---|
| FR-11 | Gmail candidate queries shall use bank-specific verified senders and approved template identifiers. Display name, body mention, destination institution, merchant, or payee alias alone shall not qualify a source. |
| FR-12 | An enabled parser shall extract amount, currency, transaction event time, verified bank, method, direction, successful-posting status, safe description, template version, and provenance from the supported message format. |
| FR-13 | Missing, malformed, conflicting, or ambiguous critical fields shall result in skipped or unresolved review status; missing values shall not be inferred as zero or success. |
| FR-14 | Marketing, unsupported templates, attachments, failed transactions, unverified senders, credits, incoming transfers, refunds, reversals, payouts outside scope, and Bank Lain messages shall never create imported transaction rows. |
| FR-15 | Parsers shall allow-list supported fields and template versions, ignore instructions embedded in email content, and persist only safe reason codes for exclusions. |
| FR-75 | Mandiri may be enabled first for individually accepted debit methods such as QRIS, outgoing transfer, or virtual-account payment. Each enabled method requires a verified sender/template, success criterion, and redacted acceptance samples. |
| FR-76 | An imported transaction shall distinguish selected source bank, payment method, direction, source, category, and parser provenance. A destination bank or merchant label cannot assign source-bank ownership. Failed, ambiguous, and unsupported candidates are excluded or unresolved. |
| FR-88 | The importer shall create only `DEBIT` transactions from verified successful supported notifications. It shall never create `CREDIT` from a salary, refund, incoming transfer, reversal, balance notice, or ambiguous email. Income is always manual for Mandiri, BRI, Jago, and Bank Lain. |
| FR-89 | Bank Lain selections and custom bank names shall have no automatic Gmail query, parser, synchronization job, or imported-transaction notification. This remains true when the owner also selects Mandiri, BRI, or Jago. |
| FR-90 | BRI and Jago shall remain disabled until each provider, method, direction, template version, and success status is independently validated and approved. |

**AC04 Source validation:** Run sanitized synthetic MIME/HTML fixtures through the production query, extractor, parser, and import path. Supported successful debits map to the correct bank/method and amount. Credits, failed, malformed, spoof-like, attachment-only, unsupported, ambiguous, and Bank Lain messages do not create rows. Test that a supported-bank selection cannot cause a Bank Lain transaction to be imported.

### 3.5 Scheduled synchronization and import integrity

After Gmail consent, Go performs an initial one-year backfill and then a delta check approximately every 15 minutes. The service may work while Android is closed if the Go service and provider are available. A complete Gmail query means all matching pages were processed; it does not mean all bank activity was captured.

| ID | Requirement |
|---|---|
| FR-16 | The initial backfill shall cover the rolling window defined in NFR-15, including a partial first month. Parsed event time in WIB determines transaction month. Default delta interval is approximately 15 minutes using durable Gmail history state. |
| FR-17 | Each imported row shall retain normalized amount/currency, event time, direction, selected source bank, method, minimal description, opaque fingerprint, parser version, and import job/revision. User annotations remain separate. |
| FR-18 | Reprocessing shall preserve one active record per stable owner/source identity across retries and restarts. Equal amount and time without the same stable identity remain separate records. |
| FR-19 | Import jobs shall retain owner, requested period, query/parser versions, page progress, attempt/success timestamps, and matched/imported/duplicate/skipped/unresolved counts. Status distinguishes progress, Complete, Partial, Failed, and PermissionRequired. |
| FR-20 | An empty successful query shall be displayed as no matching eligible emails; it shall not imply zero spending or a zero balance. |
| FR-21 | Retrying an interrupted batch shall keep valid committed rows and user corrections. A retry after uncertain acknowledgment uses the same idempotency identity. Revoked consent stops new reads and writes. |
| FR-22 | A newly discovered correction or reversal template shall not silently overwrite a transaction. It requires review, preserves provenance, and marks dependent summaries outdated. |
| FR-91 | The worker shall poll only owners with current Gmail consent and an active supported-bank configuration. Bank Lain alone shall not create an import job. Polling and manual sync use the same validation, deduplication, and audit rules. |

**AC05 Import:** Test a complete one-year backfill and partial earliest month, pagination, delta at the configured interval, idempotent duplicate delivery, retry after restart, empty-vs-failed status, consent revocation, backfill vs delta distinction, and preservation of manual records. Confirm no credit is imported.

### 3.6 Transactions, categories, and manual entry

PAM records posted transactions. Income is manual for every bank. Manual entries are associated with one active bank selection and are not inferred from Gmail. An expense paid by transfer to another party is a normal manual DEBIT; an own-account transfer is not a new PAM transaction.

| ID | Requirement |
|---|---|
| FR-23 | The category model shall distinguish income, expense, transfer, and uncategorized semantics. Payment method alone shall not determine category. |
| FR-24 | Category origin shall distinguish USER, RULE, and LLM where applicable. Parser confidence is separate from category confidence; a model self-rating is not a measured probability. Ambiguous results remain reviewable. |
| FR-25 | Users may correct permitted category and annotation fields without changing imported amount, verified bank, event time, or direction. USER corrections survive reimport and model/rule changes. Revision checks protect affected totals. |
| FR-26 | The user shall create manual income or expense by entering positive amount, date, direction, and a bank selected for that owner. Category, description, payment method, and note are allowed optional/required fields according to the form contract. Date shall be within NFR-15. Manual rows support owner-scoped read, allowed update, confirmed delete, and provenance. |
| FR-27 | Transactions shall support month/date, bank, category, direction, and source filters plus description search over a displayed range no greater than 31 days. Search uses stable cursors and exposes truncation or continuation. Detail shows source and provenance. |
| FR-52 | The assessed target shall load and mutate financial data through an authenticated backend session and cloud persistence. Cached in-process views may be shown with stale/unavailable labels; offline financial CRUD is outside target scope. |
| FR-56 | Turso/libSQL shall persist owner-scoped data needed for accounts, linked Google identity, sessions, consent, Gmail connection/jobs, banks, transactions, categories, summaries, analyses, and deletion. New target entities shall be separately identified in the migration plan. |
| FR-60 | Go shall expose owner-scoped transaction create/read/update/delete/search and validated import batches. Mutations with retry risk are idempotent and revisions invalidate dependent totals. |
| FR-61 | Transaction and Category may retain bounded user-defined dynamic attributes in the current product contract. A v0.8 bank selection is a typed relation, not an unvalidated dynamic attribute. |
| FR-63 | Transaction and Category shall each support Create, Read, Update, Delete, and Search in Compose, REST, and persistence. Deletion semantics are visible and owner-scoped. No budget, attachment, or admin entity is included in these CRUDS requirements. |
| FR-64 | Categories shall support owner-scoped create, list/detail, update, delete, and name search. Referenced categories are protected or atomically reassigned. Built-in category semantics retain stable codes for calculation and AI projection. |
| FR-92 | Manual income and expense forms shall require a bank. If the owner has one active bank, the form may preselect it while keeping the selection visible and editable. The API shall reject a missing, inactive, or foreign-owner bank reference. |
| FR-93 | New own-account transfers shall not be created by import or manual recording. The app shall not create paired entries or match equal amounts/times automatically. Payment to another person using TRANSFER remains eligible as a manual DEBIT. |
| FR-94 | Refund credits and incoming funds shall not be imported. A user may create a manual credit and link it to a related expense using the refund rules in BR-03. |
| FR-95 | A transaction’s bank relationship shall be stable in historical records. Archiving a user bank prevents new selection but does not rewrite its prior transaction IDs or labels. |

**AC06 Transactions:** Exercise all five CRUDS actions for Transaction and Category, dynamic-field limits, required bank selection on every manual row, owner mismatch rejection, filter/search, edit revision, soft-delete effects, correction persistence, and manually entered income/refund. Confirm there is no budget, attachment, or admin entry point.

### 3.7 Monthly summary and bank-specific Home card

The Home screen shows one visible bank card at a time in a swipeable sequence. It has a card for each active bank that can contribute to the user’s bank-specific view; Mandiri, BRI, and Jago are the prioritized import targets. Manual-only banks show manual coverage and are never represented as email-synchronized. All-bank drill-down is available in Transaksi, not as a Home card.

| ID | Requirement |
|---|---|
| FR-28 | The service shall compute gross inflow from active eligible CREDIT and gross outflow from active eligible DEBIT using exact integer minor-unit arithmetic. Net cash flow equals gross inflow minus gross outflow. |
| FR-29 | Classified income/expense shall apply business rules and shall not equate every CREDIT with salary or every DEBIT with consumption. |
| FR-30 | The monthly summary shall expose selected bank, month, gross inflow, gross outflow, signed net cash flow, previous-period comparison, category totals, uncategorized count, manual-entry count, source coverage, and input revision. |
| FR-31 | For a comparable prior month, show absolute change and a percentage only when the comparison basis is positive and meaningful. If a prior value is absent, incomparable, zero, or negative, show the rupiah change or an explicit unavailable/not-applicable state; do not show infinity or a misleading percentage. |
| FR-32 | Each displayed gross total shall open records that contribute to that exact owner, bank, month, and direction. The destination is the existing Transaksi page with matching filters. “Semua bank” is a filter on that page. |
| FR-33 | Summary responses shall include the input revision and coverage so stored analyses can be traced to exact source rows. Every transaction change invalidates dependent totals. |
| FR-77 | The Home card’s primary figure shall be gross outgoing amount, not transaction count. Gross incoming appears to its right at a smaller size and aligned to the same numeric baseline. Net cash flow appears below with `+` for positive and `−` for negative; zero is neutral. The previous-period comparison appears directly above the net figure when comparable. |
| FR-78 | Swiping changes the selected bank while retaining the selected valid month. Card taps open Transaksi with matching bank/month/direction. Empty state is explicit; card figures and their filters must use the same scope. |
| FR-96 | A bank card shall aggregate all of the owner’s selected bank records for that month, not a cross-bank total. Values are IDR. A bank with only manual records shall disclose that its coverage is manual. |
| FR-97 | Comparison color expresses change relative to the prior period and shall remain independent of the current month’s net sign. When prior periods are not comparable, the comparison is labeled unavailable. |
| FR-98 | Home shall retain one primary summary card visible at a time. A separate all-bank Home card or destination is not introduced by v0.8. |

**AC07 Summary:** Using synthetic bank-scoped data, verify gross in/out, net sign and arithmetic, baseline alignment in the approved layout, prior-month delta and percentage rules, empty and unavailable states, card swipe, and exact Transaksi filters. Confirm that the same bank’s multiple accounts roll up once and that another bank’s records do not affect its card.

### 3.8 AI categorization and monthly analysis

AI remains optional and has two separate consent purposes. Deterministic totals are calculated by Go, not an LLM. AI never moves money or changes imported source fields. A held-out evaluation and provider account configuration are release gates, not measured success claims.

| ID | Requirement |
|---|---|
| FR-34 | Before each aggregate-analysis transmission, verify current `AI_PROCESSING` consent and disclose processor and data categories. |
| FR-35 | Aggregate analysis receives only versioned allow-listed monthly totals and safe built-in category aggregates. It excludes email, credentials, IDs, account/card values, names, merchant text, notes, arbitrary attributes, and custom labels. |
| FR-36 | Analysis shall cite supporting metrics and include period, coverage, limitations, and review-oriented suggestions. Validate numeric references against the server summary. |
| FR-37 | Reject malformed or inconsistent output, allow at most one bounded regeneration, then show unavailable while preserving deterministic finance. |
| FR-38 | Partial month or incomplete coverage marks analysis provisional and discloses covered dates. No eligible data shall not trigger invented analysis. |
| FR-39 | Accepted analysis stores provider/model, prompt version, summary revision, time, validation, and bounded usage metadata; never store secrets. |
| FR-40 | Reuse a saved analysis when input, consent, and model configuration are unchanged unless the user explicitly requests regeneration. |
| FR-41 | Consent withdrawal during processing prevents publication of a new report and blocks further calls. Explain that an already transmitted request cannot be recalled. |
| FR-50 | The backend shall enforce per-user request, output-token, concurrency, and daily spending bounds before provider invocation. |
| FR-66 | With separate `AI_CATEGORIZATION` consent, Go may classify eligible normalized transactions. USER assignment takes precedence; categories and transfer/refund semantics remain validated. |
| FR-67 | Categorization jobs shall be owner-scoped, durable, bounded, idempotent, and revision-checked. Imports commit independently of model availability. After initial history backfill completes, create one logical classification job for eligible records and process bounded batches of no more than five distinct merchant cases per provider request. Routine delta candidates are queued with a two-hour processing target. Explicit states include PENDING, RUNNING, CLASSIFIED, NEEDS_REVIEW, FAILED, and CANCELLED; jobs resume safely after restart. Late results for revoked consent, deleted records, or changed owner/revision shall be discarded. |
| FR-68 | Classifier input is limited to sanitized business merchant label up to 120 characters, verified direction, known payment method code, built-in category codes, and taxonomy version. It excludes amount, date, email/source ID, credentials, account/card data, personal counterparty, notes, arbitrary attributes, and custom labels. |
| FR-69 | Validate every response against a complete request-scoped case ID and allow-listed category code before applying it. Preserve provenance and invalidate affected summaries. |
| FR-70 | Pin provider route/deployment and disclose processing region. Apply bounded budgets and treat uncertainty conservatively. No automatic paid fallback, upgrade, or Marketplace purchase. |
| FR-71 | AI consent, cache, and eligibility are owner-scoped and versioned. A USER correction always wins. Execute the held-out quality suite T12 before enabling automatic classifications. |

**AC08 AI:** With either consent absent, verify zero provider calls for that purpose. Verify allow-list rejection, user override, invalid output, prompt-injection text, timeout, revocation, owner switch, revision change, bounded retry, and deterministic summary availability.

### 3.9 Privacy, account deletion, and data lifecycle

The user may review consent and connection state. Deleting a PAM workspace requires a fresh Google verification of the same linked issuer/subject plus explicit confirmation. The delete process shall revoke sessions and block in-flight Gmail, AI, and notification actions from recreating accessible data.

| ID | Requirement |
|---|---|
| FR-46 | Gmail disconnect stops new retrieval, clears or invalidates mailbox credentials, cancels/invalidate pending writes, and reports the result. Existing transactions follow the disclosed retention policy. |
| FR-47 | Before workspace deletion, the system shall request fresh Google reauthentication for the same identity already linked to that owner and a distinct explicit confirmation. Email equality alone is insufficient. |
| FR-48 | The app shall expose deletion status and explain retention/back-up expiry before confirmation. After deletion, protected owner data is inaccessible and connected jobs or sessions cannot recreate it. |
| FR-49 | The user shall be able to view Gmail, AI, and notification preference status, last successful import, and last AI processing time without seeing credentials. |
| FR-99 | Development/staging PAM accounts that are unlinked and contain only disposable test data require no migration feature. This SRS performs no reset or deletion of existing test data. A reset is a separate scheduled operation with a target environment and evidence. |

**AC09 Privacy:** Verify same-Google recent reauthentication, explicit second confirmation, denial, wrong Google identity, repeated request, in-flight import/model event cancellation, session revocation, and deletion status. A failure must not disclose protected data or silently delete another owner.

### 3.10 Widget and delta transaction notifications

Widgets are optional Android surfaces for a single bank selection and mirror the Home card’s month and financial values. Notifications are disabled by default and are triggered only for newly committed delta-import debit rows. Backfill, replay, duplicate, manual entry, skipped message, and historical repair do not trigger a new-transaction notification.

| ID | Requirement |
|---|---|
| FR-100 | A user may add one or more widgets, each bound to one selected bank. The widget shall show bank, month in WIB, gross outflow, gross inflow, signed net cash flow, and a comparable prior-period value when available. |
| FR-101 | A widget shall mirror the Home card’s arithmetic and comparison rules for the same owner, bank, and month. Tap opens Ringkasan for that bank/month after session verification. |
| FR-102 | Widget state shall distinguish signed-out, loading, fresh, stale/offline, empty, and error states. A prior owner’s snapshot is cleared on logout, owner switch, or workspace deletion. |
| FR-103 | Delta-import notifications shall be opt-in and default off. The server shall create a durable event only after a newly imported debit is committed. The event shall have stable identity and deduplication across retry and device delivery. |
| FR-104 | A cycle importing one new transaction may notify “Transaksi baru tercatat”; a group may notify the count only. Lock-screen text shall not include amount, merchant, email, account number, or transaction description. |
| FR-105 | Backfill, duplicate/replay, recovery, manual entry, credit, skipped/unresolved candidate, and Bank Lain shall not generate a new-transaction notification. |
| FR-106 | Tapping a notification shall verify current session and owner before opening one transaction or a filtered Transaksi list. If the row is unavailable or the owner changed, open a safe list state without prior-owner data. |
| FR-107 | Notification preference and Android permission are separate controls. Denied permission or disabled channel does not stop import. The UI shall explain how to change the OS setting. |

**AC10 Widget:** Compare widget and Home values/signs for each supported layout and bank; test month rollover in WIB, offline/stale state, signed-out state, tap routing, multiple widgets, logout and account switch.

**AC11 Notification:** With permission active, test an eligible delta import after server commit while PAM is foregrounded, backgrounded, and closed normally. Confirm event deduplication and generic text. Backfill, replay, duplicate, manual, invalid, Bank Lain, logout, account switch, revoked consent, and disabled permission produce no data leak or unintended event. Force-stop and OS-suppressed delivery are recorded separately; no guarantee is claimed for those conditions.

## 4 External interface requirements

### 4.1 User interfaces

| Screen or destination | Required content and actions |
|---|---|
| Welcome and account | “Lanjutkan dengan Google,” cancellation, safe session recovery, and no PAM email/password form. |
| Bank onboarding | Searchable curated catalog, multiple selections, “Bank Lain” custom name, and required continuation with at least one bank. |
| Gmail consent and connection | Separate Link Gmail/Skip choice, status, reauthorization, and disconnect. |
| Ringkasan | Month, update status icon, one swipeable bank card, primary outgoing, aligned smaller incoming, signed net, comparison, coverage, and empty/stale/error states. |
| Transaksi | One existing destination for transaction list, detail, manual form, search, filters, bank-specific drill-down, and “Semua bank.” Manual form shows a required bank choice. |
| Kategori | Owner-scoped list/detail/create/edit/delete/search, built-in semantics, user corrections, and category status. |
| Analisis | Separate consent, processor disclosure, deterministic-source reference, coverage, provisional/outdated state, and failure state. |
| Pengaturan | Selected bank management, Google identity, Gmail status/disconnect, consent, notification preference, privacy, and deletion. |
| Status pembaruan | One status-sheet entry point for progress, counts, last attempt/success, sync request, retry, and relink. Dismissal does not cancel Go. |
| Widget and system notification | Generic state without prior-owner data; OS permission remains explicit. |

FR-80 Android shall center page titles and keep Transaksi as the existing list and drill-down destination. A persistent top-bar status icon opens the same Status pembaruan sheet. A temporary status label may fade after two to three seconds; the icon retains an accessible TalkBack label. Settings remains in Pengaturan.

### 4.2 Hardware interfaces

The Android client uses display, touch, network, app-private storage, and Android Keystore. Widget rendering uses Android app-widget facilities. Notifications use Android notification channels and runtime permission where required. Optional biometric unlock supplements a PAM session and never replaces server authorization.

### 4.3 Software interfaces

Android calls versioned Go REST JSON over HTTPS for PAM identity, sessions, consent, selected banks, transactions, categories, import status, summaries, analyses, deletion, widget refresh, and notification preferences. Go verifies Google OIDC tokens, calls Gmail API with `gmail.readonly`, stores encrypted mailbox material, and persists normalized records to Turso/libSQL. Purpose-specific model adapters are separate. Android shall not directly connect to Turso or an AI provider.

The contract shall include stable safe errors (`code`, localized/safe message, retryable flag, and `correlationId`), owner-scoped not-found behavior, idempotency keys for retries, and revision checking for edits. Proposed defaults from the existing API contract are a 256 KB body, import batches up to 100 candidates, and pages up to 100 rows; final deployed contract must be versioned and verified.

### 4.4 Communications interfaces

NFR-03 Release paths use TLS with hostname/certificate verification. A development-only loopback route may use USB forwarding. The release client shall not ship that endpoint. Gmail and model calls use bounded deadlines, cancellation, and backoff. FCM is proposed for background notification delivery; the event must exist after database commit regardless of transport.

## 5 Other nonfunctional requirements

### 5.1 Performance

Performance targets use 10,000 transactions for one owner, 20 active API users, a 4 GB Android reference device, 10 Mbps link, and 150 ms maximum network RTT. Record warm/cold runs, API/database latency, indexes, and model latency separately.

| ID | Requirement |
|---|---|
| NFR-01 | Primary controls have at least 48 dp touch targets. Core flows remain usable at 200% font scale, expose TalkBack labels, and announce loading/error outcomes. Acceptance includes connect-status review, bank selection, transaction correction, summary, widget, and deletion navigation. |
| NFR-02 | Monetary values use Indonesian IDR display conventions while internal values remain exact integer minor units. |
| NFR-06 | Under the stated profile, dashboard is usable within 2 seconds at p95 over 30 launches and a filtered 50-row transaction page returns within 1 second at p95 over 30 requests. Report cold-start separately. |
| NFR-07 | A deterministic monthly aggregation of 10,000 rows completes within 2 seconds at p95 over 30 runs, excluding Gmail and model time. |
| NFR-08 | Gmail requests and worker batches have bounded deadlines and durable checkpoints. Report first backfill time, page progress, and email-to-storage lag separately. |
| NFR-09 | An AI job returns a result or terminal error within 90 seconds including at most one bounded regeneration. The client acknowledges job creation within 1 second. |

### 5.2 Safety and data quality

| ID | Requirement |
|---|---|
| NFR-10 | The system exposes no money-movement capability and never executes AI advice. Advice identifies period and limited coverage. |
| NFR-11 | Zero, empty, unavailable, stale, partial, and no-matching-email states remain distinct. No missing email evidence is presented as a verified zero bank activity. |
| NFR-12 | All ledger arithmetic and membership are deterministic and tested independently of AI. Models cannot change amount, bank, event time, direction, or USER category override. |
| NFR-04 | Parsed event time in Asia/Jakarta determines month. Gmail receipt time is transient diagnostic data; persistent opaque fingerprints and job metadata replace raw identifiers. Search uses an approved ingestion buffer for boundary messages. |
| NFR-05 | Gmail and API calls use bounded retry/backoff and honor rate limits. Revoked grants require relinking. PAM session recovery follows FR-62 and does not retry ambiguously. |
| NFR-13 | Email text, transaction text, provider output, and user labels are untrusted data. They cannot grant authority, reveal secrets, or supply executable instructions. |
| NFR-33 | Bank source must be a typed and validated relation. A bank name in free text cannot establish bank ownership. The UI and API shall reject transactions whose selected bank is not active for the owner. |
| NFR-34 | A notification event shall be durable only after the transaction commit and shall be deduplicated by stable event identity. Delivery shall be measured separately from Gmail polling and import completion. |

### 5.3 Security and privacy

| ID | Requirement |
|---|---|
| NFR-14 | Turso, OAuth, JWT, and AI secrets remain backend-only. Protect PAM refresh credentials with Android Keystore. Encrypt Gmail refresh material server-side. |
| NFR-15 | The financial window begins at 00:00 WIB on the date one calendar year before today, inclusive, and ends at the current instant, inclusive. A leap-day start clamps to February 28 in a non-leap year. Apply to backfill, data access, and date selection. Physical deletion remains report-only until the backup, restore, and deletion schedule is approved. |
| NFR-16 | Encrypt financial sensitive fields and backups at rest. Keystore protects client session material. Obscure financial content in release-screen previews. |
| NFR-17 | Every protected endpoint enforces owner access and per-user limits. Test object IDs, filters, pagination, background work, notification tokens, and deletion races with two USER owners. |
| NFR-18 | Logs contain safe request/job IDs, status, latency, and retry counts, but no Gmail body/subject/address, token, message ID, bank account/card number, merchant, personal name, note, or transaction description. Proposed pilot diagnostic retention is 30 days. |
| NFR-19 | Every AI request passes a purpose-specific allow-list immediately before transmission, verifies current consent and disclosed route, rejects forbidden nested fields, and disables provider prompt-body logging where supported. Processing region and retention are not overstated. |
| NFR-20 | Release builds disable debug endpoints and fixtures. CI checks secret leakage and dependency vulnerabilities. Critical/high findings are resolved or explicitly risk-accepted before release. |
| NFR-35 | Notification payloads contain no financial values or direct transaction details. Notification taps resolve through an authenticated API, and old owner/device associations are removed on logout, account switch, or deletion. |

### 5.4 Software quality and operations

| ID | Requirement |
|---|---|
| NFR-21 | Retry, crash, concurrent refresh, and import preserve records, bank relation, idempotency, and user overrides. Mutations and dependent-state invalidation are atomic or recoverable. |
| NFR-22 | Proposed hosted availability target is 99% per calendar month; it remains subject to the selected host. Gmail/model outage is reported separately from API/database outage. |
| NFR-23 | Before real-user operation, encrypted exports run at least daily. Restore drills demonstrate RPO ≤24 h and RTO ≤8 h, recover necessary keys, and invalidate sessions after restore. State retention and recovery limits. These are targets until proven. |
| NFR-24 | Every High FR and each NFR has a linked manual or automated result. Money, date boundary, authorization, bank scoping, and duplicate-import tests pass before release. |
| NFR-25 | In a five-person usability evaluation, at least four users find the last complete monthly summary and correct one category within three minutes without assistance. |
| NFR-26 | Gmail, database, FCM, and AI integrations use isolated adapters and versioned contracts. Provider failure preserves deterministic finance while API/database remain available. |
| NFR-27 | Go validates requests, bounds body/timeouts, cancels work, logs safely, exposes health/readiness, shuts down gracefully, and uses reproducible versioned configuration. |
| NFR-28 | **Retired in v0.8.** Cross-language PAM/password/ciphertext migration is not a feature requirement for disposable unlinked development/staging records. No automatic migration or reset is included. Any later production data migration requires a separate approved plan and tests. |
| NFR-29 | Category quality shall be measured on a human-labeled, merchant-disjoint holdout with per-class precision/recall/F1, automatic precision, abstention coverage, unknown-merchant errors, and failure rate. The proposed 95% automatic precision is a target, not a result. |
| NFR-30 | Classifier input/output tokens, timeout, bounded retry, and durable queue are finite. Proposed pilot settings are two concurrent calls, 20-second request timeout, USD 0.10 daily and USD 2 monthly application ceilings, pending current price verification. |
| NFR-31 | Pilot Go hosting shall have no additional fee and avoid billable GCP infrastructure for Gmail polling. Host and 24-hour service availability remain open until owner-approved and verified. |
| NFR-32 | Release evidence identifies Android build, Go commit, artifact hash, endpoint, environment, health/readiness result, persistent data check, restart recovery, redacted telemetry, OAuth redirect, and restore drill. |
| NFR-36 | Widget snapshots refresh after summary changes and at month rollover when the platform permits. Background update is best effort; a stale timestamp is visible. It must never relabel last month’s value as current. |
| NFR-37 | For normal closed-app operation with network and notification permission available, an eligible committed delta event shall be submitted through the selected transport and deduplicated. Record delivery latency and OS state. Force-stop, permission denial, channel disablement, and platform suppression are outside the delivery guarantee and are reported separately. |

## 6 Other requirements

### 6.1 Business rules

| ID | Rule |
|---|---|
| BR-01 | Calendar months use a half-open local interval `[month start, next month start)` in Asia/Jakarta. Parsed event time, not Gmail receipt time, determines month. |
| BR-02 | Gross inflow/outflow sum all active eligible posted CREDIT/DEBIT rows for the selected owner, bank, and period. New own-account transfers are excluded at entry; no new paired transfer records are created. |
| BR-03 | A user-entered refund is CREDIT cash flow. It may be linked to the related expense and reduce that category’s net expense in the refund month. An unlinked credit is never netted against unrelated expenses. Automatic email refund import is prohibited. |
| BR-04 | IDR uses exact integer minor units at two decimal places. Reject overflow; round only for display. Unsupported currency is flagged and excluded from IDR totals. |
| BR-05 | Import may be Complete only after every page of the configured query is processed. Complete describes query coverage only, not complete bank activity. |
| BR-06 | Analysis identifies supporting summary metrics and coverage. Multi-month trends require data for the referenced months. Classification may abstain. |
| BR-07 | Every manual income/expense references one active bank selection belonging to the owner. Bank catalog membership does not imply import support. Custom/other banks are manual-only. |
| BR-08 | An own-account transfer is outside new-recording scope. A transfer payment to another party remains a manual expense. Whether a separate transfer fee is an eligible expense and how historical transfers are treated remain open in OI-25. |
| BR-09 | Home card metrics, comparisons, and Transaksi drill-down use the same owner, bank, month, direction, and input revision. |
| BR-10 | Widget figures equal the Home card for the same bank, month, and revision, subject to a visible stale state. |
| BR-11 | Notification events apply only to opt-in new delta debit imports after database commit. Backfill, replay, manual, duplicate, credits, and Bank Lain are excluded. |

### 6.2 Data requirements

| ID | Requirement |
|---|---|
| DR-01 | Every finance entity carries owner identity; related owner IDs must match. Session identity establishes owner scope. |
| DR-02 | Transactions persist amount/currency, event time, direction, source, bank relation, method, category, fingerprint, parser/job provenance, revision, and allowed user annotations. Raw email, raw message ID, account/card number, and attachment are excluded. The bank relation is proposed because current schema lacks it. |
| DR-03 | Import jobs retain requested period, query/template version, processed page counts, timestamps, and safe matched/imported/duplicate/skipped/unresolved counters. No bank-balance entity is created. |
| DR-04 | Summary and analysis revisions link to the exact bank/month dataset revision. Transaction and category changes invalidate dependent reports. |
| DR-05 | Gmail body, headers, and message IDs are transient during ingestion. Persist normalized allow-listed values and opaque provenance only. AI purposes use separate payload schemas. |
| DR-06 | Bank catalog and owner selections use stable IDs. A transaction FK must reference an owner-selected bank identity or an immutable archived bank record. Custom bank labels are bounded and owner-scoped. |
| DR-07 | Notification preferences, device association, event key, and delivery state are proposed entities. Push payload has no financial value. Widget snapshots are local, minimal, and owner-bound. |
| DR-08 | Consent records distinguish Google sign-in, Gmail read-only, AI analysis, AI categorization, and notification preference. Signing in with Google does not grant Gmail or AI permission. |

### 6.3 Verification and acceptance traceability

| Suite | Coverage | Required evidence |
|---|---|---|
| T01 Identity and consent | FR-01–05, FR-51/53/57/58/62/72/73/81/82, NFR-17 | Google token validation, enrollment, owner isolation, session rotation/revoke, no password/admin route. |
| T02 Bank onboarding and manual association | FR-83–87/92/95, NFR-33, BR-07 | Search, alias, custom bank, at least one selection, manual bank required, owner mismatch rejection, archival behavior. |
| T03 Gmail OAuth and lifecycle | FR-06/07/09/10/46/54/55/74/79, DR-08 | OAuth state/PKCE, link/skip/disconnect/relink, owner scope, safe logs, manual use without Gmail. |
| T04 Source validation | FR-11–15/75/76/88–90, NFR-13, BR-05/07 | Production parser fixtures, exact source/method/status, no credit, no Bank Lain import, BRI/Jago remain gated until approved. |
| T05 Polling and import integrity | FR-16–22/91, NFR-08/15/21, BR-01/05, DR-02/03 | One-year WIB backfill, 15-minute target delta, pagination, cursor recovery, retry/dedupe, empty vs failed, status sheet, owner scope. |
| T06 Transaction and category CRUDS | FR-23–27/60/61/63/64/93/94/95, BR-03/04, DR-01/02/06 | Create/read/update/delete/search, category, manual credit/debit, selected bank, exact arithmetic, immutable source, revision and delete behavior. |
| T07 Summary/card | FR-28–33/77/78/96–98, NFR-06/07/11/12, BR-02/09 | Bank-scoped totals, card hierarchy, comparison edge cases, matching Transaksi filters, All banks view, consistent revision. |
| T08 AI analysis and category | FR-34–41/50/66–71, NFR-09/13/19/29/30, BR-06, DR-05 | Separate consent, allow-lists, evaluation, user override, no invented metrics, budget and timeout behavior. |
| T09 Deletion and retention | FR-47/48/99, NFR-14–20/23, DR-01/08 | Same-Google reauth, explicit confirm, no late resurrection, lifecycle/backup evidence, no test reset performed by specification work. |
| T10 Widget | FR-100–102, NFR-35/36/38, BR-10, DR-07 | One bank per widget, parity with Home, month rollover, stale/offline, logout and owner switch. |
| T11 Delta notification | FR-103–107, NFR-34/35/37, BR-11, DR-07/08 | Post-commit event, opt-in, generic payload, dedupe, foreground/background/closed-app device acceptance and excluded cases. |
| T12 AI category quality | FR-67/71, NFR-29/30 | Human-labeled merchant-disjoint test set, precision/recall/F1, coverage/abstention, provider failure and cost evidence. |
| T13 Academic and release review | NFR-24/31/32/38 and OI-27 | Original D.5/D.6/D.9 mapping, reviewer approval, build/API/SRS alignment, accessibility, hosting, backup and restore evidence. |

**AC12 Release traceability:** Each High FR and every NFR links to a test or a reviewer-approved reason for deferral. Final test results identify exact Android/Go builds, environment, data fixture set, and observation. A requirement appearing here is not marked PASS until evidence exists.

### 6.4 Delivery gates

1. **Design gate:** Product and academic review of v0.8, bank requirements, Home card, widget, notification behavior, and open transfer policy.
2. **Source gate:** Validate each bank/method/template with approved redacted samples; enable only accepted sources.
3. **Implementation gate:** Google-only enrollment/deletion, bank selection, bank-scoped transactions/summary, widget and notification data contracts are implemented and versioned.
4. **Device gate:** Physical Android test covers Google, manual finance, status sheet, closed-app delta, widget, OS permission, account switch, and deletion.
5. **Operations gate:** Host/price approval, secrets, health/readiness, backup/restore, retention, and release artifact identity are verified.
6. **Academic gate:** Resolve OI-27 against the original course guideline and record reviewer approval. No academic rubric compliance is inferred from this SRS alone.

No gate in this document has been completed by the act of writing the specification.

### 6.5 Academic compliance

The prior SRS recorded a potential mapping to D.5, D.6, and D.9. The original requirement wording and reviewer interpretation have not been confirmed for this revised candidate. OI-27 remains open. PAM v0.8 does not add budgets, attachments, or admin features to satisfy a possible rubric. The owner and academic reviewer must compare the original guideline with the approved project scope and decide any separate course deliverable. This section is an open mapping, not a compliance claim.

### 6.6 Implementation evidence and status

Status below is a planning distinction based on the reviewed Android commit `4dfb1b4`, Go commit `54618f9`, project evidence, and the 30 November revision register. It is not a fresh test run for v0.8.

| Area | Evidence/status | v0.8 interpretation |
|---|---|---|
| Prior SRS | v0.7 PDF/DOCX were submitted on 24 Nov 2026 and remain unchanged. | Historical baseline; not replaced by this candidate until approval. |
| Google identity | Google SSO and linked identity records exist in the reviewed source. | Partial implementation evidence; new account enrollment, no-password client, same-Google deletion reauth, and final physical UAT require v0.8 acceptance. |
| Gmail polling | Gmail API polling, history, and status work have recorded test evidence for one mailbox. | Existing evidence is scoped to recorded sources and tests; it does not prove every source, v0.8 one-year edge, or new-bank mapping. |
| Transactions | Go schema stores owner-scoped transactions with direction, source, amount, event time, category, fingerprint, and revision. | Current `transactions` schema has no bank FK. Bank-bound manual input/import and bank filters are target changes. |
| Bank catalog | Revision register describes a searchable curated catalog and a candidate data source. | Catalog, owner selections, and review snapshot are proposed; no live catalog implementation is claimed. |
| Summary | Android/API contain partial summary work. | New outgoing-first, bank-scoped Home card and matching filters remain target until verified. |
| AI | Consent and provider/classifier work have test records. | Held-out quality and production/account gates remain open; synthetic smoke is not quality proof. |
| Widget/notifications | CR-010 records a proposal and local fixture work; closed-app delivery is not evidenced. | Widget parity, durable post-commit event, FCM proposal, and physical UAT remain target. |
| Schema residue | Historical migrations contain budget, attachment, and admin tables. | Their presence is not product scope; v0.8 exposes no such user feature. |
| Academic, host, recovery | OI-27, host cost, and restore gates remain open. | No approval, launch, restore, or rubric result is implied. |

### 6.7 Open issues

| ID | Open decision or evidence | Owner / gate |
|---|---|---|
| OI-24 | Approve redacted Mandiri method samples and individual BRI/Jago source/template activation criteria. | Owner and QA; source gate |
| OI-25 | Decide how historical own-account transfers are classified and whether a separate transfer fee is a standalone debit. New own-account transfers remain excluded. | Owner and academic reviewer; design gate |
| OI-26 | Confirm the production host, no-additional-fee operation, TLS domain, backup/restore plan, and monthly cost. | Owner and operations; operations gate |
| OI-27 | Confirm original D.5, D.6, and D.9 wording with academic reviewer and approve any separate course mapping. | Owner and academic reviewer; academic gate |
| OI-28 | **Closed by v0.8 product decision:** a valid unlinked Google identity creates a new USER owner; PAM registration is not invite-only. | Product decision recorded 30 Nov 2026 |
| OI-29 | No migration feature is planned for unlinked disposable dev/staging accounts. A test-data reset remains a separate scheduled operation and has not been performed. | Owner and environment operator |
| OI-30 | Verify notification event/outbox design, FCM configuration, opt-in settings, and delivery with app closed normally on a physical device. | Android, Go, QA; device gate |
| OI-31 | Review and version the bank catalog snapshot, active names/aliases, custom-bank policy, and import-support flags. | Owner and backend lead; source gate |
| OI-32 | Resolve OI-27 and sign the candidate before v0.8 becomes the accepted SRS baseline. | Owner and academic reviewer |
| OI-33 | Decide whether referenced bank selections are archived, how custom names may be edited, and whether a user must retain one active bank after onboarding. Historical bank identity remains resolvable. | Owner and product reviewer; design gate |

## Appendix A Analysis models and data dictionary

Appendix A contains editable source diagrams and an editable data dictionary. A1–A3 are embedded PNG figures rendered from same-named `.excalidraw` sources in `docs/specifications/diagrams/v0.8/`. A4 is a Word table and is also represented in this Markdown source. Dashed boxes/relations mean proposed target structures; solid boxes/relations are present in the reviewed Go schema unless marked legacy/excluded.

### A1 Use Case

![A1 Use Case](diagrams/v0.8/A1_Use_Case.png)

**Figure A1.** USER account, bank selection, manual transaction, optional Gmail, summary, AI, widget, and notification use cases. External Google and Gmail access are separate from PAM authorization. Related requirements: FR-01–15, FR-26, FR-72–107.

### A2 Entity Relationship Diagram

![A2 ERD](diagrams/v0.8/A2_ERD.png)

**Figure A2.** Current Go entities are shown with solid outlines. Bank catalog/selection and notification entities are proposed and shown dashed. The current transaction schema has no `bank_id`; the v0.8 relationship is a target change. Legacy budget/attachment/admin entities are omitted from product ERD because they are outside scope. Related requirements: FR-02, FR-17–22, FR-56, FR-83–107, DR-01–08.

### A3 Activity Flow

![A3 Activity Flow](diagrams/v0.8/A3_Activity_Flow.png)

**Figure A3.** First-use Google onboarding, mandatory bank selection, manual income, optional Gmail read-only access, debit-only delta import, and post-commit notification decision. Labels show the required branches and exclusions. FCM is a proposed transport. Related requirements: FR-06–16, FR-26, FR-83–94, FR-103–107.

### A4 Editable data dictionary

The data dictionary distinguishes the reviewed schema (`Existing`) from v0.8 target additions (`Proposed`) and historical database residue (`Legacy / excluded`). Proposed fields are not represented as implemented. Sensitive fields are encrypted or stored as opaque hashes where stated.

| Entity / status | Field | Type / key | Meaning and constraints |
|---|---|---|---|
| `users` — Existing | `owner_id` | TEXT, PK | PAM owner identity; authoritative owner scope. |
| `users` — Existing | `email`, `display_name`, `status`, `role`, `auth_version`, timestamps | TEXT / INTEGER | Profile and account state. v0.8 role is USER only; legacy role column does not expose ADMIN. |
| `google_identities` — Existing | `issuer`, `subject` | TEXT, composite PK | Stable Google OIDC identity. Unique owner binding. Email is an attribute, not link authority. |
| `google_identities` — Existing | `owner_id` | TEXT, FK `users.owner_id`, UNIQUE | PAM owner associated with one Google identity. |
| `google_sso_nonces` — Existing | `nonce`, `expires_at`, `consumed_at` | TEXT, PK | Short-lived one-use token replay protection. |
| `auth_sessions` — Existing | `id`, `owner_id`, `family_id`, `expires_at`, `revoked_at` | TEXT, PK/FK | Active PAM session and refresh family state. |
| `refresh_tokens` — Existing | `token_hash`, `session_id`, `family_id`, `expires_at`, `revoked_at` | TEXT, hash/PK/FK | Hashed rotating refresh credential; raw value is not stored. |
| `account_keys` — Existing | owner and key version; sealed fingerprint key | TEXT/BLOB, PK/FK | Owner-scoped HMAC fingerprint key and version. |
| `consents` — Existing | `owner_id`, `purpose`, `decision`, `notice_version`, `created_at` | TEXT; owner-scoped, no declared owner FK in migration 008 | Consent ledger. v0.8 purposes: Gmail, aggregate AI, categorization; notification opt-in is proposed separately. |
| `gmail_connections` — Existing | `id`, `owner_id`, `state`, `scope`, cursor, sync timestamps | TEXT, PK/FK | One owner-scoped Gmail connection and polling state. |
| `gmail_connections` — Existing | mailbox/token encrypted columns and key versions | BLOB/INTEGER | Encrypted mailbox address and refresh token; no raw credential field. |
| `gmail_oauth_states` — Existing | `id`, owner, state hash, encrypted PKCE verifier, expiry, consumed time | TEXT/BLOB, PK/FK | Single-use OAuth callback state. |
| `gmail_sync_jobs` — Existing | `id`, `owner_id`, kind, `period_start`, `period_end`, state, counts, times | TEXT/INTEGER, PK/FK | Backfill/delta progress and safe counts. |
| `categories` — Existing | `id`, `owner_id`, `code`, `kind`, revision, timestamps, deleted time | TEXT/INTEGER, PK/FK | Owner-scoped semantic category and lifecycle. |
| `categories` — Existing | encrypted label and attributes; color/builtin | BLOB/TEXT | User-facing label and bounded attributes; encrypted label/attributes. |
| `transactions` — Existing | `id`, `owner_id`, `category_id`, direction, source | TEXT, PK/FK | Posted transaction and owner/category relation. Source is EMAIL or MANUAL. Import job linkage is provenance, not a declared `job_id` FK. |
| `transactions` — Existing | `amount_minor`, currency, `event_at_ms`, `month_id`, status | INTEGER/TEXT | Exact positive IDR amount, event time, Jakarta month, posted status. |
| `transactions` — Existing | fingerprint, parser version/confidence, category origin, revision | TEXT/REAL/INTEGER | Deduplication and classification provenance. |
| `transactions` — Existing | sensitive ciphertext/IV/tag/key version | BLOB/INTEGER | Encrypted description, merchant, note, and allowed attributes. |
| `transactions` — Existing | internal-transfer flag, linked-refund ID, lifecycle timestamps | INTEGER/TEXT/FK | Historical behavior and refund linkage; v0.8 does not create new own-account transfers. The composite `(owner_id, linked_refund_of)` relationship is declared. |
| `transactions` — **Proposed** | `bank_id` | TEXT, FK to `user_banks` or stable bank identity | Required source/selected bank for each manual row; target addition absent in reviewed schema. |
| `transactions` — **Proposed** | `method_code` | TEXT | Verified import method or manual payment method such as QRIS/TRANSFER; separate from bank and direction. |
| `bank_catalog` — **Proposed** | `bank_id`, code, display name, aliases, active flag, revision | TEXT/JSON/INTEGER, PK | Curated, versioned Indonesia institution list served by PAM. “Bank Lain” supports a custom label. |
| `user_banks` — **Proposed** | `owner_id`, `bank_id`, custom name, selected/archived times | TEXT, composite key/FK | User’s selected banks. Unique owner relation; archival preserves history. |
| `import_jobs` — Existing | owner, month, state, template version, page/count fields | TEXT/INTEGER, PK/FK | Server import query progress and result counts. |
| `import_batches` — Existing | owner, job, batch key, request hash, counts | TEXT, PK/FK/UNIQUE | Idempotent import batch acknowledgment. |
| `import_skipped` — Existing | owner, job, reason code, ordinals, created time | TEXT/INTEGER, PK/FK | Safe skip reason only; no subject/body. |
| `month_revisions` — Existing | owner, month, revision, updated time | TEXT/INTEGER, composite PK/FK | Input revision used by summary/analysis invalidation. |
| `summaries` — Existing | owner, month, input revision, coverage, encrypted values | TEXT/BLOB, PK/FK | Cached monthly summary and source revision; add bank scope as target if cached. |
| `analyses` — Existing | owner, month, summary, revision, consent, provider/model, status | TEXT, PK/FK | Accepted AI result provenance and cache identity. |
| `category_jobs`, cache, usage, reservations, queue — Existing | owner, transaction, state, revision, version fields | TEXT/INTEGER | Durable bounded classification support and cache/budget state. |
| `deletion_requests` — Existing | owner, state, request/completion times | TEXT, PK/FK | Workspace deletion lifecycle. Reauth evidence and explicit confirmation are required by target API. |
| `notification_preferences` — **Proposed** | owner, enabled, updated time, notice version | TEXT/INTEGER/FK | User opt-in for new delta-import notifications; default disabled. |
| `device_registrations` — **Proposed** | owner, opaque device ID, push token reference/hash, platform, active time | TEXT, PK/FK | Owner-bound device endpoint; raw tokens kept protected and revocable. |
| `notification_events` — **Proposed** | event ID/key, owner, transaction IDs/count, created/committed/sent times, state | TEXT/INTEGER, PK/FK/UNIQUE | Durable post-commit delta event with stable dedupe key and safe grouping. |
| Widget snapshot — **Proposed, local** | owner marker, bank ID, month, summary values, revision, updated time | app-private cache | Minimal Home-card snapshot. Cleared on logout, owner switch, or deletion. |
| `budget_plans`, `budget_limits` — Legacy / excluded | prior budget fields | Existing schema | Not a v0.8 product entity or route; presence in migrations does not authorize budget UI or operations. |
| `attachments`, `attachments_v2` — Legacy / excluded | prior file metadata | Existing schema | Attachments and OCR are outside v0.8 scope; no file feature is exposed. |
| `admin_invitations`, `admin_audit` — Legacy / excluded | prior admin provisioning/audit fields | Existing schema | Admin role and admin interface are outside scope; USER is the only product role. |

## Appendix B Worked financial example

All values are synthetic IDR examples. They demonstrate calculation only and do not imply complete bank coverage.

| Record | Bank | Direction | Amount (IDR) | Source / category |
|---|---|---|---:|---|
| Salary | Mandiri | CREDIT | 5,000,000 | Manual / income |
| Housing payment | Mandiri | DEBIT | 1,000,000 | Manual / housing |
| Imported QRIS payment | Mandiri | DEBIT | 200,000 | Verified delta / uncategorized |
| Linked housing refund | Mandiri | CREDIT | 100,000 | Manual / housing refund |
| BRI groceries | BRI | DEBIT | 350,000 | Manual / groceries |

For the Mandiri card, gross inflow is IDR 5,100,000, gross outflow is IDR 1,200,000, and net cash flow is **+IDR 3,900,000**. BRI figures do not affect Mandiri. The BRI record is manual unless and until a validated supported import source is enabled. The linked refund changes classified net housing expense but does not alter gross inflow/outflow arithmetic.

## Appendix C Open issues

Appendix C mirrors the OI list in Section 6.7. OI-25 transfer history/fees, OI-27 academic mapping, OI-30 closed-app notification delivery, OI-31 bank catalog review, and OI-26 hosting/restore remain open. The document may become the approved baseline only after the owner and academic reviewer sign the intended scope and the open issue disposition is recorded.
