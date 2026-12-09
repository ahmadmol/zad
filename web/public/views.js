import { tabs, descriptions, cityList, methods, dailyItems, phrases, icon } from './catalog.js';
import { state, load, currentCity, schedule, timeLabel, dateKey, civilDate, localDayLabel, hijri, arNum, dailyVerse, azkarDay, normalize, esc, bearing } from './state.js';
import { logPrayers, recentDays, logged } from './prayer-log.js';
import { positionLabel, readReading } from './reading.js';

const asset = '/assets/media/';
export const href = (route = 'home') => '#/' + route;
const navItems = Object.fromEntries(tabs.map(([id, title, symbol]) => [id, { title, symbol }]));
const serviceTones = { azkar: 'warm', qibla: 'warm', live: 'cream', hadith: 'cream', duas: 'warm', prayer: 'warm', calendar: 'cream' };

export function tile(symbol, tone = '') {
  return `<span class="icon-tile ${tone}">${icon(symbol)}</span>`;
}

export function action(id, title, symbol, attrs = '', classes = 'icon-button') {
  return `<button type="button" class="${classes}" data-action="${id}" aria-label="${esc(title)}" title="${esc(title)}" ${attrs}>${icon(symbol)}</button>`;
}

export function link(route, text, classes = 'button', symbol = '') {
  return `<a class="${classes}" href="${href(route)}">${symbol ? icon(symbol) : ''}${text}</a>`;
}

const brand = cls => `<a class="brand ${cls}" href="${href()}" aria-label="إحسان – الرئيسية">
  <img width="46" height="46" src="${asset}ihsan.png" alt=""><span><strong>إحسان</strong><small>رفيقك اليومي</small></span></a>`;

export function chrome(page) {
  const pageItem = navItems[page] || navItems.home;
  const navLink = (id, cls = 'side-link', title = navItems[id].title) => {
    const selected = page === id || (id === 'services' && !['home', 'quran', 'prayer', 'azkar'].includes(page) && cls === 'mobile-link');
    return `<a href="${href(id)}" class="${cls}" ${selected ? 'aria-current="page"' : ''}>${icon(navItems[id].symbol)}<span>${title}</span></a>`;
  };
  document.querySelector('#sidebar').innerHTML = brand('') + `<nav class="sidebar-nav" aria-label="أقسام إحسان">
    <span class="nav-label">المساحة اليومية</span>
    <div class="nav-list">${['home', 'quran', 'prayer', 'azkar', 'tasbih', 'qibla'].map(id => navLink(id)).join('')}</div>
    <span class="nav-label">المكتبة والخدمات</span>
    <div class="nav-list">${['hadith', 'duas', 'favorites', 'community', 'services'].map(id => navLink(id)).join('')}</div>
  </nav><a class="profile-link" href="${href('settings')}" ${page === 'settings' ? 'aria-current="page"' : ''}>
    ${tile('user')}<span><strong>${esc(state.name || 'حسابي')}</strong><small>الإعدادات والتفضيلات</small></span></a>`;
  document.querySelector('#topbar').innerHTML = brand('mobile-brand') + `<span class="topbar-label">${icon(pageItem.symbol)}${pageItem.title}</span>
    <button type="button" class="search-launch" data-action="search" aria-label="البحث في إحسان" title="البحث في إحسان">${icon('search')}<span>ابحث في إحسان</span><kbd>Ctrl K</kbd></button>
    <a class="icon-button favorites-toolbar" href="${href('favorites')}" aria-label="المحفوظات" title="المحفوظات">${icon('bookmark')}</a>
    ${action('theme', state.theme === 'dark' ? 'تفعيل الوضع الفاتح' : 'تفعيل الوضع الداكن', state.theme === 'dark' ? 'sun' : 'moon')}`;
  document.querySelector('#mobile-nav').innerHTML = [
    ['home', 'الرئيسية'], ['quran', 'القرآن'], ['prayer', 'الصلاة'], ['azkar', 'الأذكار'], ['services', 'الخدمات'],
  ].map(([id, title]) => navLink(id, 'mobile-link', title)).join('');
}

export function page(title, description, contents, back = '') {
  return `<div class="page-content"><header class="page-title">
    ${back ? link(back, 'رجوع', 'text-button', 'next') : ''}
    <h1>${title}</h1>${description ? `<p>${description}</p>` : ''}</header>${contents}</div>`;
}

export function cityButton(classes = 'city-chip') {
  return `<button type="button" class="${classes}" data-action="city">${icon('pin')}<span>${esc(currentCity().name)}</span>${icon('down')}</button>`;
}

