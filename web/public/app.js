import { tabs, phrases, icon } from './catalog.js';
import { state, persist, load, dateKey, civilDate, schedule, countdown, normalize, arNum, azkarDay, esc } from './state.js';
import { logPrefix, logged, recentDays, togglePrayer } from './prayer-log.js';
import { pageForVerse, readHistoryPosition, readReading, trackReading } from './reading.js';
import * as view from './views.js';

const main = document.querySelector('#main');
const modal = document.querySelector('#modal');
let generation = 0;
let prayerSignature = '';
let filterRows = [];
let hadithLimit = 18;
let toastTimer;
let routeOnScreen = 'home';
let orientationCleanup = () => {};
let lastTrigger;
let readingTracker;

function route() {
  const path = location.hash.match(/^#\/(.*)$/)?.[1] || 'home';
  const [section, ...rest] = path.split('/');
  try {
    return [section, ...rest.map(decodeURIComponent)];
  } catch {
    return ['unknown'];
  }
}

function go(id) {
  const url = view.href(id);
  if (location.hash !== url) {
    location.hash = url;
    return;
  }
  readingTracker?.stop();
  readingTracker = null;
  history.replaceState({ ...history.state, ihsanReading: null }, '');
  render({ navigate: true });
}

function toast(message) {
  const target = document.querySelector('#toast');
  target.textContent = message;
  target.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { target.hidden = true; }, 2700);
}

function save(message) {
  if (!persist()) toast('التخزين المحلي غير متاح في هذا المتصفح.');
  else if (message) toast(message);
}

function refreshTheme() {
  document.documentElement.dataset.theme = state.theme;
  document.querySelector('meta[name="theme-color"]').content = state.theme === 'dark' ? '#14241e' : '#f6f3ea';
}

function tick(force = false) {
  const azkar = main.querySelector('[data-azkar-date]');
  if (azkar && !modal.open && azkar.dataset.azkarDate !== dateKey()) {
    render();
    return;
  }
  const log = main.querySelector('[data-prayer-log]');
  if (log && log.dataset.prayerLog !== dateKey()) {
    render();
    return;
  }
  const timer = main.querySelector('[data-countdown]');
  if (!timer) return;
  const now = new Date();
  const upcoming = schedule(now);
  timer.textContent = countdown(upcoming.next.time, now);
  const key = [dateKey(now), upcoming.city.id, state.method, state.madhab, upcoming.next.id, upcoming.nextDay].join('|');
  if (!force && key === prayerSignature) return;
  prayerSignature = key;
  main.querySelector('#next-prayer').textContent = 'صلاة ' + upcoming.next.name;
  main.querySelector('[data-prayer-tiles]').innerHTML = view.prayerTiles(upcoming);
  const list = main.querySelector('[data-prayer-list]');
  if (list) list.innerHTML = view.prayerList(upcoming);
}

const noRoute = () => view.page('الصفحة غير موجودة', '', view.link('home', 'العودة إلى الرئيسية'));
const readOnly = { services: view.services, prayer: view.prayer, tasbih: view.tasbih, qibla: view.qibla,
  settings: view.settings, live: view.live, favorites: view.favorites, community: view.community, home: view.home };

