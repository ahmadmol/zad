import { matcher, matchingSurahs, matchingTabs } from './search.js';
import { tabs, mainTabs, parentTab, descriptions, cityList, methods, phrases, icon } from './catalog.js';
import { state, load, currentCity, calculationMethod, isNearAleppo, isByKaaba, schedule, timeLabel, untilLabel, dateKey, dayFromToday, civilDate, localDayLabel, hijri, arNum, dailyVerse, azkarDay, esc, bearing } from './state.js';
import { logPrayers, recentDays, logged } from './prayer-log.js';
import { positionLabel, readReading } from './reading.js';

const asset = '/assets/media/';
export const href = (route = 'home') => '#/' + route;
const navItems = Object.fromEntries(tabs.map(([id, title, symbol]) => [id, { title, symbol }]));
const longList = ['tasbih', 'qibla', 'hadith', 'duas', 'asma', 'calendar', 'live', 'favorites', 'community', 'services'];
const shortTitles = { qibla: 'القبلة', asma: 'الأسماء الحسنى', calendar: 'التقويم', services: 'كل الخدمات', quran: 'القرآن', prayer: 'الصلاة' };
const shortTitle = id => shortTitles[id] || navItems[id].title;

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
  <img width="44" height="44" src="${asset}ihsan-brand.png" alt=""><strong>إحسان</strong></a>`;

/** Choices that sit side by side in one track, as in the app. Each is [value, label]. */
function segments(name, label, choices, current) {
  return `<div class="segments" role="group" aria-label="${label}">${choices.map(([value, title]) =>
    `<button type="button" data-action="${name}" data-value="${value}" aria-pressed="${value === current}">${title}</button>`).join('')}</div>`;
}

/** Progress ring. The value is a presentation attribute because the site's CSP forbids inline styles. */
function ring(done, total) {
  const share = Math.min(100, total ? done / total * 100 : 0);
  return `<svg class="ring" viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46"/>
    <circle class="ring-value" cx="50" cy="50" r="46" pathLength="100" stroke-dasharray="${share} 100" opacity="${share ? 1 : 0}"/></svg>`;
}

export function setRing(element, done, total) {
  const value = element.querySelector('.ring-value');
  const share = Math.min(100, done / total * 100);
  value.setAttribute('stroke-dasharray', share + ' 100');
  value.setAttribute('opacity', share ? 1 : 0);
}

export function chrome(page) {
  const chain = [page];
  while (parentTab[chain.at(-1)]) chain.push(parentTab[chain.at(-1)]);
  const current = id => page === id ? 'aria-current="page"' : chain.includes(id) ? 'aria-current="true"' : '';
  const tabLinks = mainTabs.map(([id, title, symbol]) =>
    `<a href="${href(id)}" class="tab-link" ${current(id)}><span class="tab-icon">${icon(symbol)}</span><span>${title}</span></a>`).join('');
  document.querySelector('#sidebar').innerHTML = `${brand('')}<nav class="rail-nav" aria-label="أقسام إحسان">${tabLinks}
    <div class="more-links"><span class="nav-label">الخدمات</span>${longList.map(id =>
      `<a href="${href(id)}" class="more-link" ${page === id ? 'aria-current="page"' : ''}>${icon(navItems[id].symbol)}<span>${navItems[id].title}</span></a>`).join('')}</div></nav>`;
  const dark = document.documentElement.dataset.theme === 'dark';
  document.querySelector('#topbar').innerHTML = `<button type="button" class="search-launch" data-action="search" aria-label="البحث في إحسان" title="البحث في إحسان">${icon('search')}<span>ابحث في إحسان</span><kbd>Ctrl K</kbd></button>
    <a class="icon-button toolbar-extra" href="${href('favorites')}" aria-label="المحفوظات" title="المحفوظات">${icon('bookmark')}</a>
    ${action('theme', dark ? 'تفعيل الوضع الفاتح' : 'تفعيل الوضع الداكن', dark ? 'sun' : 'moon', '', 'icon-button toolbar-extra')}`;
  document.querySelector('#mobile-nav').innerHTML = tabLinks;
  const active = document.querySelector('.more-link[aria-current]');
  if (active) {
    const nav = active.closest('nav');
    const delta = active.getBoundingClientRect().bottom - nav.getBoundingClientRect().bottom;
    if (delta > 0) nav.scrollTop += delta;
  }
}

export function page(title, description, contents, back = '', actions = '') {
  return `<div class="page-content"><header class="page-title">
    ${back ? `<a class="back-link" href="${href(back)}" aria-label="رجوع" title="رجوع">${icon('back')}</a>` : ''}
    <div class="page-heading"><h1>${title}</h1>${description ? `<p>${description}</p>` : ''}</div>
    ${actions ? `<div class="page-actions">${actions}</div>` : ''}</header>${contents}</div>`;
}

export function cityButton(classes = 'chip city-chip', prefix = '') {
  const name = currentCity().name;
  return `<button type="button" class="${classes}" data-action="city" aria-label="${esc(name)}">${icon('pin')}<span>${prefix}${esc(name.split('،')[0])}</span></button>`;
}

const shortTime = (time, city) => timeLabel(time, city).replace(/\s*[صم]$/, '');
const lunarDate = (date, zone) => hijri(date, zone).replace(/\s*هـ$/, '');
const weekday = date => localDayLabel(date, { weekday: 'long' }, 'UTC');

/** Morning adhkar until Asr, evening adhkar from Asr until the next Fajr, as in the app. */
export function currentAzkarGroup(now = new Date()) {
  const { entries } = schedule(now);
  const time = id => entries.find(entry => entry.id === id).time;
  return now >= time('fajr') && now < time('asr') ? 'أذكار الصباح' : 'أذكار المساء';
}

function nextPrayerText({ next, nextDay, city }) {
  return `<h2 class="hero-next"><span id="next-prayer">${next.name}</span> <bdi data-next-time>${nextTime({ next, nextDay, city })}</bdi></h2>
    <strong class="hero-until" data-countdown>${untilLabel(next.time)}</strong>`;
}

export const nextTime = ({ next, nextDay, city }) => (nextDay ? 'غدًا ' : '') + timeLabel(next.time, city);

export function prayerTiles({ entries, next, nextDay, city }) {
  return entries.filter(item => item.id !== 'sunrise').map(item =>
    `<div class="hero-time${!nextDay && item.id === next.id ? ' is-next' : ''}"><span>${item.name}</span><bdi>${shortTime(item.time, city)}</bdi></div>`).join('');
}

export function logTick(day, id, name, label, available = true) {
  const checked = logged(day, id);
  return `<button type="button" class="log-tick" data-action="log-prayer" data-date="${day}" data-prayer="${id}"
    aria-pressed="${checked}" aria-label="${esc(label)}" title="${name}"${available ? '' : ' disabled'}>${icon('check')}</button>`;
}

/** The latest prayer whose time has come and that is not logged yet. */
export function quickLog({ entries, day }, now = new Date()) {
  const due = entries.filter(item => item.id !== 'sunrise' && item.time <= now);
  const open = due.findLast(item => !logged(day, item.id));
  if (open) return `<strong>صلّيت ${open.name}؟</strong><button type="button" class="button" data-action="log-prayer" data-quick="true"
    data-date="${day}" data-prayer="${open.id}">${icon('check')}نعم، سجّلها</button>`;
  return `<span class="quick-done">${icon('check')}<strong>${due.length ? 'سجّلت كل ما حان وقته' : 'يبدأ التسجيل مع أذان الفجر'}</strong></span>`;
}

export function dayTicks({ entries, day }, now = new Date()) {
  return entries.filter(item => item.id !== 'sunrise').map(item =>
    `<div>${logTick(day, item.id, item.name, 'صلاة ' + item.name, item.time <= now)}<span>${item.name}</span></div>`).join('');
}

export function home() {
  const now = new Date();
  const data = schedule(now);
  const reading = readReading();
  const group = currentAzkarGroup(now);
  const { count, goal } = state.tasbih;
  const [, phraseTitle] = phrases.find(([key]) => key === state.tasbih.phrase) || phrases[0];
  const shortcuts = [...new Set([...state.pins, 'qibla', 'tasbih', 'hadith', 'duas', 'asma', 'calendar', 'live'])]
    .slice(0, 7).concat('services');
  const azkarRow = title => `<a class="day-row" href="${href('azkar/' + encodeURIComponent(title))}" data-azkar-group-progress="${title}">
    <span>${title}</span><progress max="1" value="0" aria-hidden="true"></progress><small data-text></small></a>`;
  return `<div class="page-content home"><header class="page-title">
    ${brand('home-brand')}
    <div class="page-heading"><h1><span class="on-phone">إحسان</span><span class="on-wide">${state.name ? `أهلًا، ${esc(state.name)}` : 'السلام عليكم'}</span></h1>
      <p><a href="${href('calendar')}">${localDayLabel(now, { weekday: 'long' })}، ${lunarDate(now)}</a></p></div>
    <div class="page-actions">${cityButton()}</div></header>
  <div class="home-grid"><div class="home-main">
    <section class="hero" data-prayer-date="${data.day}" aria-labelledby="next-prayer">
      <a class="hero-main" href="${href('prayer')}"><div><span class="hero-kicker">الصلاة القادمة</span>${nextPrayerText(data)}</div>
        <span class="dome" aria-hidden="true"></span></a>
      <div class="hero-times" data-prayer-tiles>${prayerTiles(data)}</div></section>
    <section class="card mint quick-log" data-quick-log aria-label="تسجيل الصلاة">${quickLog(data, now)}</section>
    <a class="card row-card" href="${href(reading ? 'quran/resume' : 'quran/1')}"><span class="arch">${icon('book')}</span>
      <span class="row-text"><strong>${reading ? `تابع سورة ${esc(reading.name)}` : 'ابدأ وردك القرآني'}</strong>
        <small>${reading ? positionLabel(reading.ayah, reading.page) : 'من سورة الفاتحة'}</small></span>${icon('chevron', 'row-end')}</a>
    <a class="card warm row-card" href="${href('azkar/' + encodeURIComponent(group))}" data-azkar-group-progress="${group}">
      <span class="row-symbol">${icon(group === 'أذكار الصباح' ? 'sunrise' : 'sunset')}</span>
      <span class="row-text"><strong>${group}</strong><span class="row-progress"><progress max="1" value="0" aria-hidden="true"></progress>
        <small data-text data-daily="azkar"></small></span></span>${icon('chevron', 'row-end')}</a>
  </div>
  <nav class="service-grid" aria-label="الخدمات">${shortcuts.map(id =>
    `<a class="service-card" href="${href(id)}">${icon(navItems[id].symbol)}<span>${shortTitle(id)}</span></a>`).join('')}</nav>
  <div class="home-side">
    <section class="card day-card"><div class="panel-heading"><h2>يومك</h2>${link('prayer/log', 'السجل', 'text-button')}</div>
      <div class="day-ticks" data-day-ticks>${dayTicks(data, now)}</div>
      ${azkarRow('أذكار الصباح')}${azkarRow('أذكار المساء')}
      <a class="day-row" href="${href('tasbih')}"><span>${phraseTitle}</span><progress max="${goal}" value="${Math.min(count, goal)}" aria-hidden="true"></progress>
        <small>${arNum(count)} من ${arNum(goal)}</small></a></section>
    <section class="card quote-card" id="daily-quote" hidden></section>
  </div></div></div>`;
}

export async function fillAzkarProgress(elements) {
  const library = await load('azkar_library');
  const counts = azkarDay();
  for (const element of elements) {
    if (!element.isConnected) continue;
    const rows = library.filter(row => row.category === element.dataset.azkarGroupProgress);
    const bar = element.querySelector('progress');
    bar.max = rows.length;
    bar.value = rows.filter(row => (counts[row.id] || 0) >= row.targetCount).length;
    element.querySelector('[data-text]').textContent = azkarProgressText(rows, counts);
  }
}

export async function fillDailyQuote(element) {
  const [surahId, verseId] = dailyVerse();
  const verse = (await load('daily_verses')).verses.find(row => row.surah === surahId && row.id === verseId);
  if (!element.isConnected || !verse) return;
  element.innerHTML = `<div class="panel-heading"><h2>آية اليوم</h2>${link(`quran/${surahId}/${verseId}`, 'اقرأ في المصحف', 'text-button')}</div>
    <blockquote>${esc(verse.text)}</blockquote><div class="credit">سورة ${esc(verse.name)}، الآية ${arNum(verseId)}. <a href="https://tanzil.net" target="_blank" rel="noopener">مشروع تنزيل</a></div>`;
  element.hidden = false;
}

export function services() {
  return page('كل الخدمات', '', filterBox('services', 'ماذا تريد أن تفعل؟') + '<div id="filtered">' + serviceRows() + '</div>', 'home');
}

export function serviceRows(_, query = '') {
  const found = matchingTabs(query).map(([id]) => id);
  const groups = [
    ['عبادتك', ['prayer', 'qibla', 'azkar', 'tasbih', 'calendar']],
    ['القراءة والاستماع', ['quran', 'hadith', 'duas', 'asma', 'live']],
    ['مساحتك', ['favorites', 'community', 'settings']],
  ];
  return `<p class="pin-count" role="status">المس النجمة لتثبيت خدمة في الرئيسية: ${arNum(state.pins.length)} من ٦</p>` +
    (`<div class="service-groups">${groups.map(([name, ids]) => {
      const visible = ids.filter(id => found.includes(id));
      if (!visible.length) return '';
      return `<section class="service-group"><h2>${name}</h2><div class="card rows">${visible.map(id => {
        const pinned = state.pins.includes(id);
        const label = (pinned ? 'إلغاء تثبيت ' : 'تثبيت ') + navItems[id].title;
        return `<div class="service-choice"><a class="row-link" href="${href(id)}">${icon(navItems[id].symbol)}
          <span><strong>${navItems[id].title}</strong><small>${descriptions[id]}</small></span></a>
          ${action('pin-service', label, 'star', `data-key="${id}" aria-pressed="${pinned}"`, 'icon-button plain')}</div>`;
      }).join('')}</div></section>`;
    }).join('')}</div>`).replace('<div class="service-groups"></div>', empty('لم نجد هذه الخدمة. جرّب كلمة أخرى.'));
}

/** The day drawn as the sun's path, right to left, with the geometry of the app's PrayerSunArc. Decorative. */
export function sunArc({ entries }, now = new Date()) {
  const points = entries.filter(item => item.id !== 'sunrise');
  const [first, last] = [points[0].time, points.at(-1).time];
  const share = time => Math.max(0, Math.min(1, (time - first) / (last - first)));
  const at = part => [164 + 146 * Math.cos(part * Math.PI), 108 - 86 * Math.sin(part * Math.PI)];
  const time = id => entries.find(item => item.id === id).time;
  const day = now >= time('sunrise') && now < time('maghrib');
  const [sx, sy] = at(share(now));
  const n = value => Number(value.toFixed(2));
  return `<svg class="sun-arc" viewBox="0 0 328 128" aria-hidden="true">
    <path class="arc-rest" d="M18 108A146 86 0 0 1 310 108"/><path class="arc-gone" d="M${n(sx)} ${n(sy)}A146 86 0 0 1 310 108"/>
    <path class="arc-ground" d="M0 108H328"/>${points.map(item => {
      const part = share(item.time);
      const [x, y] = at(part);
      const high = y < 55;
      const near = Math.hypot(sx - x, sy - y) < 24;
      const gap = near ? 28 : 12;
      const [tx, anchor] = high ? [x, 'middle'] : part > .5 ? [x + gap, 'start'] : [x - gap, 'end'];
      const ty = high ? y - (near ? 19 : 14) : Math.min(y + 2, 102);
      return `<circle class="${item.time <= now ? 'arc-past' : 'arc-next'}" cx="${n(x)}" cy="${n(y)}" r="5"/><text x="${n(tx)}" y="${n(ty)}" text-anchor="${anchor}">${item.name}</text>`;
    }).join('')}
    <circle class="${day ? 'arc-sun' : 'arc-moon'}" cx="${n(sx)}" cy="${n(sy)}" r="12"/>${day ? '' : `<circle class="arc-shade" cx="${n(sx - 5)}" cy="${n(sy - 3)}" r="10"/>`}</svg>`;
}

/** One day's times. [offset] counts days from today; the log keeps the last seven days. */
export function prayerDay(offset = 0, now = new Date()) {
  const day = dayFromToday(offset, now);
  const noon = new Date(day + 'T12:00:00Z');
  const data = offset ? schedule(now, { ...state }, day) : schedule(now);
  const name = { 0: 'اليوم، ', 1: 'غدًا، ', '-1': 'أمس، ' }[offset] || '';
  return `<div class="day-switch">${action('prayer-day', 'اليوم السابق', 'next', `data-step="-1"${offset <= -6 ? ' disabled' : ''}`, 'icon-button plain')}
      <div aria-live="polite"><strong>${name}${weekday(noon)}</strong><small>${lunarDate(noon, 'UTC')}، ${localDayLabel(noon, { day: 'numeric', month: 'long' }, 'UTC')}</small></div>
      ${action('prayer-day', 'اليوم التالي', 'chevron', `data-step="1"${offset >= 7 ? ' disabled' : ''}`, 'icon-button plain')}</div>
    ${offset ? '<button type="button" class="text-button day-return" data-action="prayer-day" data-step="0">ارجع لليوم</button>' : ''}
    <div class="card prayer-list" ${offset ? '' : 'data-prayer-list'}>${prayerList(data, now, offset)}</div>
    <p class="small log-note" data-logged-note>${loggedNote(day, offset)}</p>`;
}

export function loggedNote(day, offset = 0) {
  const count = logPrayers.filter(([id]) => logged(day, id)).length;
  if (offset > 0) return 'يبدأ التسجيل بعد دخول وقت الصلاة.';
  return `سجّلت ${arNum(count)} من ${arNum(logPrayers.length)}${offset ? '' : ' اليوم'}. المس الدائرة بعد الصلاة لتسجيلها.`;
}

export function prayer() {
  const city = currentCity();
  const method = calculationMethod(city);
  const hanafi = state.madhab === 'hanafi';
  const offerPreset = isNearAleppo(city) && (method !== 'UmmAlQura' || hanafi);
  const place = city.id === 'gps' && isNearAleppo(city) ? 'بالقرب من حلب' : city.name;
  const offset = new Intl.DateTimeFormat('en', { timeZone: city.zone, timeZoneName: 'shortOffset' })
    .formatToParts(new Date()).find(part => part.type === 'timeZoneName')?.value || city.zone;
  const data = schedule();
  return page('الصلاة', '', `<div class="prayer-layout"><div class="prayer-main">
      <section class="hero prayer-hero" data-prayer-date="${data.day}" aria-labelledby="next-prayer">
        <div class="hero-main"><div>${nextPrayerText(data)}</div>${cityButton('city-chip hero-city')}</div>
        <div data-sun-arc>${sunArc(data)}</div></section>
      <section class="prayer-day" data-prayer-day aria-label="مواقيت اليوم">${prayerDay()}</section>
      ${link('prayer/log', 'سجل الصلاة', 'button secondary wide', 'calendar')}</div>
      <form class="card pad prayer-settings" data-form="prayer-settings">
        <div class="panel-heading"><h2>ضبط المواقيت</h2></div>
        <div class="prayer-place">${icon('pin')}<strong>${esc(place)}</strong><bdi>${esc(offset)}</bdi></div>
        ${calculationFields()}
        <div class="method-note small" data-method-note aria-live="polite">${methods[method]} · العصر ${hanafi ? 'عند الحنفية' : 'عند الجمهور'}</div>
        <div class="prayer-preview" data-preview aria-live="polite" hidden></div>
        <button type="submit" class="button wide" disabled>حفظ المواقيت</button>
        ${offerPreset ? '<button type="button" class="text-button" data-action="aleppo-preset">استخدام إعدادات حلب (أم القرى والعصر عند الجمهور)</button>' : ''}
      </form></div>`, '',
    `${link('qibla', 'القبلة', 'chip', 'compass')}${action('jump-settings', 'ضبط المواقيت', 'settings', '', 'icon-button plain settings-jump')}`);
}

export function prayerList({ entries, next, nextDay, city, active, day }, now = new Date(), offset = 0) {
  return entries.map(item => {
    if (item.id === 'sunrise') return `<div class="list-row sunrise-row">${icon('sunrise')}<span>${item.name}</span><bdi>${timeLabel(item.time, city)}</bdi></div>`;
    const upcoming = !offset && !nextDay && item.id === next.id;
    const label = upcoming ? 'القادمة' : !offset && item === active ? 'الحالية' : '';
    return `<div class="list-row${upcoming ? ' is-next' : ''}">
      ${logTick(day, item.id, item.name, 'صلاة ' + item.name, item.time <= now)}<strong>${item.name}</strong>
      ${label ? `<small>${label}</small>` : ''}<bdi>${timeLabel(item.time, city)}</bdi></div>`;
  }).join('');
}

export function previewPrayerSettings(form) {
  const method = form.querySelector('#method-field').value;
  const madhab = form.querySelector('#madhab-field').value;
  const now = new Date();
  const { entries, city } = schedule(now);
  const preview = schedule(now, { method, madhab });
  const changes = preview.entries.filter((entry, index) => entry.time.getTime() !== entries[index].time.getTime());
  const dirty = method !== state.method || madhab !== state.madhab;
  form.querySelector('[type=submit]').disabled = !dirty;
  form.querySelector('[data-method-note]').textContent = methods[calculationMethod(city, method)]
    + ' · العصر ' + (madhab === 'hanafi' ? 'عند الحنفية' : 'عند الجمهور');
  const output = form.querySelector('[data-preview]');
  output.hidden = !dirty;
  output.innerHTML = changes.length ? '<strong>بعد الحفظ اليوم</strong>' + changes.map(entry =>
    `<div>${entry.name} <bdi>${timeLabel(entry.time, city)}</bdi></div>`).join('') : 'لن تتغير مواعيد اليوم.';
}

export function prayerLogStats(days) {
  const counts = days.map(day => logPrayers.filter(([id]) => logged(day.id, id)).length);
  return `<div class="log-stat"><small>اليوم</small><strong>${arNum(counts[0])} من ${arNum(logPrayers.length)}</strong></div>
    <div class="log-stat"><small>آخر سبعة أيام</small>
      <strong>${arNum(counts.reduce((sum, count) => sum + count, 0))} من ${arNum(logPrayers.length * days.length)}</strong></div>`;
}

export function prayerLog() {
  const days = recentDays();
  return page('سجل الصلاة', 'المس أي صلاة لتسجيلها أو إلغاء تسجيلها.', `
    <section class="card log-panel" data-prayer-log="${days[0].id}">
      <div class="log-stats" data-log-stats aria-live="polite">${prayerLogStats(days)}</div>
      <table class="log-table" aria-label="الصلوات المسجّلة خلال آخر سبعة أيام">
        <thead><tr><th scope="col">اليوم</th>${logPrayers.map(([, name]) => `<th scope="col">${name}</th>`).join('')}</tr></thead>
        <tbody>${days.map((day, index) => `<tr${index === 0 ? ' class="log-today"' : ''}>
          <th scope="row"><span class="visually-hidden">${day.label}</span><span aria-hidden="true">${index === 0 ? 'اليوم' : day.short}</span></th>
          ${logPrayers.map(([id, name]) => {
            return `<td>${logTick(day.id, id, name, `${name} · ${day.label}`)}</td>`;
          }).join('')}</tr>`).join('')}</tbody>
      </table>
    </section>`, 'prayer');
}

export function filterBox(kind, placeholder) {
  return `<div class="toolbar filter-tools">${icon("search")}<input type="search" class="field filter-input" data-filter="${kind}" aria-label="${placeholder}" placeholder="${placeholder}"><button type="button" class="text-button" data-action="clear-filter" hidden>مسح</button></div>`;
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
  const results = matchingSurahs(rows, query);
  return results.map(row => `<div class="list-row"><a class="row-link" href="${href('quran/' + row.id)}">
    <span class="list-number">${arNum(row.id)}</span><span><strong>سورة ${esc(row.name)}</strong>
    <small>${esc(row.revelationType)}، ${arNum(row.totalVerses)} آية</small></span>
    </a>${mark('surah-' + row.id)}</div>`).join('') || empty('لم يُعثر على سورة تطابق البحث.');
}

function quranNav(selected) {
  const entries = [['quran', 'السور'], ['quran/index/juz', 'الأجزاء'], ['quran/index/pages', 'الصفحات']];
  return `<nav class="segments" aria-label="فهرس المصحف">${entries.map(([route, title]) => `
    <a href="${href(route)}"${route === selected ? ' aria-current="page"' : ''}>${title}</a>`).join('')}</nav>`;
}

const savedLink = () => link('favorites', 'المحفوظات', 'chip', 'bookmark');

export function quranIndex(rows) {
  const resume = readReading();
  return page('القرآن', '', `${resume ? `<div class="card brand-card resume-card"><span class="arch">${icon('book')}</span>
    <span class="row-text"><strong>سورة ${esc(resume.name)}</strong><small>${positionLabel(resume.ayah, resume.page)}</small></span>
    ${link('quran/resume', 'متابعة القراءة', 'button gold')}</div>` : ''}
    <div class="list-tools">${quranNav('quran')}${filterBox('quran', 'ابحث باسم السورة أو رقمها')}</div>
    <div class="list-grid" id="filtered">${surahRows(rows)}</div>${quranCredit}`, '', savedLink());
}

export function quranJuzIndex(starts, surahs) {
  const parts = starts.map(([id, ayah], index) => {
    const name = surahs.find(row => row.id === id).name;
    return `<div class="list-row"><a class="row-link" href="${href(`quran/${id}/${ayah}`)}">
      <span class="list-number">${arNum(index + 1)}</span><span><strong>الجزء ${arNum(index + 1)}</strong>
      <small>سورة ${esc(name)}، الآية ${arNum(ayah)}</small></span></a></div>`;
  }).join('');
  return page('القرآن', '', `${quranNav('quran/index/juz')}
    <div class="list-grid">${parts}</div>${quranCredit}`, '', savedLink());
}

export function quranPageIndex(count) {
  return page('القرآن', '', `${quranNav('quran/index/pages')}
    <form class="card pad ritual-layout" data-form="jump-page">
      <p class="small">انتقل إلى الآية التي تبدأ عندها الصفحة في مصحف المدينة.</p>
      <div class="form-row"><label for="mushaf-page">رقم الصفحة <span class="muted">(١–${arNum(count)})</span></label>
        <input id="mushaf-page" class="field page-field" type="text" pattern="[0-9٠-٩۰-۹]{1,3}"
          inputmode="numeric" aria-describedby="page-status" required></div>
      <div class="form-actions"><button type="submit" class="button">فتح الصفحة</button></div>
      <p class="status-line" id="page-status" data-page-status role="status"></p>
    </form>${quranCredit}`, '', savedLink());
}

export function reader(chapter, ayah, pageNumber) {
  const id = chapter.id;
  const count = chapter.total_verses;
  return page('سورة ' + esc(chapter.name), `${chapter.type === 'meccan' ? 'مكية' : 'مدنية'}، ${arNum(count)} آية`,
    `<div class="reader"><div class="reader-tools">
      <form data-form="jump" data-id="${id}"><label for="jump-verse">الآية</label>
      <input id="jump-verse" class="field" type="text" inputmode="numeric" pattern="[0-9٠-٩۰-۹]{1,3}" data-max="${count}" value="${arNum(ayah)}" required>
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