export function prayerHero() {
  const data = schedule();
  return `<section class="hero" aria-labelledby="next-prayer">
    <div class="hero-top"><span class="hero-tag">${icon('clock')} الصلاة القادمة</span>${cityButton()}</div>
    <div class="hero-body"><div class="hero-main">
      <h2 id="next-prayer">صلاة ${data.next.name}</h2>
      <div class="hero-count"><bdi dir="ltr" data-countdown>—</bdi><span>متبقية على الأذان</span></div>
    </div><a class="hero-cta" href="${href('prayer')}">جدول الصلاة</a></div>
    <div class="hero-times" data-prayer-tiles></div>
  </section>`;
}

export function prayerTiles({ entries, next, nextDay, city }) {
  return entries.map(item => `<a href="${href('prayer')}" class="hero-time${!nextDay && item.id === next.id ? ' is-next' : ''}">
    ${icon(item.icon)}<div><strong>${item.name}</strong><span><bdi>${timeLabel(item.time, city)}</bdi></span></div></a>`).join('');
}

function serviceCard(id, expanded = false) {
  const { title, symbol } = navItems[id];
  return `<a class="service-card" href="${href(id)}">${tile(symbol, serviceTones[id] || '')}
    <strong>${title}</strong>${expanded && descriptions[id] ? `<span>${descriptions[id]}</span>` : ''}</a>`;
}

export function home() {
  const reading = readReading();
  const dailyMeta = [
    Object.keys(azkarDay()).length ? 'تابع أذكارك' : 'ابدأ ورد الأذكار',
    state.tasbih.count ? `${arNum(state.tasbih.count)} من ${arNum(state.tasbih.goal)} تسبيحة` : 'ابدأ العدّ',
    'اقرأ الآية في سياقها',
  ];
  return `<header class="intro"><div><div class="eyebrow">${icon('spark')}السلام عليكم</div>
    <h1>${state.name ? `أهلًا بك، ${esc(state.name)}` : 'أهلًا بك في إحسان'}</h1>
    <p>القرآن، الصلاة، والذكر في رحلتك اليومية.</p></div>
    <a class="date-tile" href="${href('calendar')}">${icon('calendar')}<div>
      <strong>${hijri()}</strong><span>${localDayLabel(new Date(), { weekday: 'long', day: 'numeric', month: 'long' })}</span></div></a>
  </header>
  ${prayerHero()}
  <div class="home-pair">
    <section class="reading-card"><img class="reading-art" width="600" height="600" src="${asset}quran-cover.webp" alt="">
      <div class="reading-copy"><div class="reading-label">${icon('book')}القرآن الكريم</div>
      <h2>${reading ? `سورة ${esc(reading.name)}` : 'ابدأ وردك القرآني'}</h2>
      <p>${reading ? positionLabel(reading.ayah, reading.page) : 'اقرأ من المصحف أو تصفّح فهرس السور.'}</p>
      ${link(reading ? 'quran/resume' : 'quran', reading ? 'متابعة القراءة' : 'فتح المصحف', 'button gold', 'book')}</div>
    </section>
    <section class="panel daily-panel"><div class="panel-heading"><h2>وردك اليومي</h2></div>
    ${dailyItems.map(([id, title, part, symbol, tone], index) => {
      const [surah, ayah] = dailyVerse();
      const target = id === 'daily-ayah' ? `quran/${surah}/${ayah}` : part ? `${id}/${encodeURIComponent(part)}` : id;
      return `<a class="daily-row" href="${href(target)}">${tile(symbol, tone)}<div><strong>${title}</strong><small>${dailyMeta[index]}</small></div>${icon('chevron', 'row-end')}</a>`;
    }).join('')}</section>
  </div>
  <section aria-labelledby="services-title"><div class="section-header"><h2 id="services-title">الخدمات</h2>
    ${link('services', 'عرض الكل', 'text-button')}</div><div class="service-grid">
    ${['qibla', 'hadith', 'duas', 'asma', 'calendar', 'live'].map(id => serviceCard(id)).join('')}</div></section>
  <section class="quote-card" id="daily-quote" hidden></section>`;
}

export async function fillDailyQuote(element) {
  const [surahId, verseId] = dailyVerse();
  const verse = (await load('daily_verses')).verses.find(row => row.surah === surahId && row.id === verseId);
  if (!element.isConnected || !verse) return;
  element.innerHTML = `<div class="section-header"><h2>آية اليوم</h2>${link(`quran/${surahId}/${verseId}`, 'اقرأ في المصحف', 'text-button')}</div>
    <blockquote>${esc(verse.text)}</blockquote><div class="credit">سورة ${esc(verse.name)} · الآية ${arNum(verseId)} · <a href="https://tanzil.net" target="_blank" rel="noopener">مشروع تنزيل</a></div>`;
  element.hidden = false;
}

export function services() {
  return page('خدمات إحسان', '', `<div class="service-grid all-services">${tabs
    .filter(([id]) => id !== 'home' && id !== 'services')
    .map(([id]) => serviceCard(id, true)).join('')}</div>`);
}