async function pageContent(section, part, detail) {
  if (section === 'prayer' && part === 'log') return { html: view.prayerLog() };
  if (Object.hasOwn(readOnly, section)) return { html: readOnly[section]() };
  if (section === 'calendar') {
    const now = civilDate(dateKey());
    const year = Number(part);
    const month = Number(detail);
    const valid = Number.isInteger(year) && year >= 1900 && year <= 2199 && Number.isInteger(month) && month >= 1 && month <= 12;
    return { html: view.calendar(valid ? year : now.getFullYear(), valid ? month - 1 : now.getMonth()) };
  }
  if (section === 'quran' && part === 'index') {
    if (detail === 'juz') {
      const [starts, { surahs }] = await Promise.all([load('quran_juz_starts'), load('quran')]);
      return { html: view.quranJuzIndex(starts, surahs) };
    }
    if (detail === 'pages') return { html: view.quranPageIndex((await load('mushaf_page_starts')).length) };
    return { html: noRoute() };
  }
  if (section === 'quran' && part) {
    const saved = part === 'resume' ? readReading() : readHistoryPosition();
    if (part === 'resume' && !saved) {
      const rows = (await load('quran')).surahs;
      return { html: view.quranIndex(rows), rows };
    }
    const requestedId = part === 'resume' ? String(saved.id) : part;
    const [chapters, starts] = await Promise.all([load('quran_full'), load('mushaf_page_starts')]);
    const chapter = chapters.find(row => String(row.id) === requestedId);
    if (!chapter) return { html: noRoute() };
    const ayah = Number(saved?.ayah ?? detail ?? 1);
    if (!Number.isInteger(ayah) || ayah < 1 || ayah > chapter.total_verses) return { html: noRoute() };
    return { html: view.reader(chapter, ayah, pageForVerse(starts, chapter.id, ayah)),
      chapter, starts, ayah, offset: saved?.offset, scrollToVerse: Boolean(saved || detail) };
  }
  if (section === 'quran') {
    const rows = (await load('quran')).surahs;
    return { html: view.quranIndex(rows), rows };
  }
  if (section === 'azkar') {
    const rows = await load('azkar_library');
    return { html: view.azkarView(rows, part), rows };
  }
  if (section === 'hadith') {
    const rows = (await load('hadith_index')).records;
    if (!part) return { html: view.hadithIndex(rows), rows };
    const item = rows.find(row => row.id === part);
    if (!item) return { html: noRoute() };
    const details = (await load('hadith-' + item.batch)).records.find(row => row.id === part);
    return { html: details ? view.hadithDetail(details) : noRoute() };
  }
  if (section === 'duas') {
    const rows = await load('verified_duas');
    return { html: view.duas(rows, part), rows };
  }
  if (section === 'asma') {
    const rows = await load('asma');
    return { html: view.asma(rows), rows };
  }
  return { html: noRoute() };
}

function updateReaderFont() {
  const sizes = [1.4, 1.62, null, 2.25, 2.6, 2.95];
  const reader = main.querySelector('.reader');
  if (!reader) return;
  const size = sizes[state.font];
  if (size) reader.style.setProperty('--reader-size', size + 'rem');
  else reader.style.removeProperty('--reader-size');
  main.querySelector('[data-action="font-down"]').disabled = state.font <= 0;
  main.querySelector('[data-action="font-up"]').disabled = state.font >= sizes.length - 1;
}

async function render({ navigate = false } = {}) {
  readingTracker?.stop();
  readingTracker = null;
  const key = ++generation;
  const [section, part, detail] = route();
  if (navigate) {
    orientationCleanup();
    hadithLimit = 18;
    main.innerHTML = '<p class="loading" role="status">جارٍ فتح القسم…</p>';
  }
  try {
    const result = await pageContent(section, part, detail);
    if (key !== generation) return;
    filterRows = result.rows || [];
    if (routeOnScreen !== section || navigate || !document.querySelector('#sidebar').children.length) view.chrome(section);
    routeOnScreen = section;
    const title = tabs.find(([id]) => id === section)?.[1];
    document.title = section === 'home' ? 'إحسان | رفيقك اليومي' : (title || 'الصفحة غير موجودة') + ' | إحسان';
    main.innerHTML = result.html;
    if (navigate) {
      window.scrollTo(0, 0);
      main.focus({ preventScroll: true });
    }
    if (result.chapter) {
      updateReaderFont();
      readingTracker = trackReading(main.querySelector('.reader'), result.chapter, result.starts, result);
    }
    if (section === 'qibla') {
      const needle = main.querySelector('[data-bearing]');
      if (needle) needle.style.setProperty('--bearing', needle.dataset.bearing + 'deg');
    }
    const quote = main.querySelector('#daily-quote');
    if (quote) view.fillDailyQuote(quote).catch(() => {});
    tick(true);
  } catch (error) {
    if (key !== generation) return;
    console.error(error);
    view.chrome(section);
    main.innerHTML = view.page('تعذّر فتح القسم', 'يمكنك إعادة المحاولة.', '<button type="button" data-action="retry" class="button">إعادة المحاولة</button>');
  }
}