export function azkarView(rows, selected, { current, list = false } = {}) {
  const groups = [...new Set(rows.map(row => row.category))];
  const group = groups.includes(selected) ? selected : currentAzkarGroup();
  const entries = rows.filter(row => row.category === group);
  const counts = azkarDay();
  const finished = row => (counts[row.id] || 0) >= row.targetCount;
  const open = entries.find(row => row.id === current)?.id ?? entries.find(row => !finished(row))?.id ?? '';
  const [intro, closing] = azkarNotes[group] || [];
  const symbols = { 'أذكار الصباح': 'sunrise', 'أذكار المساء': 'sunset', 'أذكار بعد الصلاة': 'beads', 'أذكار النوم': 'moon' };
  return page('الأذكار', '', `<div class="ritual-layout" data-azkar-date="${dateKey()}" data-azkar-group="${esc(group)}">
    <nav class="chip-row" aria-label="أقسام الأذكار">${groups.map(title =>
      `<a class="chip" href="${href('azkar/' + encodeURIComponent(title))}" ${title === group ? 'aria-current="page"' : ''}>${icon(symbols[title] || 'spark')}${title.replace('أذكار ', '')}</a>`).join('')}</nav>
    <div class="azkar-status">${action('azkar-previous', 'الذكر السابق', 'next', '', 'icon-button plain')}<strong data-azkar-position></strong><span data-azkar-progress aria-live="polite">أتممت ${azkarProgressText(entries, counts)}</span></div>
    <div class="azkar-segments" data-azkar-segments aria-hidden="true">${entries.map(row => `<i data-id="${row.id}"></i>`).join('')}</div>
    <div class="azkar-deck" data-azkar-deck data-mode="${list ? 'list' : 'one'}" data-current="${open}">
    ${entries.map((row, index) => {
      const count = counts[row.id] || 0;
      return `<article class="card azkar-card" id="zikr-${row.id}" data-zikr="${row.id}" data-goal="${row.targetCount}">
        <div class="panel-heading"><h2>${esc(row.title)}</h2>${mark('zikr-' + row.id)}</div>
        ${intro && index === 0 ? `<p class="small azkar-intro">${intro}</p>` : ''}
        ${/^ps-[678]$/.test(row.id) ? `<p class="small azkar-intro">مجموع التسبيح: <bdi data-prayer-tasbih>${prayerTasbihText(counts)}</bdi></p>` : ''}
        <p class="devotional">${esc(row.text)}</p>
        <details class="azkar-source"><summary>المصدر</summary><p class="credit">${esc(row.publisherId ? row.source.split('https://')[0] : row.source)}
          ${row.publisherId ? `<a href="https://hadeethenc.com/ar/browse/hadith/${Number(row.publisherId)}" target="_blank" rel="noopener">الموسوعة الحديثية</a>` : ''}</p></details>
        <div class="azkar-controls">${action('azkar-undo', 'تراجع عن آخر عدّة', 'undo', `data-id="${row.id}" ${count ? '' : 'disabled'}`, 'icon-button plain')}
          <button type="button" class="count-ring" data-action="azkar-count" data-id="${row.id}" ${finished(row) ? 'disabled' : ''}
            aria-label="عدّ، ${arNum(count)} من ${arNum(row.targetCount)}">${ring(count, row.targetCount)}<strong><bdi>${arNum(count)}</bdi></strong><small>من ${arNum(row.targetCount)}</small></button>
          ${action('azkar-next', 'الذكر التالي', 'chevron', '', 'icon-button plain step')}</div>
      </article>`;
    }).join('')}
      <section class="azkar-finished" data-azkar-finished><span class="arch large">${icon('check')}</span><h2>أتممت ${group}</h2><p>تقبّل الله منك</p>
        ${closing ? `<div class="card pad"><strong>دعاء عام</strong><p>${closing}</p></div>` : ''}
        <button type="button" class="button secondary" data-action="azkar-reset">${icon('reset')}البدء من جديد</button></section>
    </div>
    <p class="credit">${group === 'أذكار بعد الصلاة'
      ? '<a href="https://ibnbaz.org/fatwas/15999/" target="_blank" rel="noopener">كيفية الذكر بعد الفريضة</a>'
      : group !== 'أذكار النوم' ? '<a href="https://risala.prh.gov.sa/en/content/51" target="_blank" rel="noopener">حصن المسلم</a>' : ''}</p>
    ${quranCredit}</div>`, '',
    `${link('tasbih', 'التسبيح', 'chip', 'beads')}
     ${action('azkar-list', list ? 'عرض ذكر واحد' : 'عرض القائمة', list ? 'card' : 'list', `aria-pressed="${list}"`, 'icon-button plain')}`);
}

