import { prayers } from './catalog.js';
import { dateKey, localDayLabel } from './state.js';

export const logPrayers = prayers.filter(([id]) => id !== 'sunrise');
export const logPrefix = 'ihsan-prayer-log-v1/';
const sessionEntries = new Map();

export function recentDays(now = new Date()) {
  const today = Date.parse(dateKey(now) + 'T12:00:00Z');
  return Array.from({ length: 7 }, (_, index) => {
    const date = new Date(today - index * 86400000);
    return {
      id: date.toISOString().slice(0, 10),
      label: localDayLabel(date, { weekday: 'long', day: 'numeric', month: 'short' }, 'UTC'),
      short: localDayLabel(date, { day: 'numeric', month: 'short' }, 'UTC'),
    };
  });
}

export function logged(day, prayer) {
  const key = logPrefix + day + '/' + prayer;
  if (sessionEntries.has(key)) return sessionEntries.get(key);
  try { return localStorage.getItem(key) === '1'; }
  catch { return false; }
}

export function togglePrayer(day, prayer) {
  if (!logPrayers.some(([id]) => id === prayer) || !recentDays().some(entry => entry.id === day)) return null;
  const key = logPrefix + day + '/' + prayer;
  const completed = !logged(day, prayer);
  try {
    if (completed) localStorage.setItem(key, '1');
    else localStorage.removeItem(key);
    sessionEntries.delete(key);
    return { persisted: true };
  } catch {
    sessionEntries.set(key, completed);
    return { persisted: false };
  }
}