function showDialog(title, body) {
  if (!modal.open) lastTrigger = document.activeElement;
  modal.innerHTML = `<div class="dialog-heading"><h2 id="dialog-title">${title}</h2>${view.action('close', 'إغلاق', 'close')}</div>${body}`;
  if (!modal.open) modal.showModal();
}

modal.addEventListener('click', event => {
  if (event.target === modal) {
    const bounds = modal.getBoundingClientRect();
    if (event.clientX < bounds.left || event.clientX > bounds.right || event.clientY < bounds.top || event.clientY > bounds.bottom) modal.close();
  }
});

modal.addEventListener('close', () => {
  if (lastTrigger?.isConnected && !main.contains(document.activeElement)) lastTrigger.focus();
});

function searchDialog() {
  showDialog('البحث في إحسان', '<input type="search" id="global-search" class="field" aria-label="كلمات البحث" placeholder="اكتب اسم سورة أو خدمة…"><div id="search-results" class="dialog-results" aria-live="polite"></div>');
  document.querySelector('#global-search').focus();
  search('');
}

async function search(query) {
  const target = document.querySelector('#search-results');
  const term = normalize(query);
  if (!term) {
    target.innerHTML = view.empty('ابحث عن سورة أو خدمة.');
    return;
  }
  const matchingTabs = tabs.filter(([, title]) => normalize(title).includes(term))
    .map(([id, title, symbol]) => [id, title, symbol, 'خدمة']);
  let chapters = [];
  try {
    chapters = (await load('quran')).surahs
      .filter(chapter => [chapter.name, 'سورة ' + chapter.name, chapter.id, chapter.englishName].some(text => normalize(text).includes(term)))
      .map(chapter => ['quran/' + chapter.id, 'سورة ' + chapter.name, 'book', 'القرآن الكريم']);
  } catch {}
  if (!target.isConnected || normalize(document.querySelector('#global-search').value) !== term) return;
  target.innerHTML = [...matchingTabs, ...chapters].slice(0, 14).map(([path, title, symbol, type]) =>
    `<div class="list-row"><a href="${view.href(path)}" class="row-link" data-search-result>${view.tile(symbol)}<span>
    <strong>${esc(title)}</strong><small>${type}</small></span>${icon('chevron')}</a></div>`).join('') || view.empty('لا توجد نتائج مطابقة.');
}

function runFilter(kind, value) {
  const target = document.querySelector('#filtered');
  if (!target) return;
  const renderer = { quran: view.surahRows, hadith: view.hadithRows, duas: view.duaRows, asma: view.nameRows }[kind];
  if (renderer) target.innerHTML = renderer(filterRows, value, hadithLimit);
}

async function bookmark(key, button) {
  if (state.favorites[key]) {
    delete state.favorites[key];
    save('أُزيل من المحفوظات.');
    if (routeOnScreen === 'favorites') render();
    else button.outerHTML = view.mark(key);
    return;
  }
  const [type, id, verse] = key.split('-');
  button.disabled = true;
  try {
    let item;
    if (type === 'verse' || type === 'surah') {
      const row = (await load('quran')).surahs.find(chapter => String(chapter.id) === id);
      if (row) item = { title: 'سورة ' + row.name, label: verse ? 'الآية ' + arNum(Number(verse)) : 'سورة', route: `quran/${id}${verse ? '/' + verse : ''}`, icon: 'book' };
    } else if (type === 'hadith') {
      const row = (await load('hadith_index')).records.find(entry => entry.id === id);
      if (row) item = { title: row.title, label: 'حديث نبوي', route: 'hadith/' + id, icon: 'scroll' };
    } else if (type === 'dua') {
      const row = (await load('verified_duas')).find(entry => String(entry.id) === id);
      if (row) item = { title: row.title, label: row.category, route: 'duas/' + id, icon: 'hands' };
    }
    if (!item) return;
    state.favorites[key] = item;
    save('أُضيف إلى المحفوظات.');
    button.outerHTML = view.mark(key);
  } catch {
    toast('تعذّر حفظ هذا العنصر. حاول مجددًا.');
  } finally {
    button.disabled = false;
  }
}