export function prayer() {
  const city = currentCity();
  return page('مواقيت الصلاة', `${esc(city.name)} · ${hijri()}`, `${prayerHero()}
    <div class="panel pad prayer-settings"><div class="panel-heading"><h2>جدول اليوم</h2>
      ${link('prayer/log', 'سجل الصلاة', 'button', 'calendar')}</div>
      <p class="small">طريقة الحساب: ${methods[state.method] || methods.MuslimWorldLeague} · توقيت المدينة</p>
      <div class="prayer-list" data-prayer-list></div>
      <div class="form-actions">${link('settings', 'تعديل طريقة الحساب', 'button secondary', 'settings')}</div>
    </div>`);
}

export function prayerList({ entries, next, nextDay, city }) {
  return entries.map(item => `<div class="list-row${!nextDay && item.id === next.id ? ' is-next' : ''}">
    <div class="row-link">${tile(item.icon)}<div><strong>${item.name}</strong>
    ${!nextDay && item.id === next.id ? '<small>الصلاة القادمة</small>' : ''}
    </div></div><bdi>${timeLabel(item.time, city)}</bdi></div>`).join('');
}

export function prayerLogStats(days) {
  const counts = days.map(day => logPrayers.filter(([id]) => logged(day.id, id)).length);
  return `<div class="log-stat"><small>اليوم</small><strong>${arNum(counts[0])} من ${arNum(logPrayers.length)}</strong></div>
    <div class="log-stat"><small>آخر سبعة أيام</small>
      <strong>${arNum(counts.reduce((sum, count) => sum + count, 0))} من ${arNum(logPrayers.length * days.length)}</strong></div>`;
}

export function prayerLog() {
  const days = recentDays();
  return page('سجل الصلاة', 'اضغط على أي صلاة لتسجيلها أو إلغاء تسجيلها. يُحفظ السجل على هذا المتصفح.', `
    <section class="panel log-panel" data-prayer-log="${days[0].id}">
      <div class="log-stats" data-log-stats aria-live="polite">${prayerLogStats(days)}</div>
      <table class="log-table" aria-label="الصلوات المسجّلة خلال آخر سبعة أيام">
        <thead><tr><th scope="col">اليوم</th>${logPrayers.map(([, name]) => `<th scope="col">${name}</th>`).join('')}</tr></thead>
        <tbody>${days.map((day, index) => `<tr${index === 0 ? ' class="log-today"' : ''}>
          <th scope="row"><span class="visually-hidden">${day.label}</span><span aria-hidden="true">${index === 0 ? 'اليوم' : day.short}</span></th>
          ${logPrayers.map(([id, name]) => {
            const checked = logged(day.id, id);
            return `<td>${action('log-prayer', `${name} · ${day.label}`, checked ? 'check' : 'plus',
              `data-date="${day.id}" data-prayer="${id}" aria-pressed="${checked}"`, 'log-toggle')}</td>`;
          }).join('')}</tr>`).join('')}</tbody>
      </table>
    </section>`, 'prayer');
}

export function filterBox(kind, placeholder) {
  return `<div class="toolbar"><input type="search" class="field filter-input" data-filter="${kind}" aria-label="${placeholder}" placeholder="${placeholder}"></div>`;
}

export function mark(key) {
  const active = Boolean(state.favorites[key]);
  const title = active ? 'إزالة من المحفوظات' : 'إضافة إلى المحفوظات';
  return action('bookmark', title, 'bookmark', `data-key="${esc(key)}" aria-pressed="${active}"`, 'icon-button' + (active ? ' bookmark-on' : ''));
}

export const empty = message => `<p class="empty">${message}</p>`;
export const quranCredit = `<p class="credit">النص العثماني من <a href="https://tanzil.net" target="_blank" rel="noopener">مشروع تنزيل</a> ·
  <a href="/assets/licenses/Tanzil-COPYRIGHT.txt" target="_blank">حقوق النص</a></p>`;

export function surahRows(rows, query = '') {
  const q = normalize(query);
  const results = rows.filter(row => [row.name, row.englishName, row.id].some(term => normalize(term).includes(q)));
  return results.map(row => `<div class="list-row"><a class="row-link" href="${href('quran/' + row.id)}">
    <span class="list-number">${arNum(row.id)}</span><span><strong>سورة ${esc(row.name)}</strong>
    <small>${esc(row.revelationType)} · ${arNum(row.totalVerses)} آية</small></span>
    </a>${mark('surah-' + row.id)}</div>`).join('') || empty('لم يُعثر على سورة تطابق البحث.');
}

