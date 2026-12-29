import { readFile, writeFile } from 'node:fs/promises';

const release = await readFile(new URL('../version.properties', import.meta.url), 'utf8');
const version = release.match(/^versionName=([\d.]+)$/m)?.[1];
if (!version) throw new Error('Missing versionName in version.properties.');
const revision = process.env.IHSAN_BUILD_ID || process.env.COMMIT_REF || process.env.GITHUB_SHA || 'local';
const build = revision.slice(0, 16).replace(/[^A-Za-z0-9-]/g, '') || 'local';
await writeFile(new URL('./public/build.json', import.meta.url), JSON.stringify({ version, build }) + '\n');