function adjustCounter(change) {
  const next = change === 'reset' ? 0 : state.tasbih.count + change;
  state.tasbih.count = Math.max(0, Math.min(999999, next));
  main.querySelector('[data-counter]').textContent = arNum(state.tasbih.count);
  main.querySelector('progress').value = Math.min(state.tasbih.count, state.tasbih.goal);
  save(state.tasbih.count === state.tasbih.goal && change === 1 ? 'أتممت هدف التسبيح.' : '');
}

function geolocate(button) {
  const status = document.querySelector('#location-status');
  if (!navigator.geolocation) {
    status.textContent = 'تحديد الموقع غير متاح. اختر المدينة يدويًا.';
    return;
  }
  button.disabled = true;
  status.textContent = 'جارٍ تحديد الموقع…';
  navigator.geolocation.getCurrentPosition(({ coords }) => {
    if (!status.isConnected || !modal.open) return;
    state.city = 'gps';
    state.location = {
      id: 'gps', name: 'موقعي الحالي', lat: coords.latitude, lon: coords.longitude,
      zone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC',
    };
    orientationCleanup();
    modal.close();
    save('حُفظ موقعك الحالي.');
    render();
  }, () => {
    status.textContent = 'تعذّر تحديد الموقع. تحقّق من إذن المتصفح أو اختر المدينة يدويًا.';
    button.disabled = false;
  }, { timeout: 12000, maximumAge: 90000 });
}

async function startCompass(button) {
  const status = document.querySelector('#compass-status');
  if (!window.DeviceOrientationEvent) {
    status.textContent = 'مستشعر الاتجاه غير متاح. يمكنك قراءة الزاوية من الشمال الحقيقي.';
    return;
  }
  try {
    if (typeof DeviceOrientationEvent.requestPermission === 'function') {
      const permission = await DeviceOrientationEvent.requestPermission();
      if (permission !== 'granted') throw new Error('permission denied');
    }
    if (!status.isConnected) return;
    const needle = main.querySelector('[data-bearing]');
    const startAngle = Number(needle.dataset.bearing);
    let received = false;
    let previousAngle = startAngle;
    const update = event => {
      const heading = event.webkitCompassHeading ?? (event.absolute && Number.isFinite(event.alpha) ? 360 - event.alpha : NaN);
      if (!Number.isFinite(heading)) return;
      if (!received) status.textContent = 'البوصلة مفعّلة. أمسك الهاتف أفقيًا.';
      received = true;
      const angle = startAngle - heading - (screen.orientation?.angle || window.orientation || 0);
      previousAngle += ((angle - previousAngle + 180) % 360 + 360) % 360 - 180;
      needle.style.setProperty('--bearing', previousAngle + 'deg');
    };
    button.disabled = true;
    status.textContent = 'بانتظار قراءة البوصلة…';
    window.addEventListener('deviceorientationabsolute', update);
    window.addEventListener('deviceorientation', update);
    const timeout = setTimeout(() => {
      if (received) return;
      status.textContent = 'لم تصل قراءة من المستشعر. يمكنك استخدام الزاوية الظاهرة.';
      orientationCleanup();
      button.disabled = false;
    }, 2500);
    orientationCleanup = () => {
      clearTimeout(timeout);
      window.removeEventListener('deviceorientationabsolute', update);
      window.removeEventListener('deviceorientation', update);
      orientationCleanup = () => {};
    };
  } catch {
    status.textContent = 'يلزم إذن الوصول إلى مستشعر الاتجاه لتشغيل البوصلة.';
  }
}

function sources() {
  showDialog('مصادر المحتوى', `<ul class="source-list">
    <li><a href="https://tanzil.net" target="_blank" rel="noopener">مشروع تنزيل</a> للنص القرآني العثماني · <a href="/assets/licenses/Tanzil-COPYRIGHT.txt" target="_blank">حقوق النص</a>.</li>
    <li><a href="https://hadeethenc.com/ar/" target="_blank" rel="noopener">الموسوعة الحديثية HadeethEnc</a> للأحاديث وشروحها · <a href="/assets/licenses/HadeethEnc-ar-v1.7.0-NOTICE.txt" target="_blank">بيانات الإصدار</a>.</li>
    <li>تُحسب مواقيت الصلاة محليًا وفق الطريقة المختارة باستخدام <a href="https://github.com/batoulapps/adhan-js" target="_blank" rel="noopener">مكتبة Adhan</a>.</li>
    <li><a href="/assets/licenses/IBMPlexSansArabic-OFL.txt" target="_blank">ترخيص خط IBM Plex Sans Arabic</a> و<a href="/assets/licenses/AmiriQuran-OFL.txt" target="_blank">ترخيص خط أميري قرآن</a>.</li>
    </ul>`);
}