function quranNav(selected) {
  const entries = [['quran', 'السور'], ['quran/index/juz', 'الأجزاء'], ['quran/index/pages', 'الصفحات']];
  return `<nav class="tab-list" aria-label="فهرس المصحف">${entries.map(([route, title]) => `
    <a class="pill" href="${href(route)}"${route === selected ? ' aria-current="page"' : ''}>${title}</a>`).join('')}</nav>`;
}

export function quranIndex(rows) {
  const resume = readReading();
  return page('القرآن الكريم', 'فهرس السور · ١١٤ سورة', `${resume ? `<div class="panel pad toolbar">
    ${tile('book')}<span><strong>سورة ${esc(resume.name)}</strong><br><small class="muted">${positionLabel(resume.ayah, resume.page)}</small></span>
    ${link('quran/resume', 'متابعة القراءة', 'button')}</div>` : ''}
    ${quranNav('quran')}${filterBox('quran', 'ابحث باسم السورة أو رقمها')}
    <div class="list-grid" id="filtered">${surahRows(rows)}</div>${quranCredit}`);
}

export function quranJuzIndex(starts, surahs) {
  const parts = starts.map(([id, ayah], index) => {
    const name = surahs.find(row => row.id === id).name;
    return `<div class="list-row"><a class="row-link" href="${href(`quran/${id}/${ayah}`)}">
      <span class="list-number">${arNum(index + 1)}</span><span><strong>الجزء ${arNum(index + 1)}</strong>
      <small>سورة ${esc(name)} · الآية ${arNum(ayah)}</small></span></a></div>`;
  }).join('');
  return page('القرآن الكريم', 'انتقل إلى أول آية في الجزء.', `${quranNav('quran/index/juz')}
    <div class="list-grid">${parts}</div>${quranCredit}`);
}

export function quranPageIndex(count) {
  return page('القرآن الكريم', 'انتقل إلى الآية التي تبدأ عندها الصفحة في مصحف المدينة.', `${quranNav('quran/index/pages')}
    <form class="panel pad ritual-layout" data-form="jump-page">
      <div class="form-row"><label for="mushaf-page">رقم الصفحة <span class="muted">(١–${arNum(count)})</span></label>
        <input id="mushaf-page" class="field page-field" type="text" pattern="[0-9٠-٩۰-۹]{1,3}"
          inputmode="numeric" aria-describedby="page-status" required></div>
      <div class="form-actions"><button type="submit" class="button">فتح الصفحة</button></div>
      <p class="status-line" id="page-status" data-page-status role="status"></p>
    </form>${quranCredit}`);
}

export function reader(chapter, ayah, pageNumber) {
  const id = chapter.id;
  const count = chapter.total_verses;
  return page('سورة ' + esc(chapter.name), `${chapter.type === 'meccan' ? 'مكية' : 'مدنية'} · ${arNum(count)} آية`,
    `<div class="reader"><div class="reader-tools">
      <form data-form="jump" data-id="${id}"><label for="jump-verse">الآية</label>
      <input id="jump-verse" class="field" type="number" inputmode="numeric" min="1" max="${count}" value="${ayah}" required>
      <button type="submit" class="button secondary">انتقال</button></form>
      ${action('font-down', 'تصغير خط المصحف', 'minus')}
      ${action('font-up', 'تكبير خط المصحف', 'plus')}
      <button type="button" class="button secondary" data-action="share-ayah" data-id="${id}" data-ayah="${ayah}">
        ${icon('share')}<span>مشاركة الآية ${arNum(ayah)}</span></button>
      <span class="reader-position" data-reading-position aria-label="موضع القراءة">${positionLabel(ayah, pageNumber)}</span>
    </div><div class="reader-paper">
      ${id !== 1 && id !== 9 ? '<div class="reader-bismillah">بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ</div>' : ''}
      ${chapter.verses.map(verse => `<article id="ayah-${verse.id}" class="ayah-row${verse.id === ayah ? ' active-ayah' : ''}">
        <div class="ayah-tools"><button type="button" class="list-number" data-action="save-position"
          data-id="${id}" data-ayah="${verse.id}" title="حفظ موضع القراءة" aria-label="حفظ موضع القراءة عند الآية ${arNum(verse.id)}">${arNum(verse.id)}</button>
          ${mark(`verse-${id}-${verse.id}`)}</div><p class="quran-text">${esc(verse.text)}</p></article>`).join('')}
      </div><div class="step-line"><span>${id > 1 ? link(`quran/${id - 1}`, 'السورة السابقة', 'button secondary') : ''}</span>
      ${id < 114 ? link(`quran/${id + 1}`, 'السورة التالية', 'button secondary') : ''}</div>${quranCredit}</div>`, 'quran');
}

