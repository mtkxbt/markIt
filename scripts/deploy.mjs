import { execSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import dotenv from 'dotenv';

const root = process.cwd();
for (const envFile of ['.env', '.env.local', '.env.production', '.env.production.local']) {
  const fullPath = path.join(root, envFile);
  if (fs.existsSync(fullPath)) {
    dotenv.config({ path: fullPath, override: true });
  }
}

const supabaseUrl = (process.env.VITE_SUPABASE_URL || '').trim();
const supabaseKey = (
  process.env.VITE_SUPABASE_PUBLISHABLE_KEY ||
  process.env.VITE_SUPABASE_ANON_KEY ||
  ''
).trim();

if (
  !supabaseUrl ||
  !supabaseKey ||
  supabaseUrl.includes('YOUR_PROJECT_REF') ||
  supabaseKey.includes('YOUR_SUPABASE_')
) {
  console.error(
    'Missing valid VITE_SUPABASE_URL and VITE_SUPABASE_PUBLISHABLE_KEY (or VITE_SUPABASE_ANON_KEY) in .env.',
  );
  process.exit(1);
}

execSync('npx vite build', { stdio: 'inherit', env: process.env });
execSync('npx wrangler deploy', { stdio: 'inherit', env: process.env });
