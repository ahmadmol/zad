import { readFile, writeFile } from 'node:fs/promises';

const source = new URL('../feature/src/main/assets/hadeethenc_ar_v1.7.0.json', import.meta.url);
const output = new URL('./public/assets/data/', import.meta.url);
const { publisher_notice, records } = JSON.parse(await readFile(source, 'utf8'));
const batchSize = 150;
const index = [];
const files = [];

for (let offset = 0; offset < records.length; offset += batchSize) {
  const batch = Math.floor(offset / batchSize) + 1;
  const entries = records.slice(offset, offset + batchSize);
  for (const { id, title, grade, takhrij } of entries) index.push({ id, title, grade, takhrij, batch });
  files.push(writeFile(new URL(`hadith-${batch}.json`, output), JSON.stringify({ publisher_notice, records: entries })));
}

files.push(writeFile(new URL('hadith_index.json', output), JSON.stringify({ publisher_notice, records: index })));
await Promise.all(files);