/** The saved number is the running total; a round is one full goal. */
export function tasbihRound({ count, goal } = state.tasbih) {
  return { shown: count ? (count - 1) % goal + 1 : 0, rounds: Math.floor(count / goal) };
}

export function tasbih() {
  const { phrase, count, goal } = state.tasbih;
  const selected = (phrases.find(item => item[0] === phrase) || phrases[0])[2];
  const { shown, rounds } = tasbihRound();
  return page('التسبيح', '', `<div class="ritual-layout tasbih">
    <div class="chip-row" role="group" aria-label="الأذكار">${phrases.map(([key, title]) => `<button class="chip" type="button"
      data-action="phrase" data-key="${key}" aria-pressed="${phrase === key}">${title}</button>`).join('')}</div>
    <p class="devotional tasbih-phrase">${selected}</p>
    <button class="count-ring large" type="button" data-action="count" aria-label="زيادة عداد التسبيح">${ring(shown, goal)}
      <strong data-counter>${arNum(shown)}</strong><small data-target>من ${arNum(goal)}</small></button>
    <div class="tasbih-row"><button type="button" class="text-button" data-action="decrement" ${count ? '' : 'disabled'}>${icon('undo')}تراجع</button>
      <strong data-rounds role="status">الجولات: ${arNum(rounds)}</strong>
      <button type="button" class="text-button" data-action="reset-count" ${count ? '' : 'disabled'}>${icon('reset')}تصفير</button></div>
    <div data-goals>${goalChoices()}</div>
    <p class="small" data-total>المجموع: ${arNum(count)}</p></div>`, 'azkar');
}

