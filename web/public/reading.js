import { arNum, state } from './state.js';

const storageKey = 'ihsan-reading-v1';
const readingGap = 12;
const scrollRoundingTolerance = 1;
const readingScrollKeys = new Set(['ArrowUp', 'ArrowDown', 'PageUp', 'PageDown', 'Home', 'End', ' ']);
let unsaved;

export function readReading() {
  if (unsaved) return unsaved;
  try {
    return JSON.parse(localStorage.getItem(storageKey)) || state.reading;
  } catch {
    return state.reading;
  }
}

export function readHistoryPosition() {
  const position = history.state?.ihsanReading;
  return position?.hash === location.hash ? position : null;
}

function storeReading(position) {
  try {
    localStorage.setItem(storageKey, JSON.stringify(position));
    unsaved = null;
    return true;
  } catch {
    unsaved = position;
    return false;
  }
}

export function pageForVerse(starts, surah, ayah) {
  let first = 0;
  let end = starts.length;
  while (first < end) {
    const middle = (first + end) >>> 1;
    const [chapter, verse] = starts[middle];
    if (chapter < surah || (chapter === surah && verse <= ayah)) first = middle + 1;
    else end = middle;
  }
  return first || 1;
}

export function positionLabel(ayah, page) {
  return `${page ? 'الصفحة ' + arNum(page) + ' · ' : ''}الآية ${arNum(ayah)}`;
}

export function trackReading(reader, chapter, starts, initial) {
  const toolbar = reader.querySelector('.reader-tools');
  const status = reader.querySelector('[data-reading-position]');
  const verses = Array.from(reader.querySelectorAll('.ayah-row'));
  let lastY;
  let lastPosition;
  let saved;
  let timer;
  let awaitingFonts = initial.scrollToVerse;
  let routeHash = location.hash;

  function commit(ayah, offset) {
    if (lastPosition?.ayah !== ayah || lastPosition.offset !== offset) {
      const page = pageForVerse(starts, chapter.id, ayah);
      lastPosition = { id: chapter.id, name: chapter.name, ayah, page, offset };
      saved = storeReading(lastPosition);
      status.textContent = positionLabel(ayah, page);
    }
    if (location.hash === routeHash) {
      try {
        history.replaceState({ ...history.state, ihsanReading: { hash: routeHash, ayah, offset } }, '');
      } catch {}
    }
    return saved;
  }

  function align(ayah, offset) {
    const verse = verses[ayah - 1].getBoundingClientRect();
    window.scrollTo({ top: window.scrollY + verse.top + verse.height * offset - toolbar.getBoundingClientRect().height - readingGap,
      behavior: 'instant' });
    lastY = window.scrollY;
  }

  function flush() {
    clearTimeout(timer);
    // A font swap can move the viewport through scroll anchoring. Preserve the
    // requested verse until it has been aligned using the final font metrics.
    if (awaitingFonts) return;
    const y = window.scrollY;
    if (y === lastY) return;
    lastY = y;
    const line = Math.max(readingGap, toolbar.getBoundingClientRect().bottom + readingGap);
    let first = 0;
    let last = verses.length - 1;
    if (y > 0 && y + window.innerHeight >= document.documentElement.scrollHeight - 2) {
      commit(verses.length, 0);
      return;
    }
    while (first < last) {
      const middle = (first + last) >>> 1;
      if (verses[middle].getBoundingClientRect().bottom <= line + scrollRoundingTolerance) first = middle + 1;
      else last = middle;
    }
    const verse = verses[first].getBoundingClientRect();
    const offset = Math.max(0, Math.min(.99, (line - verse.top) / Math.max(verse.height, 1)));
    commit(first + 1, Math.round(offset * 500) / 500);
  }

  function onScroll() {
    if (window.scrollY === lastY) return;
    clearTimeout(timer);
    timer = setTimeout(flush, 120);
  }

  function startUserScroll() { awaitingFonts = false; }
  function onKeyDown(event) {
    if (readingScrollKeys.has(event.key)) startUserScroll();
  }
  function stopWaitingForFonts() {
    awaitingFonts = false;
    window.removeEventListener('wheel', startUserScroll);
    window.removeEventListener('touchmove', startUserScroll);
    window.removeEventListener('keydown', onKeyDown);
  }

  const offset = Number.isFinite(initial.offset) ? Math.max(0, Math.min(.99, initial.offset)) : 0;
  if (initial.scrollToVerse) align(initial.ayah, offset);
  else lastY = window.scrollY;
  commit(initial.ayah, offset);
  window.addEventListener('scroll', onScroll, { passive: true });
  if (initial.scrollToVerse) {
    window.addEventListener('wheel', startUserScroll, { passive: true });
    window.addEventListener('touchmove', startUserScroll, { passive: true });
    window.addEventListener('keydown', onKeyDown);
    document.fonts.ready.then(() => {
      if (awaitingFonts) align(initial.ayah, offset);
      stopWaitingForFonts();
    });
  }
  return {
    flush,
    choose(ayah) {
      clearTimeout(timer);
      stopWaitingForFonts();
      lastY = window.scrollY;
      routeHash = location.hash;
      return commit(ayah, 0);
    },
    stop() {
      flush();
      stopWaitingForFonts();
      window.removeEventListener('scroll', onScroll);
    },
  };
}