function refreshPrayerLog() {
  const stats = main.querySelector('[data-log-stats]');
  if (!stats) return;
  stats.innerHTML = view.prayerLogStats(recentDays());
  for (const button of main.querySelectorAll('[data-action="log-prayer"]')) {
    const selected = logged(button.dataset.date, button.dataset.prayer);
    if (button.getAttribute('aria-pressed') === String(selected)) continue;
    button.setAttribute('aria-pressed', String(selected));
    button.innerHTML = icon(selected ? 'check' : 'plus');
  }
}

function shareAyah(button) {
  const { id, ayah } = button.dataset;
  const url = new URL(view.href(`quran/${id}/${ayah}`), location.href);
  const nativeShare = typeof navigator.share === 'function';
  showDialog('مشاركة الآية', `<div class="form-row"><label for="ayah-link">رابط الآية ${arNum(Number(ayah))}</label>
    <input id="ayah-link" class="field" dir="ltr" readonly value="${esc(url.href)}"></div>
    <div class="form-actions"><button type="button" class="button" data-action="copy-ayah">${icon('copy')}نسخ الرابط</button>
    ${nativeShare ? `<button type="button" class="button secondary" data-action="native-share">${icon('share')}مشاركة عبر الجهاز</button>` : ''}</div>
    <p id="ayah-share-status" class="status-line" role="status"></p>`);
}

async function jumpToPage(form) {
  const input = form.querySelector('#mushaf-page');
  const status = form.querySelector('[data-page-status]');
  const starts = await load('mushaf_page_starts');
  if (!form.isConnected) return;
  const page = Number(normalize(input.value));
  const start = starts[page - 1];
  if (!Number.isInteger(page) || !start) {
    status.textContent = `أدخل رقم صفحة بين ١ و${arNum(starts.length)}.`;
    input.setAttribute('aria-invalid', 'true');
    input.focus();
    return;
  }
  go(`quran/${start[0]}/${start[1]}`);
}