const azkarNotes = {
  'أذكار الصباح': ['',
    'اللهم بارك لنا في يومنا، ووقتنا، وصحتنا، وأعمالنا، وافتح لنا أبواب رزقك الحلال، ويسّر لنا أمورنا، ووفّقنا لما تحب وترضى، واغفر لنا ولوالدينا، واحفظ أهلنا وأحبتنا، واجعل هذا اليوم مليئًا بالخير والبركة والطمأنينة.'],
  'أذكار المساء': ['يُستحب قراءتها بعد العصر، ويمكن قراءتها في أول الليل.',
    'اللهم احفظنا وأهلنا وأحبتنا من كل سوء، واغفر لنا ذنوبنا، وارزقنا راحة القلب وطمأنينة النفس، وبارك لنا في أعمارنا وأرزاقنا، واختم يومنا برضاك وعفوك ومغفرتك.'],
  'أذكار بعد الصلاة': ['تُقرأ بعد التسليم من الصلاة المكتوبة. تُقرأ السور الثلاث مرةً، وتُكرّر ثلاثًا في ورد الفجر والمغرب.',
    'تقبّل الله منك صلاتك وذكرك، وغفر لك ذنوبك، وثبّتك على طاعته، ورزقك حسن العبادة وطمأنينة القلب.'],
};

export function azkarProgressText(rows, counts) {
  return `${arNum(rows.filter(row => (counts[row.id] || 0) >= row.targetCount).length)} من ${arNum(rows.length)}`;
}

export function prayerTasbihText(counts) {
  const count = ['ps-6','ps-7','ps-8'].reduce((total, key) => total + Math.min(33, counts[key] || 0), 0);
  return `${arNum(count)} من ٩٩`;
}

export function azkarView(rows, selected) {
  const groups = [...new Set(rows.map(row => row.category))];
  const group = groups.includes(selected) ? selected : groups[0];
  const entries = rows.filter(row => row.category === group);
  const counts = azkarDay();
  const [intro, closing] = azkarNotes[group] || [];
  return page('الأذكار', 'وردك يُحفظ تلقائيًا لهذا اليوم.', `<div class="ritual-layout" data-azkar-date="${dateKey()}" data-azkar-group="${esc(group)}">
    <nav class="tab-list" aria-label="أقسام الأذكار">${groups.map(title =>
      `<a class="pill${title === group ? ' selected' : ''}" href="${href('azkar/' + encodeURIComponent(title))}" ${title === group ? 'aria-current="page"' : ''}>${title}</a>`).join('')}</nav>
    <section class="panel pad azkar-summary"><div class="panel-heading"><div>
      <h2>الأذكار المكتملة</h2><strong data-azkar-progress aria-live="polite">${azkarProgressText(entries, counts)}</strong></div>
      <button type="button" class="button secondary" data-action="azkar-reset">${icon('reset')}إعادة الضبط</button></div>
      ${intro ? `<p class="small">${intro}</p>` : ''}
      ${group === 'أذكار بعد الصلاة' ? `<p class="small">ورد السور ثلاث مرات في
        ${link('azkar/' + encodeURIComponent('أذكار الصباح'), 'أذكار الصباح', 'text-button')} و${link('azkar/' + encodeURIComponent('أذكار المساء'), 'أذكار المساء', 'text-button')}.</p>` : ''}
    </section>
    ${entries.map(row => {
      const count = counts[row.id] || 0;
      return `${row.id === 'ps-6' ? `<section class="panel pad azkar-summary">
        <div class="panel-heading"><h2>المسبحة الإلكترونية</h2><strong data-prayer-tasbih aria-live="polite">${prayerTasbihText(counts)}</strong></div></section>` : ''}
      <article class="panel pad azkar-card"><h2>${esc(row.title)}</h2>
      <p class="hadith-text">${esc(row.text)}</p><p class="credit">${esc(row.publisherId ? row.source.split('https://')[0] : row.source)}
      ${row.publisherId ? `<a href="https://hadeethenc.com/ar/browse/hadith/${Number(row.publisherId)}" target="_blank" rel="noopener">المصدر</a>` : ''}</p>
      <div class="actions"><span class="small"><bdi>${arNum(count)} / ${arNum(row.targetCount)}</bdi></span>
      <button type="button" class="button" data-action="azkar-count" data-id="${row.id}" ${count >= row.targetCount ? 'disabled' : ''}>
        ${icon(count >= row.targetCount ? 'check' : 'plus')}${count >= row.targetCount ? 'اكتمل' : 'تمّت القراءة'}</button></div></article>`;
    }).join('')}
    ${closing ? `<aside class="panel pad"><h2>دعاء عام</h2><p>${closing}</p></aside>` : ''}
    <p class="credit">${group === 'أذكار بعد الصلاة'
      ? '<a href="https://ibnbaz.org/fatwas/15999/" target="_blank" rel="noopener">كيفية الذكر بعد الفريضة</a>'
      : group !== 'أذكار النوم' ? '<a href="https://risala.prh.gov.sa/en/content/51" target="_blank" rel="noopener">حصن المسلم</a>' : ''}</p>
    ${quranCredit}</div>`);
}