export function goalChoices() {
  const { goal } = state.tasbih;
  const custom = ![33, 99, 100].includes(goal);
  return `<div class="segments" role="group" aria-label="الهدف">${[33, 99, 100].map(value =>
    `<button type="button" data-action="set-goal" data-value="${value}" aria-pressed="${value === goal}">${arNum(value)}</button>`).join('')}
    <button type="button" data-action="goal" aria-pressed="${custom}">${custom ? arNum(goal) : 'هدف آخر'}</button></div>`;
}

const winds = ['الشمال', 'الشمال الشرقي', 'الشرق', 'الجنوب الشرقي', 'الجنوب', 'الجنوب الغربي', 'الغرب', 'الشمال الغربي'];
export const windName = degrees => winds[Math.round(degrees / 45) % 8];

/**
 * What to tell the person holding the phone. [turn] is positive to the right, within ±180.
 * Browsers rarely report how accurate the compass is, so alignment is confirmed only when [exact].
 */
export function qiblaGuidance(turn, exact) {
  const degrees = Math.round(Math.abs(turn));
  if (exact && degrees <= 4) return ['أنت باتجاه القبلة', 'ثبّت الهاتف وابدأ صلاتك', true];
  if (degrees <= (exact ? 4 : 10)) return ['القبلة أمامك تقريبًا', 'طابق الاتجاه مع علامة تعرفها حولك', false];
  return [`استدر ${turn > 0 ? 'يمينًا' : 'يسارًا'} ${arNum(degrees)}°`,
    degrees > 120 ? 'القبلة خلفك تقريبًا' : degrees > 45 ? 'القبلة إلى جانبك' : 'اقتربت، تابع ببطء', false];
}

