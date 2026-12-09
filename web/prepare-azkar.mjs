import { readFile, writeFile } from 'node:fs/promises';

const assets = new URL('../feature/src/main/assets/', import.meta.url);
const read = async name => JSON.parse(await readFile(new URL(name, assets), 'utf8'));
const [daily, sleep] = await Promise.all([read('daily_azkar.json'), read('verified_sleep_azkar.json')]);
const rows = daily.map(({ legacyTitle, legacyText, ...entry }) => entry);
rows.push(...sleep.map((entry, index) => ({ ...entry, id: 'night-' + (index + 1) })));
await writeFile(new URL('./public/assets/data/azkar_library.json', import.meta.url), JSON.stringify(rows, null, 2) + '\n');
