# markIt

**markIt** is a minimalist personal bookmark manager built with **React**, **TypeScript**, **Tailwind CSS**, and **Supabase**, designed for fast capture, clean categorization, instant search, and real-time multi-device sync.

---

## Features

- **Account Auth & Recovery**: Email/password sign-in, account creation with live password rules, password reset, and recovery mode powered by Supabase Auth.
- **Per-User Vault Isolation**: Bookmarks and categories are stored in PostgreSQL and isolated per user with strict Row Level Security (`auth.uid() = user_id`).
- **Real-Time Sync**: Changes to bookmarks, favorites, and categories sync automatically across open tabs and devices via Supabase Realtime.
- **Instant Search & Filtering**: Filter by **Bookmarks**, **Favorites**, **Uncategorized**, or any custom **Category**, and search across titles, domains, URLs, notes, and category names.
- **Bookmark Cards & Categories**: Save links with notes and categories, toggle favorites, expand timestamps/notes inline, and manage categories cleanly.
- **Light & Dark Mode**: Automatic system preference detection with a persistent theme toggle.

---

## Tech Stack

- **Frontend**: React 19, TypeScript, Vite 8, Tailwind CSS v4, Lucide Icons
- **Backend / Database**: Supabase (Auth, PostgreSQL + RLS, Realtime)
- **Hosting**: Cloudflare Workers Static Assets (`wrangler.jsonc`)

---

## Prerequisites

- **Node.js** 20+ and **npm**
- A **Supabase** project (for authentication, database persistence, and realtime sync)

---

## Clone, Setup & Run

### 1. Clone the Repository
```bash
git clone https://github.com/<YOUR_GITHUB_USERNAME>/markit.git
cd markit
```

### 2. Install Dependencies
```bash
npm install
```

### 3. Configure Environment Variables
Copy `.env.example` to `.env` and fill in your Supabase project credentials:
```bash
cp .env.example .env
```

```env
VITE_SUPABASE_URL="https://YOUR_PROJECT_REF.supabase.co"
VITE_SUPABASE_PUBLISHABLE_KEY="YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY"
```

### 4. Initialize the Supabase Database
1. Open your **Supabase Dashboard → SQL Editor → New query**.
2. Paste and run the contents of `supabase/schema.sql` to create the `categories` and `bookmarks` tables, triggers, Row Level Security policies, and Realtime publication.
3. In **Authentication → URL Configuration**, add your local (`http://localhost:3000`) and production URLs to **Redirect URLs**.

### 5. Run the Development Server
```bash
npm run dev
```
Open `http://localhost:3000` in your browser.

---

## Build & Scripts

```bash
npm run lint     # Type-check with TypeScript (tsc --noEmit)
npm run build    # Build production static bundle into ./dist
npm run preview  # Preview the production build locally
npm run deploy   # Validate env vars, build, and deploy via Wrangler
```
