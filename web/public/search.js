import { tabs, descriptions } from './catalog.js';
import { load, normalize, arNum } from './state.js';

const aliases = {
  prayer: 'الأذان المؤذن الفجر الظهر العصر المغرب العشاء', qibla: 'بوصلة القبلة الكعبة',
  quran: 'المصحف التلاوة', tasbih: 'المسبحة سبحة', duas: 'دعاء', hadith: 'حديث',
  calendar: 'التاريخ', community: 'مبادرة', settings: 'الإعدادات التفضيلات الخط الوضع الداكن المظهر',
  live: 'مكة المدينة المسجد الحرام النبوي', favorites: 'المفضلة'
};

export function matcher(query) {
  const words = normalize(query).split(/\s+/).filter(Boolean);
  return (...fields) => {
    const text = normalize(fields.join(' '));
    return words.every(word => text.includes(word));
  };
}

export function matchingTabs(query) {
  const match = matcher(query);
  return tabs.filter(([id, title]) => match(title, descriptions[id], aliases[id]));
}

export function matchingSurahs(rows, query) {
  const term = normalize(query).replace(/^سوره\s+/, '');
  const match = matcher(term);
  return rows.filter(row => /^\d+$/.test(term) ? row.id === Number(term) : match(row.name, row.englishName));
}

// Keep normalized keys separate from the original text rendered by the reader.
const indices = new WeakMap();
function lookup(rows, words, fields, result) {
  if (!indices.has(rows)) indices.set(rows, rows.map(row => normalize(fields(row).join(' '))));
  const keys = indices.get(rows);
  const hits = [];
  for (let i = 0; i < rows.length && hits.length < 5; i++) {
    if (words.every(word => keys[i].includes(word))) hits.push(result(rows[i]));
  }
  return hits;
}

let verses;
export async function searchLibrary(term) {
  const words = term.split(/\s+/);
  const ref = term.match(/^(\d{1,3})\s*[:/]\s*(\d{1,3})$/);
  const results = matchingTabs(term).map(([id, title, symbol]) => [id, title, symbol, 'خدمة']);
  const tasks = [
    load('quran').then(({ surahs }) => matchingSurahs(surahs, term).slice(0, 6)
      .map(row => ['quran/' + row.id, 'سورة ' + row.name, 'book', 'القرآن الكريم'])),
  ];
  if (term.length > 1 && !/^\d+$/.test(term)) tasks.push(
    load('quran_full').then(chapters => {
      const hit = ({ chapter, verse }) => [`quran/${chapter.id}/${verse.id}`, verse.text, 'book',
        `سورة ${chapter.name}، الآية ${arNum(verse.id)}`];
      if (ref) {
        const chapter = chapters.find(row => row.id === Number(ref[1]));
        const verse = chapter?.verses.find(row => row.id === Number(ref[2]));
        return verse ? [hit({ chapter, verse })] : [];
      }
      verses ??= chapters.flatMap(chapter => chapter.verses.map(verse => ({ chapter, verse })));
      return lookup(verses, words, ({ verse }) => [verse.text], hit);
    }),
    load('azkar_library').then(rows => lookup(rows, words, r => [r.title, r.category, r.text],
      r => [`azkar/${encodeURIComponent(r.category)}/${r.id}`, r.title, 'spark', r.category])),
    load('verified_duas').then(rows => lookup(rows, words, r => [r.title, r.category, r.text, r.reference, r.source],
      r => ['duas/' + r.id, r.title, 'hands', r.category])),
    load('asma').then(rows => lookup(rows, words, r => [r.name, r.explanation, r.transliteration],
      r => ['asma/' + r.id, r.name, 'flower', 'أسماء الله الحسنى'])),
    load('hadith_index').then(({ records }) => lookup(records, words, r => [r.title, r.grade, r.takhrij],
      r => ['hadith/' + r.id, r.title, 'scroll', 'حديث نبوي']))
  );
  const groups = await Promise.allSettled(tasks);
  for (const group of groups) if (group.status === 'fulfilled') results.push(...group.value);
  return { results, partial: groups.some(group => group.status === 'rejected') };
}