export function tasbih() {
  const { phrase, count, goal } = state.tasbih;
  const selected = (phrases.find(item => item[0] === phrase) || phrases[0])[2];
  return page('التسبيح', 'اختر الذكر واضغط العدّاد مع كل تسبيحة.', `<div class="ritual-layout">
    <div class="tab-list" aria-label="الأذكار">${phrases.map(([key, title]) => `<button class="pill" type="button"
      data-action="phrase" data-key="${key}" aria-pressed="${phrase === key}">${title}</button>`).join('')}</div>
    <div class="panel pad tasbih-panel"><button class="counter-arc" type="button" data-action="count" aria-label="زيادة عداد التسبيح">
    <span>${selected}</span><strong data-counter>${arNum(count)}</strong><small data-target>الهدف ${arNum(goal)}</small></button>
    <progress max="${goal}" value="${Math.min(count, goal)}" aria-label="التقدّم نحو الهدف"></progress>
    <div class="counter-actions">${action('decrement', 'إنقاص العداد', 'minus')}
      ${action('reset-count', 'إعادة العداد للصفر', 'reset')}<button type="button" class="button secondary" data-action="goal">تعديل الهدف</button></div></div>
    </div>`);
}

export function qibla() {
  const direction = bearing();
  return page('اتجاه القبلة', 'الاتجاه من الشمال الحقيقي في اتجاه عقارب الساعة.', `<div class="panel pad compass-panel">
    ${cityButton('button secondary')}
    <div class="compass-face" aria-hidden="true">
      <span class="north">ش</span><span class="east">شرق</span><span class="south">ج</span><span class="west">غرب</span>
      <div class="compass-needle" data-bearing="${direction}"></div></div>
    <h2>${arNum(Math.round(direction) % 360)}°</h2><p class="small" id="compass-status">حاذِ الشمال في الرسم مع الشمال الحقيقي لقراءة الاتجاه.</p>
    <div class="counter-actions"><button type="button" class="button secondary" data-action="compass">استخدام بوصلة الجهاز</button></div>
    </div>`);
}

export function cityForm() {
  const city = currentCity();
  return `<form data-form="city"><div class="form-row"><label for="city-field">المدينة</label><select id="city-field" class="field">
    ${state.location ? `<option value="gps" ${city.id === 'gps' ? 'selected' : ''}>موقعي الحالي</option>` : ''}
    ${cityList.map(item => `<option value="${item.id}" ${city.id === item.id ? 'selected' : ''}>${item.name}</option>`).join('')}
    </select></div>
    <div class="form-actions"><button type="submit" class="button">حفظ المدينة</button>
    <button type="button" class="button secondary" data-action="geolocate">${icon('locate')}استخدم موقعي</button></div>
    <p class="status-line" id="location-status" role="status"></p></form>`;
}

export function settings() {
  return page('حسابي والإعدادات', 'تُحفظ تفضيلاتك ومتابعتك في هذا المتصفح.', `<div class="ritual-layout">
    <form class="panel pad" data-form="settings">
      <div class="form-row"><label for="display-name">الاسم المعروض</label>
        <input id="display-name" class="field" maxlength="35" value="${esc(state.name)}" placeholder="اسمك"></div>
      <div class="form-row"><label for="theme-field">المظهر</label><select id="theme-field" class="field">
        <option value="light" ${state.theme === 'light' ? 'selected' : ''}>فاتح</option><option value="dark" ${state.theme === 'dark' ? 'selected' : ''}>داكن</option></select></div>
      <div class="form-row"><label for="method-field">طريقة حساب المواقيت</label><select id="method-field" class="field">
        ${Object.entries(methods).map(([key, value]) => `<option value="${key}" ${state.method === key ? 'selected' : ''}>${value}</option>`).join('')}</select></div>
      <div class="form-row"><label for="madhab-field">طريقة حساب العصر</label><select id="madhab-field" class="field">
        <option value="shafi" ${state.madhab === 'shafi' ? 'selected' : ''}>الشافعي والمالكي والحنبلي</option>
        <option value="hanafi" ${state.madhab === 'hanafi' ? 'selected' : ''}>الحنفي</option></select></div>
      <div class="form-actions"><button class="button" type="submit">حفظ التفضيلات</button></div>
    </form><section class="panel pad"><div class="panel-heading"><h2>الموقع</h2>${cityButton('button secondary')}</div></section>
    </div>`);
}