const handlers = {
  search: searchDialog,
  city: () => showDialog('موقع مواقيت الصلاة', view.cityForm()),
  close: () => modal.close(),
  sources,
  retry: () => render(),
  geolocate: button => geolocate(button),
  compass: button => startCompass(button),
  bookmark: button => bookmark(button.dataset.key, button),
  'log-prayer': button => {
    const result = togglePrayer(button.dataset.date, button.dataset.prayer);
    if (!result) { render(); return; }
    refreshPrayerLog();
    if (!result.persisted) toast('تعذّر حفظ سجل الصلاة. سيبقى التغيير ظاهرًا حتى إغلاق الصفحة.');
  },
  'share-ayah': shareAyah,
  'copy-ayah': async () => {
    const input = document.querySelector('#ayah-link');
    const status = document.querySelector('#ayah-share-status');
    try {
      await navigator.clipboard.writeText(input.value);
      status.textContent = 'نُسخ رابط الآية.';
    } catch {
      input.focus();
      input.select();
      status.textContent = 'تعذّر النسخ التلقائي. يمكنك نسخ الرابط المحدد.';
    }
  },
  'native-share': async () => {
    const url = document.querySelector('#ayah-link').value;
    const status = document.querySelector('#ayah-share-status');
    try {
      await navigator.share({ title: 'إحسان · ' + main.querySelector('h1').textContent, url });
    } catch (error) {
      if (error.name !== 'AbortError') status.textContent = 'تعذّرت المشاركة عبر الجهاز. يمكنك نسخ الرابط.';
    }
  },
  theme: () => {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    refreshTheme();
    save();
    view.chrome(routeOnScreen);
    document.querySelector('#topbar [data-action="theme"]').focus();
    if (routeOnScreen === 'settings') document.querySelector('#theme-field').value = state.theme;
  },
  'save-position': button => {
    const { id, ayah } = button.dataset;
    if (!readingTracker || !button.isConnected) return;
    main.querySelector('.active-ayah')?.classList.remove('active-ayah');
    button.closest('.ayah-row').classList.add('active-ayah');
    main.querySelector('#jump-verse').value = ayah;
    const share = main.querySelector('[data-action="share-ayah"]');
    share.dataset.ayah = ayah;
    share.querySelector('span').textContent = 'مشاركة الآية ' + arNum(Number(ayah));
    history.replaceState(history.state, '', view.href(`quran/${id}/${ayah}`));
    toast(readingTracker.choose(Number(ayah)) ? 'حُفظ موضع القراءة.' : 'التخزين المحلي غير متاح في هذا المتصفح.');
  },
  'font-up': () => { state.font++; updateReaderFont(); save(); },
  'font-down': () => { state.font--; updateReaderFont(); save(); },
  'azkar-count': button => {
    const row = filterRows.find(item => item.id === button.dataset.id);
    if (!row) return;
    const today = azkarDay();
    today[row.id] = Math.min(row.targetCount, (today[row.id] || 0) + 1);
    save(today[row.id] === row.targetCount ? 'أُكمل الذكر.' : '');
    const done = today[row.id] === row.targetCount;
    button.previousElementSibling.querySelector('bdi').textContent = arNum(today[row.id]) + ' / ' + arNum(row.targetCount);
    if (done) {
      button.disabled = true;
      button.innerHTML = icon('check') + 'اكتمل';
    }
    const progress = main.querySelector('[data-azkar-progress]');
    if (progress) progress.textContent = view.azkarProgressText(filterRows.filter(item => item.category === row.category), today);
    const tasbih = main.querySelector('[data-prayer-tasbih]');
    if (tasbih) tasbih.textContent = view.prayerTasbihText(today);
  },
  'azkar-reset': () => {
    const group = main.querySelector('[data-azkar-group]')?.dataset.azkarGroup;
    if (!group) return;
    showDialog('إعادة ضبط العدادات', `<p>صفّر عدادات قسم ${esc(group)} للبدء من جديد.</p>
      <form data-form="reset-azkar" data-category="${esc(group)}">
        <div class="form-actions"><button type="submit" class="button">تصفير العدادات</button>
          <button type="button" class="button secondary" data-action="close">إلغاء</button></div>
      </form>`);
  },
  phrase: async button => {
    const { key } = button.dataset;
    if (key === state.tasbih.phrase || !phrases.some(item => item[0] === key)) return;
    state.tasbih.phrase = key;
    state.tasbih.count = 0;
    save();
    await render();
    main.querySelector(`[data-action="phrase"][data-key="${key}"]`)?.focus();
  },
  count: () => adjustCounter(1),
  decrement: () => adjustCounter(-1),
  'reset-count': () => adjustCounter('reset'),
  goal: () => {
    showDialog('هدف التسبيح', `<form data-form="goal"><div class="form-row"><label for="goal-field">عدد التسبيحات</label>
      <input type="number" min="1" max="99999" id="goal-field" class="field" value="${state.tasbih.goal}" required></div>
      <div class="form-actions"><button class="button" type="submit">حفظ الهدف</button></div></form>`);
    document.querySelector('#goal-field').select();
  },
  'more-hadith': () => {
    hadithLimit += 18;
    runFilter('hadith', main.querySelector('[data-filter="hadith"]')?.value || '');
  },
  'new-initiative': () => showDialog('مبادرة جديدة', '<form data-form="initiative"><div class="form-row"><label for="initiative-title">اسم المبادرة</label><input class="field" id="initiative-title" maxlength="70" required></div><div class="form-row"><label for="initiative-details">ملاحظات</label><textarea class="field" id="initiative-details" maxlength="420"></textarea></div><div class="form-actions"><button type="submit" class="button">حفظ المبادرة</button></div></form>'),
  'initiative-done': button => {
    const row = state.journal[button.dataset.key];
    if (!row) return;
    row.done = !row.done;
    save();
    render();
  },
  'initiative-remove': button => {
    showDialog('حذف المبادرة؟', `<form data-form="initiative-remove" data-key="${button.dataset.key}"><div class="form-actions"><button class="button" type="submit">حذف</button><button class="button secondary" type="button" data-action="close">إلغاء</button></div></form>`);
  },
};