function qiblaDial(direction) {
  const point = (angle, radius) => {
    const a = angle * Math.PI / 180;
    return [150 + radius * Math.sin(a), 150 - radius * Math.cos(a)].map(value => value.toFixed(1));
  };
  const marks = Array.from({ length: 60 }, (_, index) => {
    const [from, to] = [point(index * 6, 126), point(index * 6, index % 15 ? index % 5 ? 121 : 117 : 113)];
    return `<path class="${index % 5 ? 'minor' : ''}" d="M${from.join(' ')}L${to.join(' ')}"/>`;
  }).join('');
  const letters = [['ش', 0], ['ق', 90], ['ج', 180], ['غ', 270]].map(([letter, angle]) => {
    const [x, y] = point(angle, 84);
    return `<g transform="translate(${x} ${y})"><text class="upright" y="6">${letter}</text></g>`;
  }).join('');
  return `<svg class="dial" data-dial viewBox="0 0 300 300" role="img" aria-label="القبلة على ${arNum(Math.round(direction) % 360)} درجة من الشمال">
    <circle class="dial-halo" cx="150" cy="150" r="148"/><circle class="dial-face" cx="150" cy="150" r="136"/>
    <g class="rose">${marks}${letters}
      <g transform="rotate(${direction.toFixed(2)} 150 150)"><path class="qibla-line" d="M150 84V130"/>
        <g transform="translate(150 32) scale(1.3)"><path class="kaaba" d="M-11-10h22v20h-22z"/><path class="kaaba-band" d="M-11-4h22v4h-22z"/></g></g></g>
    <path class="dial-pointer" d="M150 3l10 17h-20z"/><circle class="dial-hub" cx="150" cy="150" r="7"/></svg>`;
}