export function calendar(year, month) {
  const now = civilDate(dateKey());
  const first = new Date(Date.UTC(year, month, 1, 12));
  const last = new Date(Date.UTC(year, month + 1, 0, 12));
  const title = localDayLabel(first, { month: 'long', year: 'numeric' }, 'UTC');
  const firstWeekday = first.getUTCDay();
  const previous = new Date(Date.UTC(year, month - 1, 1));
  const next = new Date(Date.UTC(year, month + 1, 1));
  const monthRoute = date => `calendar/${date.getUTCFullYear()}/${date.getUTCMonth() + 1}`;
  const cells = Array.from({ length: firstWeekday }, () => '<div aria-hidden="true"></div>');
  for (let day = 1; day <= last.getUTCDate(); day++) {
    const date = new Date(Date.UTC(year, month, day, 12));
    const isToday = year === now.getFullYear() && month === now.getMonth() && day === now.getDate();
    cells.push(`<div class="day${isToday ? ' today' : ''}" ${isToday ? 'aria-current="date"' : ''}><strong>${arNum(day)}</strong>
      <small title="${hijri(date, 'UTC')}">${hijri(date, 'UTC', { day: 'numeric', month: 'short' }).replace(/ هـ/g, '')}</small></div>`);
  }
  return page('التقويم الهجري', 'التاريخ الهجري حسب تقويم أم القرى وقد يختلف بحسب رؤية الهلال.', `<div class="panel pad ritual-layout">
    <div class="calendar-head">${link(monthRoute(previous), 'السابق', 'button secondary')}
    <div class="calendar-label"><strong>${title}</strong><small class="muted">${hijri(first, 'UTC')} – ${hijri(last, 'UTC')}</small></div>
    ${link(monthRoute(next), 'التالي', 'button secondary')}</div>
    <div class="calendar-grid">${['أحد', 'اثنين', 'ثلاثاء', 'أربعاء', 'خميس', 'جمعة', 'سبت']
      .map(day => `<strong class="day-title">${day}</strong>`).join('')}${cells.join('')}</div></div>`);
}

const hadithCredit = '<p class="credit">المصدر <a href="https://hadeethenc.com/ar/" target="_blank" rel="noopener">الموسوعة الحديثية HadeethEnc</a> · <a href="/assets/licenses/HadeethEnc-ar-v1.7.0-NOTICE.txt" target="_blank">بيانات الإصدار</a></p>';

export function hadithRows(rows, query = '', limit = 18) {
  const q = normalize(query);
  const matches = q ? rows.filter(row => normalize(row.title).includes(q)) : rows;
  const results = matches.slice(0, limit).map(row => `<div class="list-row"><a class="row-link" href="${href('hadith/' + row.id)}">
    ${tile('scroll')}<span><strong>${esc(row.title)}</strong><small>${esc(row.grade)} · ${esc(row.takhrij)}</small></span></a>
    ${mark('hadith-' + row.id)}</div>`);
  if (!results.length) return empty('لم يُعثر على حديث يطابق البحث.');
  if (matches.length > limit) results.push('<div><button type="button" class="button secondary" data-action="more-hadith">عرض أحاديث أخرى</button></div>');
  return results.join('');
}

export function hadithIndex(rows) {
  return page('الأحاديث النبوية', `${arNum(rows.length)} حديثًا مع التخريج والشرح`,
    `${filterBox('hadith', 'ابحث في عناوين الأحاديث')}<div class="list-grid single" id="filtered">${hadithRows(rows)}</div>${hadithCredit}`);
}

export function hadithDetail(row) {
  return page('الحديث النبوي', '', `<article class="panel pad">
    <div class="section-header"><strong>${esc(row.grade)} · ${esc(row.takhrij)}</strong>${mark('hadith-' + row.id)}</div>
    <p class="hadith-text">${esc(row.hadith_text)}</p>
    <details open><summary>الشرح</summary><p class="detail-copy">${esc(row.explanation)}</p></details>
    ${row.benefits && row.benefits !== '....' ? `<details><summary>الفوائد</summary><p class="detail-copy">${esc(row.benefits)}</p></details>` : ''}
    <div class="form-actions"><a class="button secondary" href="https://hadeethenc.com/ar/browse/hadith/${Number(row.id)}" target="_blank" rel="noopener">المصدر ${icon('external')}</a></div>
    </article>${hadithCredit}`, 'hadith');
}

export function duaRows(rows, query = '') {
  const q = normalize(query);
  return rows.filter(row => normalize(row.title + ' ' + row.category + ' ' + row.text).includes(q)).map(row => `
    <article class="panel pad"><div class="section-header"><div><h2>${esc(row.title)}</h2><span class="small">${esc(row.category)}</span></div>
    ${mark('dua-' + row.id)}</div>
    <p class="${row.category === 'أدعية قرآنية' ? 'quran-text' : 'hadith-text'}">${esc(row.text)}</p>
    <p class="credit">${esc(row.reference || row.source)}</p></article>`).join('') || empty('لم يُعثر على دعاء يطابق البحث.');
}

