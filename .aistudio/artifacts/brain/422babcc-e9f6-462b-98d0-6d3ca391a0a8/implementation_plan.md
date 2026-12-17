# Folio — Editorial Bookmark Library

Folio is a personal bookmark archive designed with a warm editorial paper-and-ink aesthetic that lets you save, categorize, tag, search, and revisit web links across devices. Powered by Google Sign-In and Cloud Firestore, your curated library stays synchronized in real time while offering a switchable card grid and compact list reading experience.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All core product and aesthetic choices from our planning interview are locked in below. Approving this plan will initiate Firebase setup (requiring your one-click confirmation in the Firebase provisioning prompt) and build the full application.

- **Confirmed Decision 1 — Storage & Sync**: Cloud sync with sign-in across devices using **Firebase Authentication (Google Sign-In)** and **Cloud Firestore**.
- **Confirmed Decision 2 — Visual Aesthetic**: **Warm editorial paper and ink** — archival warm paper canvas (`#FBF9F5`), warm limestone structural surfaces (`#EBE6DF` / `#F3EFE8`), deep charcoal ink (`#1C1917`), and a disciplined terracotta/bronze editorial accent (`#9A3412`), paired with `Fraunces` (editorial display serif), `Plus Jakarta Sans` (crisp UI & body sans), and `JetBrains Mono` (tabular counts, timestamps, and hostnames).
- **Confirmed Decision 3 — Link Entry**: **Manual title is enough** — fast, zero-friction form accepting URL, Title, Category, Tags, and optional personal notes or favorite pinning, without external scraping or AI latency.
- **Confirmed Decision 4 — Browsing Layout**: **Switchable card grid and compact list** inside a clean workspace shell with a left taxonomy rail (All Links, Favorites, Categories, Tags) and instant search/sort toolbar.

---

## 1. Overview & Core Concept

- **What It Does**: Folio gives readers, researchers, and builders a calm, tactile place to archive links by assigning each bookmark a primary **Category** (single curated folder/shelf) and multiple flexible **Tags** (cross-cutting topics), plus optional editorial notes and favorites.
- **Target Audience / Persona**: Individuals who collect articles, documentation, design references, and tools across desktop and mobile devices and want an uncluttered, book-like index rather than noisy browser bookmark bars.
- **Key Value**: Fast manual capture, instant multi-facet filtering (Category + Tag + Search + Favorites), and cross-device cloud persistence without visual clutter.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Welcome & Sign-In Gate (Unauthenticated State)**:
   - Visitors land on a clean editorial welcome folio showcasing Folio's warm paper canvas, a concise summary of the workflow, and a single **"Sign in with Google"** primary action button.
2. **Populated Workspace & Browsing**:
   - **Left Taxonomy Rail (`260px` desktop / slide-over drawer mobile)**:
     - Top views: *All Bookmarks*, *Favorites*, and *Uncategorized* with tabular item counts.
     - **Categories** section: Create, rename, or delete categories; clicking a category scopes the main list.
     - **Tags** section: Clickable tag index (`#design`, `#systems`, etc.) supporting multi-tag intersection or quick filtering, with tabular counts.
   - **Top Bar (Strict 3-Zone Contract)**:
     - Brand wordmark (`Folio`) on the left, contextual section links (`Library`, `Categories`, `Tags`, `Shortcuts`) in the center, and a single primary **`+ Add Bookmark`** action button on the right (plus a clean account sign-out menu inside the sidebar/account footer).
   - **Workspace Toolbar (Above Content)**:
     - Live search input (matches title, URL/domain, notes, and tags), active filter summary with one-click clear, sort selector (`Newest`, `Oldest`, `Title A–Z`), and a segmented **Grid / List** view toggle.
   - **Switchable Views**:
     - **Card Grid**: Editorial single-elevation paper cards (`1px` warm hairline border, generous padding) leading directly with the bookmark title, unboxed inline metadata (`domain · Category · Date` separated by `·`), optional 2-line personal note, subtle inline tag tokens, and quick actions (Open external link, Favorite toggle, Edit, Delete).
     - **Compact List**: High-density `44px–52px` archival index rows with aligned columns for Title + Domain, Category, Tags, Date added (`tabular-nums`), and inline hover actions.