export function qiblaWords(title, hint) {
  return `<strong>${title}</strong><span>${hint}</span>`;
}

export const qiblaAtRest = direction => qiblaWords(`القبلة على ${arNum(Math.round(direction) % 360)}° من الشمال`,
  `جهة ${windName(direction)}. مع عقارب الساعة من الشمال الحقيقي.`);

export function qibla() {
  const place = cityButton('chip city-chip', 'من ');
  if (isByKaaba()) {
    return page('القبلة', '', `<div class="ritual-layout qibla"><div class="card qibla-say">${qiblaWords('أنت عند المسجد الحرام',
      'اتجه إلى الكعبة نفسها. في بقية مكة المكرمة استخدم موقعك الدقيق لحساب الاتجاه.')}</div>${place}</div>`, 'prayer');
  }
  const direction = bearing();
  return page('القبلة', '', `<div class="ritual-layout qibla" data-bearing="${direction}">
    <div class="card qibla-say" data-qibla-say>${qiblaAtRest(direction)}</div>
    ${qiblaDial(direction)}
    <p class="dial-legend"><span class="legend-kaaba" aria-hidden="true"></span>علامة الكعبة تدل على القبلة، والسهم العلوي هو <span data-dial-top>الشمال</span>.</p>
    <div class="qibla-actions"><button type="button" class="button" data-action="compass" aria-pressed="false">استخدام بوصلة الجهاز</button>${place}</div>
    <p class="small" id="compass-status" role="status">على الهاتف، شغّل البوصلة لنقول لك كيف تستدير.</p></div>`, 'prayer');
}

export function cityForm() {
  const city = currentCity();
  return `<form data-form="city"><div class="form-row"><label for="city-field">المدينة</label><select id="city-field" class="field">
    ${state.location ? `<option value="gps" ${city.id === 'gps' ? 'selected' : ''}>موقعي الحالي</option>` : ''}
    ${cityList.map(item => `<option value="${item.id}" ${city.id === item.id ? 'selected' : ''}>${item.name}</option>`).join('')}
    </select></div>
    <div class="form-actions"><button type="submit" class="button">حفظ المدينة</button>
    <button type="button" class="button secondary" data-action="geolocate">${icon('locate')}استخدم موقعي</button></div>
    <p class="status-line" id="location-status" role="status"></p>
    <p class="small" id="location-help" hidden>يمكنك اختيار مدينتك من القائمة وحفظها، أو
      <a class="text-button" href="https://ihsan-web-app.netlify.app/#/prayer" target="_blank" rel="noopener">فتح صفحة الصلاة في تبويب جديد</a>.</p></form>`;
}

