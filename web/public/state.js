import { CalculationMethod, Coordinates, Madhab, PolarCircleResolution, PrayerTimes, Qibla } from './assets/vendor/adhan.mjs';
import { cityList, methods, prayers, phrases, tabs } from './catalog.js';

const key = 'ihsan-web-v1';
let cachePrayer;
const resources = new Map();
const zoneValidity = new Map();
const stored = (() => {
  try { return JSON.parse(localStorage.getItem(key) || '{}') || {}; }
  catch { return {}; }
})();

export const state = {
  theme: 'light', name: '', city: 'aleppo', location: null,
  method: 'Auto', madhab: 'shafi', font: 2,
  reading: null, favorites: {}, tasbih: { phrase: phrases[0][0], goal: 33, count: 0 },
  azkar: {}, journal: {}, ...stored,
};
export const serviceIds = tabs.map(([id]) => id).filter(id => !['home', 'services'].includes(id));
state.pins = [...new Set(Array.isArray(state.pins) ? state.pins : [])].filter(id => serviceIds.includes(id)).slice(0, 6);
if (![100, 110, 125].includes(state.scale)) state.scale = 100;
if (!['light', 'dark', 'system'].includes(state.theme)) state.theme = 'light';
if (!state.tasbih || typeof state.tasbih !== 'object') state.tasbih = { phrase: phrases[0][0], goal: 33, count: 0 };
state.tasbih.counts = { ...state.tasbih.counts };

export function persist() {
  try {
    localStorage.setItem(key, JSON.stringify(state));
    return true;
  } catch {
    return false;
  }
}

export function load(name) {
  if (!resources.has(name)) {
    resources.set(name, fetch(`/assets/data/${name}.json`).then(response => {
      if (!response.ok) throw new Error(`Could not load ${name}`);
      return response.json();
    }).catch(error => {
      resources.delete(name);
      throw error;
    }));
  }
  return resources.get(name);
}

export function validTimeZone(zone) {
  if (typeof zone !== 'string' || !zone) return false;
  if (!zoneValidity.has(zone)) {
    try {
      new Intl.DateTimeFormat('en', { timeZone: zone });
      zoneValidity.set(zone, true);
    } catch {
      zoneValidity.set(zone, false);
    }
  }
  return zoneValidity.get(zone);
}

export function currentCity() {
  const location = state.location;
  if (state.city === 'gps' && location && Number.isFinite(location.lat) && Number.isFinite(location.lon)
      && Math.abs(location.lat) <= 90 && Math.abs(location.lon) <= 180
      && validTimeZone(location.zone)) return location;
  return cityList.find(city => city.id === state.city) || cityList[0];
}

