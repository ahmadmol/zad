import { CalculationMethod, Coordinates, Madhab, PolarCircleResolution, PrayerTimes, Qibla } from './assets/vendor/adhan.mjs';
import { cityList, methods, prayers, phrases } from './catalog.js';

const key = 'ihsan-web-v1';
let cachePrayer;
const resources = new Map();
const stored = (() => {
  try { return JSON.parse(localStorage.getItem(key) || '{}') || {}; }
  catch { return {}; }
})();

export const state = {
  theme: 'light', name: '', city: 'aleppo', location: null,
  method: 'MuslimWorldLeague', madhab: 'shafi', font: 2,
  reading: null, favorites: {}, tasbih: { phrase: phrases[0][0], goal: 33, count: 0 },
  azkar: {}, journal: {}, ...stored,
};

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

export function currentCity() {
  if (state.city === 'gps' && state.location) return state.location;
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
  return new Intl.DateTimeFormat('ar', { timeZone: zone, ...options }).format(date);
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

export function schedule(now = new Date()) {
  const city = currentCity();
  const day = dateKey(now, city.zone);
  const signature = [day, city.id, city.lat, city.lon, state.method, state.madhab].join('|');
  if (cachePrayer?.signature !== signature) {
    const date = civilDate(day);
    const params = CalculationMethod[Object.hasOwn(methods, state.method) ? state.method : 'MuslimWorldLeague']();
    params.madhab = state.madhab === 'hanafi' ? Madhab.Hanafi : Madhab.Shafi;
    params.polarCircleResolution = PolarCircleResolution.AqrabBalad;
    const coordinates = new Coordinates(city.lat, city.lon);
    const prayerTimes = new PrayerTimes(coordinates, date, params);
    const entries = prayers.map(([id, name, icon]) => ({ id, name, icon, time: prayerTimes[id] }));
    date.setDate(date.getDate() + 1);
    const tomorrow = new PrayerTimes(coordinates, date, params);
    cachePrayer = { signature, entries, tomorrow: { ...entries[0], time: tomorrow.fajr } };
  }
  const { entries, tomorrow } = cachePrayer;
  const next = entries.find(entry => entry.id !== 'sunrise' && entry.time > now) || tomorrow;
  return { entries, next, nextDay: next === tomorrow, city };
}

export function timeLabel(time, city = currentCity()) {
  if (!Number.isFinite(time?.getTime())) return '—';
  return localDayLabel(time, { hour: 'numeric', minute: '2-digit', hour12: true }, city.zone);
}

export function countdown(time, now = new Date()) {
  if (!Number.isFinite(time?.getTime())) return '—';
  const seconds = Math.max(0, Math.ceil((time - now) / 1000));
  return [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
    .map(unit => String(unit).padStart(2, '0')).join(':');
}

export function bearing() {
  const city = currentCity();
  return Qibla(new Coordinates(city.lat, city.lon));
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