3. **Add / Edit Bookmark Modal & Quick-Manage Flows**:
   - Clicking **`+ Add Bookmark`** opens a focused modal with URL validation (auto-normalizing `https://` if omitted and previewing extracted hostname), manual Title input, Category selector (with inline "+ New Category" creation), interactive Tag input (autocomplete from existing tags + Enter/comma to add up to 10 tags), optional Note, and Favorite toggle.
   - **Empty States**: Distinct editorial empty states for brand-new libraries (with a primary `"Save Your First Bookmark"` CTA and optional one-click `"Load Sample Library"` starter action) and zero-match filter states (`"Clear Filters"`).
   - **Error & Loading States**: Skeleton rows/cards matching exact layout geometry while Firestore syncs, plus an inline error banner and React Error Boundary for permission or network issues.

### Visual Identity & Theme

- **Aesthetic Direction**: Archival editorial monograph meets structured productivity catalog—tactile warm paper, crisp ink typography, hairline dividers, and generous breathing room.
- **Color Palette & Mood (60-30-10 Rule)**:
  - **60% Dominant Canvas**: Archival warm paper (`#FBF9F5`)
  - **30% Structural Surfaces**: Soft parchment rail (`#F3EFE8`), crisp paper cards (`#FFFFFF`), hairline limestone dividers (`#E5DFD5`), charcoal ink (`#1C1917`), and muted stone secondary text (`#6B645C`)
  - **10% Accent Budget**: Warm terracotta ink (`#9A3412`, hover `#7C2D12`) reserved strictly for primary CTAs, active navigation/view toggles, and focused inputs
- **Typography & Hierarchy**:
  - **Display & Headings**: `Fraunces` (editorial serif, weights 500–600, `text-wrap: balance`)
  - **Body & Controls**: `Plus Jakarta Sans` (clean sans-serif, weights 400–600, single-line `whitespace-nowrap` controls)
  - **Tabular Metrics & URLs**: `JetBrains Mono` (`tabular-nums` for counts, dates, and clean domain labels)
- **Zero-Pill & Anti-Slop Discipline**:
  - Bookmark categories, dates, and domains render as unboxed inline typography separated by middots (`·`), never wrapped in rounded candy pill sandwiches.
  - Maximum 1 level of card elevation (`border border-[#E5DFD5]` with subtle hover border darkening, no thick left accent stripes, no status dots, no fake telemetry).

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Cloud Persistence & Auth**:
  - *Chosen Approach*: Firebase Authentication (Google Sign-In via `signInWithPopup`) + Cloud Firestore scoped strictly per authenticated `uid`.
  - *Why*: Delivers reliable real-time cross-device sync, works cleanly inside iframe environments, and enforces zero-trust server-side ownership rules.
  - *Alternatives Considered*: `localStorage` only (rejected per user preference for cross-device sync).
- **Decision 2 — Manual Title Capture Without Backend Scraping**:
  - *Chosen Approach*: Client-side URL normalization and hostname extraction combined with manual title, category, tags, and optional notes.
  - *Why*: Instantaneous saving with zero CORS/bot-block failures and cleaner user-authored titles.
- **Decision 3 — Category Reference + Bounded Tag Array**:
  - *Chosen Approach*: Each user stores `categories` documents in a user-scoped collection/subcollection and `bookmarks` documents referencing an optional `categoryId` plus an array of normalized lowercase tag strings (capped at 10 tags per bookmark).
  - *Why*: Keeps queries fast, supports renaming/deleting categories cleanly (clearing or reassigning bookmarks), and enforces strict Firestore security validation on array size and element constraints.

---

## 4. Technical Architecture & Data Strategy