export function dateKey(date = new Date(), zone = currentCity().zone) {
  const fields = new Intl.DateTimeFormat('en-CA', {
    timeZone: zone, year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(date);
  return ['year', 'month', 'day'].map(type => fields.find(field => field.type === type).value).join('-');
}

export function civilDate(key) {
  const [year, month, day] = key.split('-').map(Number);
  return new Date(year, month - 1, day, 12);
}

export function localDayLabel(date, options, zone = currentCity().zone) {
  return new Intl.DateTimeFormat('ar-u-nu-arab', { timeZone: zone, ...options }).format(date);
}

export function hijri(date = new Date(), zone = currentCity().zone, options) {
  return localDayLabel(date, {
    calendar: 'islamic-umalqura',
    ...(options || { day: 'numeric', month: 'long', year: 'numeric' }),
  }, zone);
}

export function arNum(number) {
  return number.toLocaleString('ar-EG', { useGrouping: false });
}

const aleppo = cityList.find(city => city.id === 'aleppo');

export function isNearAleppo(city) {
  // Match Android's 20 km radius without snapping GPS coordinates to the city centre.
  const east = (city.lon - aleppo.lon) * Math.cos(city.lat * Math.PI / 180);
  return Math.hypot(city.lat - aleppo.lat, east) * 111.2 <= 20;
}

// Same ordered regions as Android's RegionalPrayerMethod. Only used for automatic selection.
const regions = [
  [24.4, 26.2, 50.7, 51.7, 'Qatar'], [28.5, 30.1, 46.5, 48.5, 'Kuwait'],
  [22.6, 26.1, 51.5, 56.4, 'Dubai'], [29, 37.4, 38.8, 48.6, 'Egyptian'],
  [32.3, 36.8, 35.6, 42.4, 'Egyptian'], [29.2, 34.7, 34.2, 39.3, 'Egyptian'],
  [35.8, 42.2, 25.6, 44.9, 'Turkey'], [12, 32.2, 34.9, 60, 'UmmAlQura'],
  [-35, 37.6, -18, 34.9, 'Egyptian'], [-12, 12, 34.9, 52, 'Egyptian'],
  [5, 37.5, 61, 92.7, 'Karachi'], [-11, 7.5, 95, 141, 'Singapore'],
  [15, 72, -170, -50, 'NorthAmerica'],
];

export function calculationMethod(city, preference = state.method) {
  if (preference !== 'Auto' && Object.hasOwn(methods, preference)) return preference;
  if (isNearAleppo(city)) return 'UmmAlQura';
  return regions.find(([south, north, west, east]) =>
    city.lat >= south && city.lat <= north && city.lon >= west && city.lon <= east)?.[4] || 'MuslimWorldLeague';
}

export function schedule(now = new Date(), preferences = state, day = dateKey(now)) {
  const city = currentCity();
  const signature = [day, city.id, city.lat, city.lon, city.zone, preferences.method, preferences.madhab].join('|');
  let timetable = cachePrayer;
  if (timetable?.signature !== signature) {
    const date = civilDate(day);
    const method = calculationMethod(city, preferences.method);
    const params = CalculationMethod[method]();
    if (method === 'UmmAlQura') {
      // Use the city's civil day, independent of the browser's time zone.
      const month = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', {
        timeZone: 'UTC', month: 'numeric',
      }).format(new Date(day + 'T12:00:00Z'));
      if (Number(month) === 9) params.ishaInterval = 120;
    }
    params.madhab = preferences.madhab === 'hanafi' ? Madhab.Hanafi : Madhab.Shafi;
    params.polarCircleResolution = PolarCircleResolution.AqrabBalad;
    const coordinates = new Coordinates(city.lat, city.lon);
    const prayerTimes = new PrayerTimes(coordinates, date, params);
    const entries = prayers.map(([id, name, icon]) => ({ id, name, icon, time: prayerTimes[id] }));
    date.setDate(date.getDate() + 1);
    const tomorrow = new PrayerTimes(coordinates, date, params);
    timetable = { signature, entries, tomorrow: { ...entries[0], time: tomorrow.fajr } };
    if (preferences === state) cachePrayer = timetable;
  }
  const { entries, tomorrow } = timetable;
  const next = entries.find(entry => entry.id !== 'sunrise' && entry.time > now) || tomorrow;
  const latest = entries.findLast(entry => entry.time <= now);
  const active = latest?.id === 'sunrise' ? null : latest;
  return { entries, next, nextDay: next === tomorrow, city, day, active };
}

export function timeLabel(time, city = currentCity()) {
  if (!Number.isFinite(time?.getTime())) return '—';
  return localDayLabel(time, { hour: 'numeric', minute: '2-digit', hour12: true }, city.zone);
}

const hourUnit = count => count === 1 ? 'ساعة' : count === 2 ? 'ساعتين' : arNum(count) + (count < 11 ? ' ساعات' : ' ساعة');
const minuteUnit = count => count === 1 ? 'دقيقة' : count === 2 ? 'دقيقتين' : arNum(count) + (count < 11 ? ' دقائق' : ' دقيقة');

/** Time left in words, as the app says it: بعد ساعتين و٤١ دقيقة. */
export function untilLabel(time, now = new Date()) {
  if (!Number.isFinite(time?.getTime())) return '—';
  const minutes = Math.max(1, Math.ceil((time - now) / 60000));
  const hours = Math.floor(minutes / 60);
  return 'بعد ' + [hours && hourUnit(hours), minutes % 60 && minuteUnit(minutes % 60)].filter(Boolean).join(' و');
}

/** The civil day that is [offset] days from today in the chosen city. */
export function dayFromToday(offset, now = new Date()) {
  return new Date(Date.parse(dateKey(now) + 'T12:00:00Z') + offset * 86400000).toISOString().slice(0, 10);
}

export function bearing() {
  const city = currentCity();
  return Qibla(new Coordinates(city.lat, city.lon));
}

/** Next to the Kaaba one city-wide angle is meaningless, so none is shown there. */
export function isByKaaba({ lat, lon } = currentCity()) {
  const east = (lon - 39.8262) * Math.cos(lat * Math.PI / 180);
  return Math.hypot(lat - 21.4225, east) * 111.2 < 2;
}

export function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[char]);
}

export function normalize(value) {
  return String(value).toLowerCase().normalize('NFKC')
    .replace(/[\u0610-\u061a\u0640\u064b-\u065f\u0670\u06d6-\u06ed]/g, '')
    .replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه')
    .replace(/[٠-٩۰-۹]/g, digit => String(digit.charCodeAt(0) % 16)).trim();
}

const dailyVerseList = [[94, 6], [13, 28], [2, 152], [20, 114], [39, 53], [65, 3], [2, 186]];

export function dailyVerse(date = new Date()) {
  const index = Math.floor(Date.parse(dateKey(date) + 'T12:00:00Z') / 86400000) % dailyVerseList.length;
  return dailyVerseList[index];
}

export function azkarDay() {
  const day = dateKey();
  state.azkar[day] ||= {};
  return state.azkar[day];
}