function calculationFields() {
  return `<div class="form-row"><label for="method-field">طريقة حساب المواقيت</label><select id="method-field" class="field">
    ${Object.entries(methods).map(([key, value]) => `<option value="${key}" ${state.method === key ? 'selected' : ''}>${value}</option>`).join('')}</select></div>
    <div class="form-row"><label for="madhab-field">طريقة حساب العصر</label><select id="madhab-field" class="field">
      <option value="shafi" ${state.madhab === 'shafi' ? 'selected' : ''}>الشافعي والمالكي والحنبلي</option>
      <option value="hanafi" ${state.madhab === 'hanafi' ? 'selected' : ''}>الحنفي</option></select></div>`;
}

export function settings() {
  const row = (attrs, symbol, title, detail, tag = 'a') => `<${tag} class="row-link" ${attrs}>${icon(symbol)}<span><strong>${title}</strong>
    ${detail ? `<small>${detail}</small>` : ''}</span>${icon('chevron', 'row-end')}</${tag}>`;
  const button = (id, ...rest) => row(`type="button" data-action="${id}"`, ...rest, 'button');
  const saved = Object.keys(state.favorites).length;
  return page('حسابي', '', `<div class="settings-layout"><div>
    <form class="card pad profile-card" data-form="settings"><span class="avatar">${icon('user')}</span>
      <div class="form-row"><label for="display-name">الاسم</label>
        <div class="inline-field"><input id="display-name" class="field" maxlength="35" value="${esc(state.name)}" placeholder="أضف اسمك إن أحببت" autocomplete="off">
        <button class="button secondary" type="submit">حفظ</button></div></div></form>
    <section class="card pad privacy-note">${icon('shield')}<div><h2>بياناتك في هذا المتصفح</h2>
      <p class="small">سجلك وعدّاداتك ومحفوظاتك محفوظة هنا فقط. مسح بيانات المتصفح يحذفها.</p></div></section>
    <section class="card pad"><h2>المظهر</h2>${segments('set-theme', 'المظهر', [['light', 'فاتح'], ['dark', 'داكن'], ['system', 'حسب النظام']], state.theme)}</section>
    <section class="card pad"><h2>حجم النص</h2>${segments('set-scale', 'حجم النص', [[100, 'عادي'], [110, 'كبير'], [125, 'أكبر']], state.scale)}
      <p class="devotional sample">بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ</p></section></div>
    <div><section class="card rows">
      ${button('city', 'pin', 'الموقع', esc(currentCity().name))}
      ${row(`href="${href('prayer')}"`, 'clock', 'مواقيت الصلاة', methods[calculationMethod(currentCity())])}
      ${row(`href="${href('prayer/log')}"`, 'calendar', 'سجل الصلاة', 'آخر سبعة أيام')}
      ${row(`href="${href('favorites')}"`, 'bookmark', 'المحفوظات', saved ? `عدد المحفوظات: ${arNum(saved)}` : 'الآيات والأذكار التي تحفظها')}
      ${row(`href="${href('community')}"`, 'heart', 'مجتمع إحسان', 'دفتر مبادراتك للخير')}</section>
    <section class="card rows">
      ${button('privacy', 'lock', 'الخصوصية', 'ما الذي نحفظه وأين')}
      ${button('sources', 'scroll', 'مصادر المحتوى والتراخيص', '')}
      ${button('about', 'info', 'معلومات الإصدار', '')}</section></div></div>`);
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
    cells.push(`<button type="button" data-action="calendar-day" data-date="${date.toISOString().slice(0, 10)}" class="day${isToday ? ' today' : ''}" ${isToday ? 'aria-current="date"' : ''}><strong>${arNum(day)}</strong>
      <small title="${hijri(date, 'UTC')}">${hijri(date, 'UTC', { day: 'numeric', month: 'short' }).replace(/ هـ/g, '')}</small></button>`);
  }
  return page('التقويم الهجري', 'التاريخ الهجري حسب تقويم أم القرى وقد يختلف بحسب رؤية الهلال.', `<div class="card pad calendar-card">
    <div class="section-header"><span class="small">اختر يومًا لعرض مواقيت الصلاة</span>${link("calendar", "اليوم", "text-button")}</div>
    <div class="calendar-head">${previous.getUTCFullYear() >= 1900 ? link(monthRoute(previous), 'السابق', 'button secondary') : '<span></span>'}
    <div class="calendar-label"><strong>${title}</strong><small class="muted">${hijri(first, 'UTC')} – ${hijri(last, 'UTC')}</small></div>
    ${next.getUTCFullYear() <= 2199 ? link(monthRoute(next), 'التالي', 'button secondary') : '<span></span>'}</div>
    <div class="calendar-grid">${['أحد', 'اثنين', 'ثلاثاء', 'أربعاء', 'خميس', 'جمعة', 'سبت']
      .map(day => `<strong class="day-title">${day}</strong>`).join('')}${cells.join('')}</div></div>`, 'prayer');
}

const hadithCredit = '<p class="credit">المصدر <a href="https://hadeethenc.com/ar/" target="_blank" rel="noopener">الموسوعة الحديثية HadeethEnc</a> · <a href="/assets/licenses/HadeethEnc-ar-v1.7.0-NOTICE.txt" target="_blank">بيانات الإصدار</a></p>';

export function hadithRows(rows, query = '', limit = 18) {
  const match = matcher(query);
  const matches = query ? rows.filter(row => match(row.title, row.grade, row.takhrij)) : rows;
  const results = matches.slice(0, limit).map(row => `<div class="list-row"><a class="row-link" href="${href('hadith/' + row.id)}">
    ${tile('scroll')}<span><strong>${esc(row.title)}</strong><small>${esc(row.grade)} · ${esc(row.takhrij)}</small></span></a>
    ${mark('hadith-' + row.id)}</div>`);
  if (!results.length) return empty('لم يُعثر على حديث يطابق البحث.');
  if (matches.length > limit) results.push('<div><button type="button" class="button secondary" data-action="more-hadith">عرض أحاديث أخرى</button></div>');
  return results.join('');
}

export function hadithIndex(rows) {
  return page('الأحاديث النبوية', `${arNum(rows.length)} حديثًا مع التخريج والشرح`,
    `${filterBox('hadith', 'ابحث في عناوين الأحاديث والتخريج')}<div class="list-grid single" id="filtered">${hadithRows(rows)}</div>${hadithCredit}`, 'services');
}

export function hadithDetail(row) {
  return page('الحديث النبوي', '', `<article class="card pad">
    <div class="section-header"><strong>${esc(row.grade)} · ${esc(row.takhrij)}</strong>${mark('hadith-' + row.id)}</div>
    <p class="hadith-text">${esc(row.hadith_text)}</p>
    <details open><summary>الشرح</summary><p class="detail-copy">${esc(row.explanation)}</p></details>
    ${row.benefits && row.benefits !== '....' ? `<details><summary>الفوائد</summary><p class="detail-copy">${esc(row.benefits)}</p></details>` : ''}
    <div class="form-actions"><a class="button secondary" href="https://hadeethenc.com/ar/browse/hadith/${Number(row.id)}" target="_blank" rel="noopener">المصدر ${icon('external')}</a></div>
    </article>${hadithCredit}`, 'hadith');
}

