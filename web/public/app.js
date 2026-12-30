import { searchLibrary } from './search.js';
import { tabs, phrases, icon } from './catalog.js';
import { serviceIds, hijri, localDayLabel, state, persist, load, dateKey, civilDate, currentCity, schedule, untilLabel, timeLabel, normalize, arNum, azkarDay, esc, validTimeZone } from './state.js';
import { declination } from './declination.js';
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
let prayerOffset = 0;
let lastCounted = null;
let advanceTimer;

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

function toast(message, undo) {
  const target = document.querySelector('#toast');
  target.textContent = message;
  if (undo) {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = 'تراجع';
    button.addEventListener('click', () => { target.hidden = true; undo(); }, { once: true });
    target.append(button);
  }
  target.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { target.hidden = true; }, undo ? 6000 : 2700);
}

function save(message) {
  if (!persist()) toast('التخزين المحلي غير متاح في هذا المتصفح.');
  else if (message) toast(message);
}

const systemDark = matchMedia('(prefers-color-scheme: dark)');

function refreshTheme() {
  const dark = state.theme === 'dark' || (state.theme === 'system' && systemDark.matches);
  document.documentElement.style.fontSize = state.scale + '%';
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
  document.querySelector('meta[name="theme-color"]').content = dark ? '#0b1210' : '#f5f1e8';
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
  timer.textContent = untilLabel(upcoming.next.time, now);
  const key = [Math.floor(now / 60000), upcoming.day, upcoming.city.id, state.method, state.madhab].join('|');
  if (!force && key === prayerSignature) return;
  prayerSignature = key;
  main.querySelector('#next-prayer').textContent = upcoming.next.name;
  main.querySelector('[data-next-time]').textContent = view.nextTime(upcoming);
  const put = (selector, build) => {
    const target = main.querySelector(selector);
    const focused = target?.contains(document.activeElement) && document.activeElement.dataset.prayer;
    if (!target) return;
    target.innerHTML = build(upcoming, now);
    if (focused) target.querySelector(`[data-prayer="${focused}"]`)?.focus({ preventScroll: true });
  };
  put('[data-prayer-tiles]', view.prayerTiles);
  put('[data-sun-arc]', view.sunArc);
  put('[data-prayer-list]', view.prayerList);
  put('[data-quick-log]', view.quickLog);
  put('[data-day-ticks]', view.dayTicks);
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
    return { html: view.azkarView(rows, part, { current: detail, list: Boolean(state.azkarList) }), rows };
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
  clearTimeout(advanceTimer);
  prayerOffset = 0;
  if (navigate) {
    hadithLimit = 18;
    lastCounted = null;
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
      if (section === 'live' || state.azkarList) card?.scrollIntoView({ block: 'center' });
    }
    if (section === 'azkar') refreshAzkar();
    if (result.chapter) {
      updateReaderFont();
      readingTracker = trackReading(main.querySelector('.reader'), result.chapter, result.starts, result);
    }
    const quote = main.querySelector('#daily-quote');
    if (quote) view.fillDailyQuote(quote).catch(() => {});
    const progress = main.querySelectorAll('[data-azkar-group-progress]');
    if (progress.length) view.fillAzkarProgress(progress).catch(() => {});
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

function refreshCounter() {
  const { count, goal } = state.tasbih;
  const { shown, rounds } = view.tasbihRound();
  for (const button of main.querySelectorAll('[data-action="decrement"], [data-action="reset-count"]')) button.disabled = !count;
  main.querySelector('[data-counter]').textContent = arNum(shown);
  main.querySelector('[data-target]').textContent = 'من ' + arNum(goal);
  main.querySelector('[data-total]').textContent = 'المجموع: ' + arNum(count);
  const label = 'الجولات: ' + arNum(rounds);
  const status = main.querySelector('[data-rounds]');
  if (status.textContent !== label) status.textContent = label;
  view.setRing(main.querySelector('.count-ring'), shown, goal);
}

function adjustCounter(change) {
  const next = change === 'reset' ? 0 : state.tasbih.count + change;
  state.tasbih.count = Math.max(0, Math.min(999999, next));
  refreshCounter();
  save(change === 1 && state.tasbih.count % state.tasbih.goal === 0 ? 'أتممت هدف التسبيح.' : '');
}

function setGoal(goal) {
  state.tasbih.goal = goal;
  main.querySelector('[data-goals]').innerHTML = view.goalChoices();
  refreshCounter();
  save();
}

const azkarDeck = () => main.querySelector('[data-azkar-deck]');

/** Shows the state of the open section: which dhikr is open, what is done and what can be undone. */
function refreshAzkar() {
  const deck = azkarDeck();
  if (!deck) return;
  const counts = azkarDay();
  const cards = [...deck.querySelectorAll('[data-zikr]')];
  const isDone = card => (counts[card.dataset.zikr] || 0) >= Number(card.dataset.goal);
  const open = deck.dataset.current;
  const at = cards.findIndex(card => card.dataset.zikr === open);
  const list = deck.dataset.mode === 'list';
  cards.forEach((card, index) => {
    const goal = Number(card.dataset.goal);
    const count = counts[card.dataset.zikr] || 0;
    card.classList.toggle('is-current', index === at);
    const button = card.querySelector('[data-action="azkar-count"]');
    button.disabled = count >= goal;
    button.setAttribute('aria-label', `عدّ، ${arNum(count)} من ${arNum(goal)}`);
    button.querySelector('bdi').textContent = arNum(count);
    view.setRing(button, count, goal);
    card.querySelector('[data-action="azkar-undo"]').disabled = !count && (list || !lastCounted);
  });
  const finished = cards.every(isDone);
  deck.querySelector('[data-azkar-finished]').hidden = list ? !finished : at >= 0;
  const position = main.querySelector('[data-azkar-position]');
  position.textContent = list || at < 0 ? '' : `الذكر ${arNum(at + 1)} من ${arNum(cards.length)}`;
  main.querySelector('[data-azkar-progress]').textContent = `أتممت ${arNum(cards.filter(isDone).length)} من ${arNum(cards.length)}`;
  main.querySelectorAll('[data-azkar-segments] i').forEach((segment, index) => {
    segment.className = (isDone(cards[index]) ? 'is-done' : '') + (!list && index === at ? ' is-current' : '');
  });
  const previous = main.querySelector('[data-action="azkar-previous"]');
  previous.hidden = list;
  previous.disabled = at === 0;
  const total = main.querySelector('[data-prayer-tasbih]') && view.prayerTasbihText(counts);
  for (const target of main.querySelectorAll('[data-prayer-tasbih]')) target.textContent = total;
}

/** Opens one dhikr, or the closing panel when [id] is empty, and keeps the keyboard where the person was. */
function openZikr(id) {
  const deck = azkarDeck();
  if (!deck) return;
  clearTimeout(advanceTimer);
  const hadFocus = deck.contains(document.activeElement) || document.activeElement === document.body;
  deck.dataset.current = id;
  main.querySelector('.selected-card')?.classList.remove('selected-card');
  refreshAzkar();
  const target = id ? deck.querySelector(`[data-zikr="${id}"]`) : deck.querySelector('[data-azkar-finished]');
  if (hadFocus) target.querySelector('[data-action="azkar-count"]:enabled, [data-action="azkar-next"], [data-action="azkar-reset"]')?.focus({ preventScroll: true });
  if (main.querySelector('.azkar-status').getBoundingClientRect().top < 0) main.querySelector('.azkar-status').scrollIntoView({ block: 'start' });
}

function moveZikr(step) {
  const ids = [...azkarDeck().querySelectorAll('[data-zikr]')].map(card => card.dataset.zikr);
  const at = ids.indexOf(azkarDeck().dataset.current);
  if (step < 0) return openZikr(ids[at < 0 ? ids.length - 1 : Math.max(0, at - 1)]);
  if (at + 1 < ids.length) return openZikr(ids[at + 1]);
  const counts = azkarDay();
  const waiting = filterRows.find(row => ids.includes(row.id) && (counts[row.id] || 0) < row.targetCount);
  openZikr(waiting ? waiting.id : '');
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
    status.textContent = 'توقفت البوصلة.';
    return;
  }
  if (!window.DeviceOrientationEvent) {
    status.textContent = 'مستشعر الاتجاه غير متاح هنا. استخدم الزاوية من الشمال الحقيقي.';
    return;
  }
  try {
    button.disabled = true;
    if (typeof DeviceOrientationEvent.requestPermission === 'function') {
      const permission = await DeviceOrientationEvent.requestPermission();
      if (permission !== 'granted') throw new Error('permission denied');
    }
    if (!status.isConnected) return;
    const panel = main.querySelector('[data-bearing]');
    const say = panel.querySelector('[data-qibla-say]');
    const dial = panel.querySelector('[data-dial]');
    const top = panel.querySelector('[data-dial-top]');
    const bearing = Number(panel.dataset.bearing);
    // Phones measure from magnetic north; the qibla is measured from true north.
    const { lat, lon } = currentCity();
    const correction = declination(lat, lon);
    let received = false;
    let heading = 0;
    let shown = '';
    const announce = text => { if (status.textContent !== text) status.textContent = text; };
    const update = event => {
      const fromApple = Number.isFinite(event.webkitCompassHeading);
      const magnetic = fromApple ? event.webkitCompassHeading
        : event.absolute && Number.isFinite(event.alpha) ? 360 - event.alpha : NaN;
      if (!Number.isFinite(magnetic) || (fromApple && event.webkitCompassAccuracy < 0)) return;
      if (Math.abs(event.beta) > 55 || Math.abs(event.gamma) > 55) {
        received = true;
        shown = '';
        say.innerHTML = view.qiblaWords('أمسك الهاتف أفقيًا', 'ضعه مستويًا كأنه على راحة يدك');
        say.classList.remove('is-aligned');
        return;
      }
      const reading = magnetic + correction + (screen.orientation?.angle ?? window.orientation ?? 0);
      const change = ((reading - heading + 180) % 360 + 360) % 360 - 180;
      heading += received ? change * .3 : change;
      received = true;
      top.textContent = 'أعلى هاتفك';
      dial.style.setProperty('--turn', -heading + 'deg');
      const turn = ((bearing - heading + 180) % 360 + 360) % 360 - 180;
      const exact = fromApple && event.webkitCompassAccuracy <= 10;
      const [title, hint, aligned] = view.qiblaGuidance(turn, exact);
      if (shown !== title + hint) {
        shown = title + hint;
        say.innerHTML = view.qiblaWords(title, hint);
      }
      if (aligned && !say.classList.contains('is-aligned')) navigator.vibrate?.(40);
      say.classList.toggle('is-aligned', aligned);
      announce(aligned ? 'أنت باتجاه القبلة.' : exact ? 'أمسك الهاتف أفقيًا واستدر معه.'
        : 'الاتجاه تقريبي. حرّك الهاتف على شكل ٨ وأبعده عن المعادن لتحسين الدقة.');
    };
    button.disabled = false;
    button.setAttribute('aria-pressed', 'true');
    button.textContent = 'إيقاف البوصلة';
    status.textContent = 'بانتظار قراءة البوصلة…';
    window.addEventListener('deviceorientationabsolute', update);
    window.addEventListener('deviceorientation', update);
    const timeout = setTimeout(() => {
      if (received) return;
      orientationCleanup();
      status.textContent = 'لا تصل قراءة بوصلة من هذا الجهاز. استخدم الزاوية من الشمال الحقيقي.';
    }, 2500);
    orientationCleanup = () => {
      clearTimeout(timeout);
      window.removeEventListener('deviceorientationabsolute', update);
      window.removeEventListener('deviceorientation', update);
      dial.style.removeProperty('--turn');
      top.textContent = 'الشمال';
      say.innerHTML = view.qiblaAtRest(bearing);
      say.classList.remove('is-aligned');
      button.setAttribute('aria-pressed', 'false');
      button.textContent = 'استخدام بوصلة الجهاز';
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
    <li><a href="/assets/licenses/IBMPlexSansArabic-OFL.txt" target="_blank">ترخيص خط IBM Plex Sans Arabic</a> و<a href="/assets/licenses/ReadexPro-OFL.txt" target="_blank">ترخيص خط Readex Pro</a> و<a href="/assets/licenses/AmiriQuran-OFL.txt" target="_blank">ترخيص خط أميري قرآن</a>.</li>
    <li>فرق الشمال المغناطيسي عن الحقيقي من النموذج المغناطيسي العالمي <span dir="ltr">WMM2020</span> (<span dir="ltr">NOAA</span>، ملكية عامة).</li>
    </ul>`);
}

function privacy() {
  showDialog('الخصوصية', `<ul class="source-list">
    <li>الاسم والمدينة والموقع وسجل الصلاة والعدّادات والمحفوظات والمبادرات تُحفظ في هذا المتصفح، ولا يرسلها الموقع إلى أي جهة.</li>
    <li>إذا سمحت بالموقع فهو يُستخدم داخل المتصفح لحساب المواقيت والقبلة.</li>
    <li>لا إعلانات ولا أدوات تتبّع في الموقع.</li>
    <li>قد يسجّل مزوّد الاستضافة بيانات تقنية عن الزيارة مثل عنوان الشبكة. والروابط الخارجية مثل يوتيوب تخضع لسياسات أصحابها.</li>
    <li>لحذف كل بياناتك امسح بيانات هذا الموقع من إعدادات المتصفح.</li></ul>`);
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
  for (const button of main.querySelectorAll('[data-action="log-prayer"][aria-pressed]')) {
    button.setAttribute('aria-pressed', String(logged(button.dataset.date, button.dataset.prayer)));
  }
  const stats = main.querySelector('[data-log-stats]');
  if (stats) stats.innerHTML = view.prayerLogStats(recentDays());
  const quick = main.querySelector('[data-quick-log]');
  if (quick) quick.innerHTML = view.quickLog(schedule());
  const note = main.querySelector('[data-logged-note]');
  const day = main.querySelector('[data-prayer-day] [data-action="log-prayer"]')?.dataset.date;
  if (note && day) note.textContent = view.loggedNote(day, prayerOffset);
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

function pressSegment(selected) {
  for (const button of selected.parentElement.children) button.setAttribute('aria-pressed', String(button === selected));
}

function setTheme(theme) {
  state.theme = theme;
  refreshTheme();
  save();
  view.chrome(routeOnScreen);
  const choice = main.querySelector(`[data-action="set-theme"][data-value="${theme}"]`);
  if (choice) pressSegment(choice);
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
    main.querySelector('.prayer-settings').scrollIntoView({ block: 'start' });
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
  privacy,
  about,
  retry: () => render(),
  geolocate: button => geolocate(button),
  compass: button => startCompass(button),
  bookmark: button => bookmark(button.dataset.key, button),
  'log-prayer': button => {
    const result = togglePrayer(button.dataset.date, button.dataset.prayer);
    if (!result) { render(); return; }
    refreshPrayerLog();
    if (button.dataset.quick) {
      main.querySelector('[data-quick-log] button')?.focus({ preventScroll: true });
      const { date, prayer } = button.dataset;
      toast('سُجّلت الصلاة.', () => { togglePrayer(date, prayer); refreshPrayerLog(); });
    }
    if (!result.persisted) toast('تعذّر حفظ سجل الصلاة. سيبقى التغيير ظاهرًا حتى إغلاق الصفحة.');
  },
  'prayer-day': button => {
    const step = Number(button.dataset.step);
    prayerOffset = step ? Math.max(-6, Math.min(7, prayerOffset + step)) : 0;
    const section = main.querySelector('[data-prayer-day]');
    section.innerHTML = view.prayerDay(prayerOffset);
    section.querySelector(`[data-step="${step || 1}"]:enabled, [data-step]:enabled`)?.focus({ preventScroll: true });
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
    setTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
    document.querySelector('#topbar [data-action="theme"]').focus();
  },
  'set-theme': button => setTheme(button.dataset.value),
  'set-scale': button => {
    state.scale = Number(button.dataset.value);
    refreshTheme();
    pressSegment(button);
    save();
  },
  'save-position': button => {
    const { id, ayah } = button.dataset;
    if (!readingTracker || !button.isConnected) return;
    main.querySelector('.active-ayah')?.classList.remove('active-ayah');
    button.closest('.ayah-row').classList.add('active-ayah');
    main.querySelector('#jump-verse').value = arNum(ayah);
    const share = main.querySelector('[data-action="share-ayah"]');
    share.dataset.ayah = ayah;
    share.querySelector('span').textContent = 'مشاركة الآية ' + arNum(Number(ayah));
    history.replaceState(history.state, '', view.href(`quran/${id}/${ayah}`));
    toast(readingTracker.choose(Number(ayah)) ? 'حُفظ موضع القراءة.' : 'التخزين المحلي غير متاح في هذا المتصفح.');
  },
  'font-up': () => { state.font++; updateReaderFont(); save(); },
  'font-down': () => { state.font--; updateReaderFont(); save(); },
  'azkar-undo': button => {
    const today = azkarDay();
    const single = azkarDeck().dataset.mode === 'one';
    const id = single && today[lastCounted] ? lastCounted : button.dataset.id;
    if (!today[id]) return;
    today[id]--;
    lastCounted = null;
    save();
    if (single) openZikr(id);
    else refreshAzkar();
  },
  'azkar-count': button => {
    const row = filterRows.find(item => item.id === button.dataset.id);
    const today = azkarDay();
    if (!row || (today[row.id] || 0) >= row.targetCount) return;
    today[row.id] = (today[row.id] || 0) + 1;
    lastCounted = row.id;
    const done = today[row.id] === row.targetCount;
    save(done && row.targetCount > 1 ? 'أُكمل الذكر.' : '');
    refreshAzkar();
    if (done && azkarDeck().dataset.mode === 'one') advanceTimer = setTimeout(() => moveZikr(1), 450);
  },
  'azkar-next': () => moveZikr(1),
  'azkar-previous': () => moveZikr(-1),
  'azkar-list': async () => {
    state.azkarList = !state.azkarList;
    save();
    await render();
    main.querySelector('[data-action="azkar-list"]')?.focus({ preventScroll: true });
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
  'set-goal': button => {
    const goal = Number(button.dataset.value);
    setGoal(goal);
    main.querySelector(`[data-action="set-goal"][data-value="${goal}"]`).focus();
  },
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
      save('حُفظ الاسم.');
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
      lastCounted = null;
      save('صُفّرت عدادات القسم.');
      render().then(() => main.querySelector('.is-current [data-action="azkar-count"], [data-action="azkar-count"]')?.focus({ preventScroll: true }));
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
      modal.close();
      setGoal(goal);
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
systemDark.addEventListener('change', () => {
  if (state.theme !== 'system') return;
  refreshTheme();
  view.chrome(routeOnScreen);
});
refreshTheme();
history.scrollRestoration = 'manual';
view.chrome(route()[0]);
await restoreLocationZone();
render({ navigate: Boolean(location.hash.match(/^#\//)) });
setInterval(tick, 1000);