export function duas(rows, selected) {
  const single = rows.find(row => String(row.id) === selected);
  return page('الأدعية', 'أدعية من القرآن والسنة مع مراجعها.', single
    ? duaRows([single]) + quranCredit
    : `${filterBox('duas', 'ابحث عن دعاء')}<div id="filtered">${duaRows(rows)}</div>${quranCredit}`, single ? 'duas' : '');
}

export function nameRows(rows, query = '') {
  const q = normalize(query);
  return rows.filter(row => normalize(row.name + ' ' + row.explanation).includes(q)).map(row => `<article class="panel pad name-card">
    <span class="small">${arNum(row.id)}</span><h2>${esc(row.name)}</h2><p>${esc(row.explanation)}</p></article>`).join('') || empty('لم يُعثر على اسم يطابق البحث.');
}

export function asma(rows) {
  return page('أسماء الله الحسنى', 'الأسماء ومعانيها كما وردت في مكتبة إحسان.',
    `${filterBox('asma', 'ابحث في الأسماء')}<div id="filtered" class="names-grid">${nameRows(rows)}</div>`);
}

export function live() {
  const channels = [
    ['المسجد الحرام', 'مكة المكرمة', 'ihsan_live_haram.jpg', 'الكعبة المشرفة في المسجد الحرام', 'UCos52azQNBgW63_9uDJoPDA'],
    ['المسجد النبوي', 'المدينة المنورة', 'ihsan_live_nabawi.jpg', 'القبة الخضراء ومآذن المسجد النبوي', 'UCROKYPep-UuODNwyipe6JMw'],
  ];
  return page('بث الحرمين', 'شاهد البث عبر القنوات الرسمية.', `<div class="stream-grid">${channels.map(([name, city, image, alt, channel]) =>
    `<article class="panel stream-card"><img width="960" height="540" src="${asset + image}" alt="${alt}">
    <div class="pad"><h2>${name}</h2><p class="muted">${city}</p>
    <a class="button" href="https://www.youtube.com/channel/${channel}/live" target="_blank" rel="noopener">افتح البث ${icon('external')}</a>
    </div></article>`).join('')}</div>
    <div class="form-actions"><a class="button secondary" href="https://haramain.prh.gov.sa/ar/live" target="_blank" rel="noopener">بوابة الحرمين الرسمية ${icon('external')}</a></div>
    <p class="credit stream-credits">صور البطاقات بعد قصّها وتغيير حجمها.
      <a href="https://commons.wikimedia.org/wiki/File:View_of_the_courtyard_of_the_Great_Mosque_of_Mecca,_Saudi_Arabia_(3).jpg" target="_blank" rel="noopener">المسجد الحرام · Richard Mortel</a>
      (<a href="https://creativecommons.org/licenses/by/2.0/" target="_blank" rel="noopener">CC BY 2.0</a>)،
      <a href="https://commons.wikimedia.org/wiki/File:Medium_shot_of_the_Green_Dome_at_The_Prophet%27s_Mosque_(Al_Masjid-e-Nabawi).jpg" target="_blank" rel="noopener">المسجد النبوي · TheHadiRahim · CC0</a>.</p>`);
}

export function community() {
  return page('مجتمع إحسان', 'دوّن مبادرات الخير وتابعها في دفتر شخصي على هذا المتصفح.', `<div class="panel pad">
    <div class="section-header"><h2>مبادراتي</h2><button type="button" class="button" data-action="new-initiative">${icon('plus')}إضافة مبادرة</button></div>
    ${Object.entries(state.journal).sort(([a], [b]) => Number(b) - Number(a)).map(([id, item]) => `<div class="list-row">
      <div class="row-link">${tile(item.done ? 'check' : 'heart')}<div><strong>${esc(item.title)}</strong><small>${esc(item.details)}</small></div></div>
      ${action('initiative-done', item.done ? 'إعادة فتح المبادرة' : 'إتمام المبادرة', 'check', `data-key="${id}" aria-pressed="${item.done}"`)}
      ${action('initiative-remove', 'حذف المبادرة', 'trash', `data-key="${id}"`)}</div>`).join('') || empty('أضف مبادرتك الأولى.')}
    </div>`);
}

export function favorites() {
  const list = Object.entries(state.favorites).reverse();
  return page('المحفوظات', 'الآيات والسور والأحاديث والأدعية التي حفظتها.', `<div class="list-grid single">${list.map(([key, item]) =>
    `<div class="list-row"><a class="row-link" href="${href(esc(item.route))}">${tile(item.icon)}
      <span><strong>${esc(item.title)}</strong><small>${esc(item.label)}</small></span></a>${mark(key)}</div>`).join('') ||
      empty('تظهر العناصر هنا عند الضغط على علامة الحفظ.')}</div>`);
}
