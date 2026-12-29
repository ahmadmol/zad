import { readFile, writeFile } from 'node:fs/promises';

const assets = new URL('../feature/src/main/assets/', import.meta.url);
const read = async name => JSON.parse(await readFile(new URL(name, assets), 'utf8'));
const [daily, sleep] = await Promise.all([read('daily_azkar.json'), read('verified_sleep_azkar.json')]);
const rows = daily.map(({ legacyTitle, legacyText, ...entry }) => entry);
rows.push(...sleep.map((entry, index) => ({ ...entry, id: 'night-' + (index + 1) })));
const output = new URL('./public/assets/data/azkar_library.json', import.meta.url);
const content = JSON.stringify(rows, null, 2) + '\n';
if (process.argv.includes('--check')) {
  if ((await readFile(output, 'utf8')).replaceAll('\r\n', '\n') !== content) {
    throw new Error('Regenerate azkar_library.json with node web/prepare-azkar.mjs.');
  }
} else {
  await writeFile(output, content);
}
