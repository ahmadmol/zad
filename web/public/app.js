import { searchLibrary } from './search.js';
import { tabs, phrases, icon } from './catalog.js';
import { serviceIds, hijri, localDayLabel, state, persist, load, dateKey, civilDate, schedule, countdown, timeLabel, normalize, arNum, azkarDay, esc, validTimeZone } from './state.js';
import { logPrefix, logged, recentDays, togglePrayer } from './prayer-log.js';
import { pageForVerse, readHistoryPosition, readReading, trackReading } from './reading.js';
import { resolveTimeZone } from './timezone.js';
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
  document.documentElement.style.fontSize = state.scale + '%';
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
  if (main.querySelector('[data-prayer-date]').dataset.prayerDate !== upcoming.day) {
    render();
    return;
  }
  timer.textContent = countdown(upcoming.next.time, now);
  const key = [upcoming.day, upcoming.city.id, state.method, state.madhab, upcoming.next.id, upcoming.nextDay, upcoming.active?.id].join('|');
  if (!force && key === prayerSignature) return;
  prayerSignature = key;
  main.querySelector('#next-prayer').textContent = 'صلاة ' + upcoming.next.name;
  main.querySelector('[data-next-time]').textContent = (upcoming.nextDay ? 'غدًا ' : '') + timeLabel(upcoming.next.time, upcoming.city);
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
    return { html: view.asma(rows, part), rows };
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
  orientationCleanup();
  if (navigate) {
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
    const filter = main.querySelector('[data-filter]');
    const savedList = history.state?.ihsanList;
    if (filter && savedList?.kind === filter.dataset.filter) {
      filter.value = savedList.value;
      hadithLimit = savedList.limit;
      runFilter(savedList.kind, filter.value);
      if (navigate) window.scrollTo(0, savedList.scroll || 0);
    }
    const selected = section === 'azkar' && detail ? 'zikr-' + detail : section === 'live' && part ? 'stream-' + part : '';
    if (selected) {
      const card = document.getElementById(selected);
      card?.classList.add('selected-card');
      card?.scrollIntoView({ block: 'center' });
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
    const daily = main.querySelector('[data-daily="azkar"]');
    if (daily) view.fillDailyAzkar(daily).catch(() => {});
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
  showDialog('البحث في إحسان', '<input type="search" id="global-search" class="field" aria-label="كلمات البحث" placeholder="آية أو حديث أو دعاء أو خدمة…"><div id="search-results" class="dialog-results" aria-live="polite"></div>');
  document.querySelector('#global-search').focus();
  search('');
}

let searchTimer;
function search(query) {
  clearTimeout(searchTimer);
  const target = modal.querySelector('#search-results');
  const term = normalize(query);
  if (!term) {
    target.innerHTML = view.empty('ابحث بكلمة أو اكتب رقم السورة والآية مثل ٢:٢٥٥');
    return;
  }
  target.innerHTML = '<p class="small">جارٍ البحث…</p>';
  searchTimer = setTimeout(async () => {
    const { results, partial } = await searchLibrary(term);
    if (!target.isConnected || !modal.open || normalize(modal.querySelector('#global-search').value) !== term) return;
    target.innerHTML = (partial ? '<p class="small">تعذّر تحميل بعض المصادر. <button class="text-button" type="button" data-action="retry-search">إعادة المحاولة</button></p>' : '') +
      (results.map(([path, title, symbol, type]) =>
        `<div class="list-row"><a href="${view.href(path)}" class="row-link" data-search-result>${view.tile(symbol)}<span>
        <strong>${esc(title)}</strong><small>${esc(type)}</small></span>${icon('chevron')}</a></div>`).join('') || view.empty('لا توجد نتائج مطابقة.'));
  }, 180);
}

function rememberList(kind, value, scroll = 0) {
  history.replaceState({ ...history.state, ihsanList: { kind, value, limit: hadithLimit, scroll } }, '');
}

function runFilter(kind, value) {
  const target = document.querySelector('#filtered');
  if (!target) return;
  const renderer = { quran: view.surahRows, hadith: view.hadithRows, duas: view.duaRows, asma: view.nameRows,
    services: view.serviceRows, favorites: view.favoriteRows }[kind];
  main.querySelector('[data-action="clear-filter"]').hidden = !value;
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
  const [type, first, verse] = key.split('-');
  const id = type === 'verse' ? first : key.slice(type.length + 1);
  button.disabled = true;
  try {
    let item;
    if (type === 'verse' || type === 'surah') {
      const row = (await load('quran')).surahs.find(chapter => String(chapter.id) === id);
      if (row) item = { title: 'سورة ' + row.name, label: verse ? 'الآية ' + arNum(Number(verse)) : 'سورة', route: `quran/${id}${verse ? '/' + verse : ''}`, icon: 'book' };
    } else if (type === 'zikr') {
      const row = (await load('azkar_library')).find(entry => entry.id === id);
      if (row) item = { title: row.title, label: row.category, route: 'azkar/' + encodeURIComponent(row.category) + '/' + id, icon: 'spark' };
    } else if (type === 'asma') {
      const row = (await load('asma')).find(entry => String(entry.id) === id);
      if (row) item = { title: row.name, label: 'أسماء الله الحسنى', route: 'asma/' + id, icon: 'flower' };
    } else if (type === 'live') {
      const row = view.channels.find(entry => entry[4] === id);
      if (row) item = { title: row[0], label: 'بث الحرمين', route: 'live/' + id, icon: 'video' };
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
  main.querySelector('[data-remaining]').textContent = view.remainingCount();
  for (const button of main.querySelectorAll('[data-action="decrement"], [data-action="reset-count"]')) {
    button.disabled = !state.tasbih.count;
  }
  main.querySelector('[data-counter]').textContent = arNum(state.tasbih.count);
  main.querySelector('progress').value = Math.min(state.tasbih.count, state.tasbih.goal);
  save(state.tasbih.count === state.tasbih.goal && change === 1 ? 'أتممت هدف التسبيح.' : '');
}

async function geolocate(button) {
  const status = document.querySelector('#location-status');
  const help = document.querySelector('#location-help');
  if (!window.isSecureContext || !navigator.geolocation) {
    status.textContent = 'تحديد الموقع غير متاح في هذا المتصفح. اختر المدينة يدويًا.';
    help.hidden = false;
    return;
  }
  const activeRequest = () => status.isConnected && modal.open;
  const findPosition = options => new Promise((resolve, reject) =>
    navigator.geolocation.getCurrentPosition(resolve, reject, options));
  button.disabled = true;
  help.hidden = true;
  status.textContent = 'جارٍ تحديد الموقع…';
  try {
    let position;
    try {
      position = await findPosition({ enableHighAccuracy: false, timeout: 9000, maximumAge: 180000 });
    } catch (error) {
      if (!activeRequest() || (error.code !== 2 && error.code !== 3)) throw error;
      status.textContent = 'جارٍ إعادة المحاولة بدقة أعلى…';
      position = await findPosition({ enableHighAccuracy: true, timeout: 23000, maximumAge: 0 });
    }
    if (!activeRequest()) return;
    const { latitude, longitude } = position.coords;
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
      throw new Error('Invalid position');
    }
    const zone = await resolveTimeZone(latitude, longitude).catch(() => null);
    if (!activeRequest()) return;
    if (!validTimeZone(zone)) {
      status.textContent = 'تعذّر تحديد المنطقة الزمنية لموقعك. اختر مدينتك لعرض مواقيت الصلاة بتوقيتها المحلي.';
      help.hidden = false;
      return;
    }
    state.city = 'gps';
    state.location = {
      id: 'gps', name: 'موقعي الحالي', lat: latitude, lon: longitude,
      zone, zoneSource: 'coordinates',
    };
    orientationCleanup();
    const field = document.querySelector('#city-field');
    if (!field.querySelector('[value="gps"]')) field.prepend(new Option('موقعي الحالي', 'gps'));
    field.value = 'gps';
    status.textContent = persist()
      ? 'حُفظ موقعك الحالي وتحدّثت مواقيت الصلاة واتجاه القبلة.'
      : 'استُخدم موقعك لهذه الجلسة. تعذّر حفظه في تخزين المتصفح.';
    render();
  } catch (error) {
    if (!activeRequest()) return;
    const policy = document.permissionsPolicy || document.featurePolicy;
    const errorMessages = {
      1: policy?.allowsFeature?.('geolocation') === false
        ? 'هذه النافذة تمنع الوصول إلى الموقع. افتح الرابط مباشرة في متصفح الهاتف.'
        : 'إذن الموقع محظور. فعّله للموقع في إعدادات المتصفح ثم أعد المحاولة.',
      2: 'لم يصل موقع من الجهاز رغم الطلب. شغّل خدمة الموقع على الجهاز وأعد المحاولة.',
      3: 'انتهت مهلة تحديد الموقع. تأكّد من تشغيل خدمة الموقع وحاول مجددًا.',
    };
    status.textContent = errorMessages[error.code] || 'تعذّر قراءة موقعك. يمكنك اختيار المدينة يدويًا.';
    help.hidden = false;
  } finally {
    if (activeRequest()) button.disabled = false;
  }
}

async function restoreLocationZone() {
  const saved = state.location;
  if (!saved || (saved.zoneSource === 'coordinates' && validTimeZone(saved.zone))) return;
  const zone = await resolveTimeZone(saved.lat, saved.lon).catch(() => null);
  if (saved !== state.location) return;
  if (validTimeZone(zone)) {
    state.location = { ...saved, zone, zoneSource: 'coordinates' };
    persist();
  }
}

async function startCompass(button) {
  const status = document.querySelector('#compass-status');
  if (button.getAttribute('aria-pressed') === 'true') {
    orientationCleanup();
    status.textContent = 'توقفت البوصلة. حاذِ الشمال في الرسم مع الشمال الحقيقي.';
    return;
  }
  if (!window.DeviceOrientationEvent) {
    status.textContent = 'مستشعر الاتجاه غير متاح. يمكنك قراءة الزاوية من الشمال الحقيقي.';
    return;
  }
  try {
    button.disabled = true;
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
    button.disabled = false;
    button.setAttribute('aria-pressed', 'true');
    button.textContent = 'إيقاف البوصلة';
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
      needle.style.setProperty('--bearing', startAngle + 'deg');
      button.setAttribute('aria-pressed', 'false');
      button.textContent = 'استخدام بوصلة الجهاز';
      window.removeEventListener('deviceorientationabsolute', update);
      window.removeEventListener('deviceorientation', update);
      orientationCleanup = () => {};
    };
  } catch {
    button.disabled = false;
    status.textContent = 'يلزم إذن الوصول إلى مستشعر الاتجاه لتشغيل البوصلة.';
  }
}

function sources() {
  showDialog('مصادر المحتوى', `<ul class="source-list">
    <li><a href="https://tanzil.net" target="_blank" rel="noopener">مشروع تنزيل</a> للنص القرآني العثماني · <a href="/assets/licenses/Tanzil-COPYRIGHT.txt" target="_blank">حقوق النص</a>.</li>
    <li><a href="https://hadeethenc.com/ar/" target="_blank" rel="noopener">الموسوعة الحديثية HadeethEnc</a> للأحاديث وشروحها · <a href="/assets/licenses/HadeethEnc-ar-v1.7.0-NOTICE.txt" target="_blank">بيانات الإصدار</a>.</li>
    <li>تُحسب مواقيت الصلاة محليًا وفق الطريقة المختارة باستخدام <a href="https://github.com/batoulapps/adhan-js" target="_blank" rel="noopener">مكتبة Adhan</a>.</li>
    <li><a href="/assets/licenses/Timezone-Lookup-NOTICE.txt" target="_blank">مصدر بيانات المناطق الزمنية وترخيصها</a>.</li>
    <li><a href="/assets/licenses/IBMPlexSansArabic-OFL.txt" target="_blank">ترخيص خط IBM Plex Sans Arabic</a> و<a href="/assets/licenses/AmiriQuran-OFL.txt" target="_blank">ترخيص خط أميري قرآن</a>.</li>
    </ul>`);
}

async function about() {
  showDialog('عن إحسان', '<p class="status-line" id="build-info" role="status">جارٍ تحميل معلومات الإصدار…</p>');
  const status = modal.querySelector('#build-info');
  try {
    const response = await fetch('/build.json', { cache: 'no-store' });
    if (!response.ok) throw new Error('Build information unavailable');
    const { version, build } = await response.json();
    if (status.isConnected) status.textContent = `الإصدار ${version} · رقم البناء ${build}`;
  } catch {
    if (status.isConnected) status.textContent = 'معلومات الإصدار غير متاحة في هذه النسخة.';
  }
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
  'retry-search': () => search(modal.querySelector('#global-search').value),
  'clear-filter': () => {
    const input = main.querySelector('[data-filter]');
    input.value = '';
    input.dispatchEvent(new Event('input', { bubbles: true }));
    input.focus();
  },
  'pin-service': button => {
    const id = button.dataset.key;
    if (!serviceIds.includes(id)) return;
    const pinned = state.pins.includes(id);
    if (!pinned && state.pins.length >= 6) return toast('ألغِ تثبيت خدمة قبل إضافة أخرى.');
    state.pins = pinned ? state.pins.filter(key => key !== id) : [...state.pins, id];
    save(pinned ? 'أُلغي التثبيت.' : 'ثُبّتت الخدمة في الرئيسية.');
    runFilter('services', main.querySelector('[data-filter]').value);
    main.querySelector(`[data-action="pin-service"][data-key="${id}"]`).focus({ preventScroll: true });
  },
  'calendar-day': button => {
    const day = button.dataset.date;
    const date = new Date(day + 'T12:00:00Z');
    const { city, entries } = schedule(date, { ...state }, day);
    showDialog(localDayLabel(date, { dateStyle: 'full' }, 'UTC'),
      `<p>${hijri(date, 'UTC')} · ${esc(city.name)}</p><div class="prayer-list">${entries.map(item =>
        `<div class="list-row">${icon(item.icon)}${item.name}<bdi>${timeLabel(item.time, city)}</bdi></div>`).join('')}</div>`);
  },
  city: () => showDialog('موقع مواقيت الصلاة', view.cityForm()),
  'jump-settings': () => {
    main.querySelector('.prayer-settings').scrollIntoView({ block: 'center' });
    main.querySelector('#method-field').focus({ preventScroll: true });
  },
  'aleppo-preset': () => {
    state.method = 'Auto';
    state.madhab = 'shafi';
    save('حُفظت طريقة الحساب التلقائية والعصر عند الجمهور.');
    render();
  },
  close: () => modal.close(),
  sources,
  about,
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
  'azkar-undo': button => handlers['azkar-count'](button, -1),
  'azkar-count': (button, delta = 1) => {
    const row = filterRows.find(item => item.id === button.dataset.id);
    if (!row) return;
    const today = azkarDay();
    today[row.id] = Math.max(0, Math.min(row.targetCount, (today[row.id] || 0) + delta));
    const actions = button.closest('.actions');
    actions.querySelector('[data-action="azkar-undo"]').disabled = !today[row.id];
    button = actions.querySelector('[data-action="azkar-count"]');
    save(today[row.id] === row.targetCount ? 'أُكمل الذكر.' : '');
    const done = today[row.id] === row.targetCount;
    button.previousElementSibling.querySelector('bdi').textContent = arNum(today[row.id]) + ' / ' + arNum(row.targetCount);
    button.disabled = done;
    button.innerHTML = done ? icon('check') + 'اكتمل' : icon('plus') + 'تمّت القراءة';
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
    state.tasbih.counts[state.tasbih.phrase] = state.tasbih.count;
    state.tasbih.phrase = key;
    state.tasbih.count = state.tasbih.counts[key] || 0;
    save();
    await render();
    main.querySelector(`[data-action="phrase"][data-key="${key}"]`)?.focus();
  },
  count: () => adjustCounter(1),
  decrement: () => adjustCounter(-1),
  'reset-count': () => showDialog('تصفير عدّاد الذكر الحالي؟',
    '<p>ستبقى عدّادات الأذكار الأخرى كما هي.</p><div class="form-actions"><button type="button" class="button" data-action="confirm-reset">تصفير</button><button type="button" class="button secondary" data-action="close">إلغاء</button></div>'),
  'confirm-reset': () => { modal.close(); adjustCounter('reset'); },
  goal: () => {
    showDialog('هدف التسبيح', `<form data-form="goal"><div class="form-row"><label for="goal-field">عدد التسبيحات</label>
      <input type="text" inputmode="numeric" pattern="[0-9٠-٩۰-۹]{1,5}" id="goal-field" class="field" value="${state.tasbih.goal}" required></div>
      <div class="form-actions"><button class="button" type="submit">حفظ الهدف</button></div></form>`);
    document.querySelector('#goal-field').select();
  },
  'more-hadith': () => {
    hadithLimit += 18;
    runFilter('hadith', main.querySelector('[data-filter="hadith"]')?.value || '');
  },
  'new-initiative': () => showDialog('مبادرة جديدة', '<form data-form="initiative"><div class="form-row"><label for="initiative-title">اسم المبادرة</label><input class="field" id="initiative-title" maxlength="70" required></div><div class="form-row"><label for="initiative-details">ملاحظات</label><textarea class="field" id="initiative-details" maxlength="420"></textarea></div><div class="form-actions"><button type="submit" class="button">حفظ المبادرة</button></div></form>'),
  'edit-initiative': button => {
    const key = button.dataset.key;
    const item = state.journal[key];
    if (!item) return;
    handlers['new-initiative']();
    modal.querySelector('#dialog-title').textContent = 'تعديل المبادرة';
    modal.querySelector('form').dataset.key = key;
    modal.querySelector('#initiative-title').value = item.title;
    modal.querySelector('#initiative-details').value = item.details;
  },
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

document.addEventListener('click', async event => {
  const filter = main.querySelector('[data-filter]');
  if (filter && event.target.closest('a[href]')) rememberList(filter.dataset.filter, filter.value, window.scrollY);
  const anchor = event.target.closest('a[data-search-result]');
  if (anchor) {
    modal.close();
    if (location.hash === anchor.getAttribute('href')) main.focus();
    return;
  }
  const button = event.target.closest('button[data-action]');
  const id = button?.dataset.action;
  if (id && Object.hasOwn(handlers, id)) {
    try {
      await handlers[id](button);
    } catch (error) {
      console.error(error);
      toast('تعذّر تنفيذ الإجراء. حاول مجددًا.');
    }
  }
});

document.addEventListener('input', event => {
  const input = event.target;
  if (['jump-verse', 'goal-field', 'initiative-title'].includes(input.id)) input.setCustomValidity('');
  if (input.id === 'global-search') search(input.value);
  if (input.id === 'mushaf-page') {
    input.removeAttribute('aria-invalid');
    main.querySelector('[data-page-status]').textContent = '';
  }
  if (input.dataset.filter) {
    hadithLimit = 18;
    runFilter(input.dataset.filter, input.value);
    rememberList(input.dataset.filter, input.value);
  }
});

document.addEventListener('keydown', event => {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault();
    searchDialog();
  }
});

document.addEventListener('change', event => {
  const form = event.target.closest('[data-form="prayer-settings"]');
  if (form) view.previewPrayerSettings(form);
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
    case 'prayer-settings':
      state.method = value('method-field');
      state.madhab = value('madhab-field');
      save('حُفظت الإعدادات وتحدّثت المواقيت.');
      render();
      break;
    case 'settings':
      state.name = value('display-name').trim();
      state.scale = Number(value('scale-field'));
      state.theme = value('theme-field');
      state.method = value('method-field');
      state.madhab = value('madhab-field');
      refreshTheme();
      view.chrome('settings');
      save('حُفظت التفضيلات.');
      break;
    case 'jump': {
      const field = form.querySelector('#jump-verse');
      const verse = Number(normalize(field.value));
      if (!Number.isInteger(verse) || verse < 1 || verse > Number(field.dataset.max)) {
        field.setCustomValidity('أدخل رقم آية بين ١ و' + arNum(Number(field.dataset.max)));
        field.reportValidity();
        return;
      }
      go(`quran/${form.dataset.id}/${verse}`);
      break;
    }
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
    case 'goal': {
      const goal = Number(normalize(value('goal-field')));
      if (!Number.isInteger(goal) || goal < 1 || goal > 99999) {
        const field = form.querySelector('#goal-field');
        field.setCustomValidity('أدخل هدفًا بين ١ و٩٩٩٩٩');
        field.reportValidity();
        return;
      }
      state.tasbih.goal = goal;
      modal.close();
      main.querySelector('[data-target]').textContent = 'الهدف ' + arNum(state.tasbih.goal);
      main.querySelector('progress').max = state.tasbih.goal;
      main.querySelector('progress').value = Math.min(state.tasbih.count, state.tasbih.goal);
      main.querySelector('[data-remaining]').textContent = view.remainingCount();
      save('حُفظ الهدف.');
      break;
    }
    case 'initiative': {
      const title = value('initiative-title').trim();
      if (!title) {
        const input = form.querySelector('#initiative-title');
        input.setCustomValidity('اكتب اسم المبادرة');
        input.reportValidity();
        return;
      }
      const key = form.dataset.key || Date.now();
      state.journal[key] = { title, details: value('initiative-details').trim(), done: state.journal[key]?.done || false };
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
  if (modal.open) modal.close();
  if (/^#\//.test(location.hash) || !location.hash) render({ navigate: true });
});
window.addEventListener('pagehide', () => readingTracker?.flush());
document.addEventListener('visibilitychange', () => {
  if (document.hidden) readingTracker?.flush();
  else tick();
});
window.addEventListener('storage', event => {
  if (event.key === null || event.key.startsWith(logPrefix)) refreshPrayerLog();
});
refreshTheme();
history.scrollRestoration = 'manual';
view.chrome(route()[0]);
await restoreLocationZone();
render({ navigate: Boolean(location.hash.match(/^#\//)) });
setInterval(tick, 1000);