export function duaRows(rows, query = '') {
  const match = matcher(query);
  return rows.filter(row => match(row.title, row.category, row.text, row.reference, row.source)).map(row => `
    <article class="card pad"><div class="section-header"><div><h2>${esc(row.title)}</h2><span class="small">${esc(row.category)}</span></div>
    ${mark('dua-' + row.id)}</div>
    <p class="${row.category === 'أدعية قرآنية' ? 'quran-text' : 'hadith-text'}">${esc(row.text)}</p>
    <p class="credit">${esc(row.reference || row.source)}</p></article>`).join('') || empty('لم يُعثر على دعاء يطابق البحث.');
}

export function duas(rows, selected) {
  const single = rows.find(row => String(row.id) === selected);
  return page('الأدعية', 'أدعية من القرآن والسنة مع مراجعها.', single
    ? duaRows([single]) + quranCredit
    : `${filterBox('duas', 'ابحث عن دعاء')}<div id="filtered" class="card-grid">${duaRows(rows)}</div>${quranCredit}`, single ? 'duas' : 'services');
}

export function nameRows(rows, query = '') {
  const match = matcher(query);
  return rows.filter(row => match(row.name, row.explanation, row.transliteration, row.id)).map(row => `<article class="card pad name-card">
    <div class="section-header"><span class="small">${arNum(row.id)}</span>${mark("asma-" + row.id)}</div><h2>${esc(row.name)}</h2><p>${esc(row.explanation)}</p></article>`).join('') || empty('لم يُعثر على اسم يطابق البحث.');
}

export function asma(rows, selected) {
  const single = rows.find(row => String(row.id) === selected);
  if (single) return page('أسماء الله الحسنى', '', nameRows([single]), 'asma');
  return page('أسماء الله الحسنى', '',
    `${filterBox('asma', 'ابحث في الأسماء')}<div id="filtered" class="names-grid">${nameRows(rows)}</div>`, 'services');
}

export const channels = [
    ['المسجد الحرام', 'مكة المكرمة', 'ihsan_live_haram.jpg', 'الكعبة المشرفة في المسجد الحرام', 'UCos52azQNBgW63_9uDJoPDA'],
    ['المسجد النبوي', 'المدينة المنورة', 'ihsan_live_nabawi.jpg', 'القبة الخضراء ومآذن المسجد النبوي', 'UCROKYPep-UuODNwyipe6JMw'],
  ];
export function live() {
  return page('بث الحرمين', 'شاهد البث عبر القنوات الرسمية.', `<div class="stream-grid">${channels.map(([name, city, image, alt, channel]) =>
    `<article class="card stream-card" id="stream-${channel}"><img width="960" height="540" src="${asset + image}" alt="${alt}">
    <div class="pad"><div class="section-header"><h2>${name}</h2>${mark("live-" + channel)}</div><p class="muted">${city}</p>
    <a class="button" href="https://www.youtube.com/channel/${channel}/live" target="_blank" rel="noopener">افتح البث في يوتيوب ${icon('external')}</a>
    </div></article>`).join('')}</div>
    <div class="form-actions"><a class="button secondary" href="https://haramain.prh.gov.sa/ar/live" target="_blank" rel="noopener">بوابة الحرمين الرسمية ${icon('external')}</a></div>
    <p class="credit stream-credits">صور البطاقات بعد قصّها وتغيير حجمها.
      <a href="https://commons.wikimedia.org/wiki/File:View_of_the_courtyard_of_the_Great_Mosque_of_Mecca,_Saudi_Arabia_(3).jpg" target="_blank" rel="noopener">المسجد الحرام · Richard Mortel</a>
      (<a href="https://creativecommons.org/licenses/by/2.0/" target="_blank" rel="noopener">CC BY 2.0</a>)،
      <a href="https://commons.wikimedia.org/wiki/File:Medium_shot_of_the_Green_Dome_at_The_Prophet%27s_Mosque_(Al_Masjid-e-Nabawi).jpg" target="_blank" rel="noopener">المسجد النبوي · TheHadiRahim · CC0</a>.</p>`, 'services');
}

export function community() {
  const entries = Object.entries(state.journal).filter(([key]) => /^\d+$/.test(key));
  const complete = entries.filter(([, item]) => item.done).length;
  return page('مجتمع إحسان', 'دوّن مبادرات الخير وتابعها في دفتر شخصي على هذا المتصفح.', `<div class="card pad">
    <div class="section-header"><h2>مبادراتي</h2><button type="button" class="button" data-action="new-initiative">${icon('plus')}إضافة مبادرة</button></div>
    ${entries.length ? `<p class="small">المنجزة: ${arNum(complete)} من ${arNum(entries.length)}</p><progress value="${complete}" max="${entries.length}" aria-label="المبادرات المنجزة"></progress>` : ""}
    ${entries.sort(([a], [b]) => Number(b) - Number(a)).map(([id, item]) => `<div class="list-row initiative-row">
      <div class="row-link">${tile(item.done ? 'check' : 'heart')}<div><strong>${esc(item.title)}</strong><small>${esc(item.details)}</small></div></div>
      <div class="actions">${action("edit-initiative", "تعديل المبادرة", "edit", `data-key="${id}"`)}
      ${action('initiative-done', item.done ? 'إعادة فتح المبادرة' : 'إتمام المبادرة', 'check', `data-key="${id}" aria-pressed="${item.done}"`)}
      ${action('initiative-remove', 'حذف المبادرة', 'trash', `data-key="${id}"`)}</div></div>`).join('') || empty('أضف مبادرتك الأولى.')}
    </div>`, 'settings');
}

export function favorites() {
  return page('المحفوظات', 'ارجع إلى ما حفظته من المكتبة والأذكار وبث الحرمين.',
    filterBox('favorites', 'ابحث في المحفوظات') + '<div class="list-grid single" id="filtered">' + favoriteRows() + '</div>', 'settings');
}

export function favoriteRows(_, query = '') {
  const match = matcher(query);
  const list = Object.entries(state.favorites).reverse().filter(([, item]) => match(item.title, item.label));
  return `${list.map(([key, item]) =>
    `<div class="list-row"><a class="row-link" href="${href(esc(item.route))}">${tile(item.icon)}
      <span><strong>${esc(item.title)}</strong><small>${esc(item.label)}</small></span></a>${mark(key)}</div>`).join('') ||
      empty(query ? 'لا توجد محفوظات مطابقة.' : 'تظهر العناصر هنا عند الضغط على علامة الحفظ.')}`;
}