document.addEventListener('click', event => {
  const anchor = event.target.closest('a[data-search-result]');
  if (anchor) {
    modal.close();
    if (location.hash === anchor.getAttribute('href')) main.focus();
    return;
  }
  const button = event.target.closest('button[data-action]');
  const id = button?.dataset.action;
  if (id && Object.hasOwn(handlers, id)) {
    Promise.resolve().then(() => handlers[id](button)).catch(error => {
      console.error(error);
      toast('تعذّر تنفيذ الإجراء. حاول مجددًا.');
    });
  }
});

document.addEventListener('input', event => {
  const input = event.target;
  if (input.id === 'global-search') search(input.value);
  if (input.id === 'mushaf-page') {
    input.removeAttribute('aria-invalid');
    main.querySelector('[data-page-status]').textContent = '';
  }
  if (input.dataset.filter) {
    hadithLimit = 18;
    runFilter(input.dataset.filter, input.value);
  }
});

document.addEventListener('keydown', event => {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault();
    searchDialog();
  }
});

document.addEventListener('submit', event => {
  const form = event.target;
  if (!form.dataset.form) return;
  event.preventDefault();
  const value = id => document.getElementById(id).value;
  switch (form.dataset.form) {
    case 'city':
      state.city = value('city-field');
      orientationCleanup();
      modal.close();
      save('حُفظت المدينة.');
      render();
      break;
    case 'settings':
      state.name = value('display-name').trim();
      state.theme = value('theme-field');
      state.method = value('method-field');
      state.madhab = value('madhab-field');
      refreshTheme();
      view.chrome('settings');
      save('حُفظت التفضيلات.');
      break;
    case 'jump':
      go(`quran/${form.dataset.id}/${Number(value('jump-verse'))}`);
      break;
    case 'jump-page':
      jumpToPage(form).catch(() => {
        const status = form.querySelector('[data-page-status]');
        status.textContent = 'تعذّر فتح الصفحة. حاول مجددًا.';
      });
      break;
    case 'reset-azkar': {
      const today = azkarDay();
      for (const row of filterRows) {
        if (row.category === form.dataset.category) delete today[row.id];
      }
      modal.close();
      save('صُفّرت عدادات القسم.');
      render().then(() => main.querySelector('[data-action="azkar-reset"]')?.focus({ preventScroll: true }));
      break;
    }
    case 'goal':
      state.tasbih.goal = Number(value('goal-field'));
      modal.close();
      main.querySelector('[data-target]').textContent = 'الهدف ' + arNum(state.tasbih.goal);
      main.querySelector('progress').max = state.tasbih.goal;
      main.querySelector('progress').value = Math.min(state.tasbih.count, state.tasbih.goal);
      save('حُفظ الهدف.');
      break;
    case 'initiative': {
      const title = value('initiative-title').trim();
      if (!title) return;
      state.journal[Date.now()] = { title, details: value('initiative-details').trim(), done: false };
      modal.close();
      save('حُفظت المبادرة.');
      render();
      break;
    }
    case 'initiative-remove':
      delete state.journal[form.dataset.key];
      modal.close();
      save('حُذفت المبادرة.');
      render();
      break;
  }
});

window.addEventListener('hashchange', () => {
  if (/^#\//.test(location.hash) || !location.hash) render({ navigate: true });
});
window.addEventListener('pagehide', () => readingTracker?.flush());
document.addEventListener('visibilitychange', () => {
  if (document.hidden) readingTracker?.flush();
});
window.addEventListener('storage', event => {
  if (event.key === null || event.key.startsWith(logPrefix)) refreshPrayerLog();
});
refreshTheme();
history.scrollRestoration = 'manual';
view.chrome(route()[0]);
render({ navigate: Boolean(location.hash.match(/^#\//)) });
setInterval(tick, 1000);
