// Writes src/environments/environment.ts from the API_URL environment variable.
// If API_URL is not set, the committed placeholder file is left untouched.
import { writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const apiUrl = (process.env.API_URL ?? '').trim().replace(/\/+$/, '');

if (!apiUrl) {
  console.log('[set-env] API_URL not set; keeping existing environment.ts');
} else if (!/^https?:\/\/[^\s'"`\\]+$/.test(apiUrl)) {
  console.error('[set-env] API_URL must be an http(s) URL without spaces or quotes');
  process.exit(1);
} else {
  const target = join(dirname(fileURLToPath(import.meta.url)), '..', 'src', 'environments', 'environment.ts');
  const content = `export const environment = {\n  production: true,\n  apiUrl: '${apiUrl}',\n};\n`;
  writeFileSync(target, content, 'utf8');
  console.log('[set-env] wrote environment.ts');
}