### System & Component Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         Firebase Auth & Firestore                        │
│  • Google Sign-In (onAuthStateChanged readiness gate)                   │
│  • users/{userId}/categories/{categoryId}                               │
│  • users/{userId}/bookmarks/{bookmarkId}                                │
│  • Hardened Firestore Security Rules (owner-only + schema validation)   │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ live onSnapshot (auth-gated & bounded)
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                        App Shell & Error Boundary                       │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ Top Bar (Brand: Folio │ Section Nav │ Primary CTA: + Add Bookmark)│  │
│  └───────────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────┐  ┌─────────────────────────────────────────┐  │
│  │ Taxonomy Rail        │  │ Main Workspace Viewport                 │  │
│  │ • All / Favorites    │  │ • Search, Active Filters, Sort,         │  │
│  │ • Categories (CRUD)  │  │   Grid/List View Switcher               │  │
│  │ • Multi-Tag Index    │  │ • Switchable Bookmark Grid or List      │  │
│  │ • Account / Sign Out │  │ • Empty, Loading & Error States         │  │
│  └──────────────────────┘  └─────────────────────────────────────────┘  │
│                                                                         │
│  ┌──────────────────────┐  ┌─────────────────────────────────────────┐  │
│  │ Bookmark Modal       │  │ Category Manager Modal / Inline Editor  │  │
│  │ • URL, Title, Note   │  │ • Create, Rename, Delete Category       │  │
│  │ • Category + Tags    │  │   (safely unlinks affected bookmarks)   │  │
│  └──────────────────────┘  └─────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State

- **`UserProfile` (`users/{userId}`)**:
  - Stores basic profile metadata (`uid`, `displayName`, `createdAt`) strictly readable/writable only by the owning user.
- **`Category` (`users/{userId}/categories/{categoryId}`)**:
  - `id`: document ID (validated alphanumeric/underscore/hyphen)
  - `userId`: owner UID (must match `request.auth.uid`, immutable)
  - `name`: string (`1–40` chars, unique per user enforced in client UX)
  - `createdAt`, `updatedAt`: Firestore server timestamps (`request.time`)
- **`Bookmark` (`users/{userId}/bookmarks/{bookmarkId}`)**:
  - `id`: document ID
  - `userId`: owner UID (immutable)
  - `url`: validated `http://` or `https://` URL string (`<= 2048` chars)
  - `domain`: parsed hostname string (`<= 255` chars)
  - `title`: manual title string (`1–160` chars)
  - `note`: optional personal note string (`<= 500` chars)
  - `categoryId`: optional string referencing an existing category ID (or `null` for Uncategorized)
  - `tags`: bounded string array (`0–10` tags, deduplicated lowercase)
  - `isFavorite`: boolean
  - `createdAt`, `updatedAt`: Firestore server timestamps

### Interactive Component & State Mapping

- **Auth Gate**: Tracks `authReady` and `currentUser` via `onAuthStateChanged`; Firestore `onSnapshot` subscriptions only attach once `authReady && currentUser` and are cleaned up on unmount/sign-out.
- **Taxonomy Filtering**: Local derived state computes category and tag counts (`tabular-nums`) from the synced user bookmark list, and filters instantaneously by View (`all` / `favorites` / `uncategorized`), selected `categoryId`, selected `tags[]` (AND/match-all filtering with clear indicators), and search query.
- **Category CRUD**: Creating a category validates uniqueness and writes to Firestore; renaming updates the category doc (`updatedAt: serverTimestamp()`); deleting a category runs a batched update to clear `categoryId: null` on affected bookmarks before deleting the category doc so no orphaned references remain.
- **Bookmark CRUD**: Add/Edit form validates URL syntax, trims title and note, normalizes tags, and persists via `addDoc`/`updateDoc` wrapped with structured Firestore error handling (`OperationType`, `FirestoreErrorInfo`, `handleFirestoreError`). Favorite toggling performs a targeted single-field `updateDoc` (`isFavorite`, `updatedAt`).
- **Security & Quota Efficiency**: Security rules enforce `isOwner(userId)` + `email_verified == true`, strict key allowlists (`hasAll`/`hasOnly` on create, `affectedKeys().hasOnly(...)` on update), string length bounds, bounded tag array checks, server timestamp verification (`request.time`), and explicit query limits (`limit(200)`).
