import { readFile } from 'node:fs/promises';

const androidAssets = new URL('../feature/src/main/assets/', import.meta.url);
const webAssets = new URL('./public/assets/data/', import.meta.url);
const sharedAssets = new Map(
  ['quran_full.json', 'mushaf_page_starts.json', 'quran_juz_starts.json', 'verified_duas.json']
    .map(name => [name, new URL(name, androidAssets)]),
);
sharedAssets.set('timezone_grid.json', new URL('../feature/src/main/resources/ihsan/timezone_grid.json', import.meta.url));

for (const [name, androidPath] of sharedAssets) {
  const [android, web] = await Promise.all([readFile(androidPath, 'utf8'), readFile(new URL(name, webAssets), 'utf8')]);
  if (android.replaceAll('\r\n', '\n') !== web.replaceAll('\r\n', '\n')) {
    throw new Error(`${name} differs between Android and the website.`);
  }
}
process.argv.push('--check');
await import('./prepare-azkar.mjs');
console.log('Android and web content match.');
