export const tabs = [
  ['home', 'الرئيسية', 'home'],
  ['quran', 'القرآن الكريم', 'book'],
  ['prayer', 'مواقيت الصلاة', 'clock'],
  ['azkar', 'الأذكار', 'spark'],
  ['tasbih', 'التسبيح', 'beads'],
  ['qibla', 'اتجاه القبلة', 'compass'],
  ['hadith', 'الأحاديث', 'scroll'],
  ['duas', 'الأدعية', 'hands'],
  ['asma', 'أسماء الله الحسنى', 'flower'],
  ['calendar', 'التقويم الهجري', 'calendar'],
  ['live', 'بث الحرمين', 'video'],
  ['community', 'مجتمع إحسان', 'heart'],
  ['favorites', 'المحفوظات', 'bookmark'],
  ['services', 'كل الخدمات', 'grid'],
  ['settings', 'حسابي', 'user'],
];

/** The same five destinations as the app, with the sections that open from each one. */
export const mainTabs = [
  ['home', 'الرئيسية', 'home'],
  ['quran', 'القرآن', 'book'],
  ['prayer', 'الصلاة', 'clock'],
  ['azkar', 'الأذكار', 'beads'],
  ['settings', 'حسابي', 'user'],
];
export const parentTab = {
  tasbih: 'azkar', qibla: 'prayer', calendar: 'prayer', services: 'home', hadith: 'services', duas: 'services',
  asma: 'services', live: 'services', favorites: 'settings', community: 'settings',
};

export const descriptions = {
  quran: 'فهرس السور وموضع القراءة',
  prayer: 'جدول الصلاة والعد التنازلي',
  azkar: 'أذكار الصباح والمساء والنوم',
  tasbih: 'عدّاد للتسبيح والذكر',
  qibla: 'اتجاه الكعبة من موقعك',
  hadith: 'الموسوعة الحديثية وشروحها',
  duas: 'أدعية من القرآن والسنة',
  asma: 'تعرّف على الأسماء ومعانيها',
  calendar: 'الهجري والميلادي في تقويم واحد',
  live: 'البث الرسمي للمسجدين',
  community: 'دفتر مبادراتك للخير',
  favorites: 'الآيات والأحاديث التي حفظتها',
  settings: 'الاسم والموقع والمظهر وحجم النص',
};

export const cityList = [
  ['aleppo', 'حلب، سوريا', 36.2021, 37.1343, 'Asia/Damascus'],
  ['damascus', 'دمشق، سوريا', 33.5138, 36.2765, 'Asia/Damascus'],
  ['homs', 'حمص، سوريا', 34.7324, 36.7137, 'Asia/Damascus'],
  ['hama', 'حماة، سوريا', 35.1318, 36.7578, 'Asia/Damascus'],
  ['tartus', 'طرطوس، سوريا', 34.889, 35.8866, 'Asia/Damascus'],
  ['daraa', 'درعا، سوريا', 32.6208, 36.103, 'Asia/Damascus'],
  ['deir-ez-zor', 'دير الزور، سوريا', 35.3359, 40.1408, 'Asia/Damascus'],
  ['raqqa', 'الرقة، سوريا', 35.9528, 39.0079, 'Asia/Damascus'],
  ['idlib', 'إدلب، سوريا', 35.9306, 36.6339, 'Asia/Damascus'],
  ['latakia', 'اللاذقية، سوريا', 35.5317, 35.7908, 'Asia/Damascus'],
  ['makkah', 'مكة المكرمة، السعودية', 21.4225, 39.8262, 'Asia/Riyadh'],
  ['madinah', 'المدينة المنورة، السعودية', 24.4672, 39.6111, 'Asia/Riyadh'],
  ['riyadh', 'الرياض، السعودية', 24.7136, 46.6753, 'Asia/Riyadh'],
  ['amman', 'عمّان، الأردن', 31.9566, 35.9457, 'Asia/Amman'],
  ['beirut', 'بيروت، لبنان', 33.8938, 35.5018, 'Asia/Beirut'],
  ['cairo', 'القاهرة، مصر', 30.0444, 31.2357, 'Africa/Cairo'],
  ['baghdad', 'بغداد، العراق', 33.3152, 44.3661, 'Asia/Baghdad'],
  ['dubai', 'دبي، الإمارات', 25.2048, 55.2708, 'Asia/Dubai'],
  ['doha', 'الدوحة، قطر', 25.2854, 51.531, 'Asia/Qatar'],
  ['istanbul', 'إسطنبول، تركيا', 41.0082, 28.9784, 'Europe/Istanbul'],
  ['casablanca', 'الدار البيضاء، المغرب', 33.5731, -7.5898, 'Africa/Casablanca'],
  ['berlin', 'برلين، ألمانيا', 52.52, 13.405, 'Europe/Berlin'],
  ['london', 'لندن، المملكة المتحدة', 51.5072, -0.1276, 'Europe/London'],
].map(([id, name, lat, lon, zone]) => ({ id, name, lat, lon, zone }));

export const methods = {
  Auto: 'تلقائي حسب المدينة',
  MuslimWorldLeague: 'رابطة العالم الإسلامي',
  Egyptian: 'الهيئة المصرية العامة للمساحة',
  UmmAlQura: 'جامعة أم القرى',
  Turkey: 'رئاسة الشؤون الدينية التركية',
  NorthAmerica: 'الجمعية الإسلامية لأمريكا الشمالية',
  Karachi: 'جامعة العلوم الإسلامية، كراتشي',
  Dubai: 'دبي',
  Kuwait: 'الكويت',
  Qatar: 'قطر',
  Singapore: 'سنغافورة',
};

export const prayers = [
  ['fajr', 'الفجر', 'sunrise'], ['sunrise', 'الشروق', 'sunrise'],
  ['dhuhr', 'الظهر', 'sun'], ['asr', 'العصر', 'cloudSun'],
  ['maghrib', 'المغرب', 'sunset'], ['isha', 'العشاء', 'moon'],
];

export const phrases = [
  ['subhan', 'سبحان الله', 'سُبْحَانَ اللَّهِ'],
  ['hamd', 'الحمد لله', 'الْحَمْدُ لِلَّهِ'],
  ['akbar', 'الله أكبر', 'اللَّهُ أَكْبَرُ'],
  ['istighfar', 'أستغفر الله', 'أَسْتَغْفِرُ اللَّهَ'],
  ['tahlil', 'لا إله إلا الله', 'لَا إِلَٰهَ إِلَّا اللَّهُ'],
];

const paths = {
  home: '<path d="M3 10.5 12 3l9 7.5M5 9.5V20h5v-6h4v6h5V9.5"/>',
  book: '<path d="M12 6.5C10.5 5 8 4.5 4 4.5v13c4 0 6.5.5 8 2 1.5-1.5 4-2 8-2v-13c-4 0-6.5.5-8 2ZM12 6.5v13"/>',
  clock: '<path d="M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M12 7v5l3 2"/>',
  spark: '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8ZM19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8Z"/>',
  beads: '<path d="M10.7 4a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M14.9 5.8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M16.7 10a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M14.9 14.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M6.5 14.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M4.7 10a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M6.5 5.8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0M12 15.5v5.5M10.3 21h3.4"/>',
  compass: '<path d="M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18ZM15.8 8.2l-2.1 5.5l-5.5 2.1l2.1-5.5Z"/>',
  scroll: '<path d="M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2ZM8 8h8M8 12h8M8 16h5"/>',
  hands: '<path d="M12 11s-3.5-2-3.5-4.4A2 2 0 0 1 12 5.4a2 2 0 0 1 3.5 1.2C15.5 9 12 11 12 11ZM2.5 14.5h3l3.2 2h4.3a1.5 1.5 0 0 1 0 3H9.5M13.2 19.3l5.1-2.4a1.5 1.5 0 0 1 1.5 2.6l-6 3.5H5.5l-3-1.5"/>',
  flower: '<path d="M12 3 15 6l4-1-1 4 3 3-3 3 1 4-4-1-3 3-3-3-4 1 1-4-3-3 3-3-1-4 4 1z"/><circle cx="12" cy="12" r="3"/>',
  calendar: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M7 3v4m10-4v4M3 10h18m-13 4h2m4 0h2m-8 3h2"/>',
  video: '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m10 9 5 3-5 3z"/>',
  heart: '<path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10Z"/>',
  bookmark: '<path d="M6 3h12v18l-6-4-6 4Z"/>',
  grid: '<path d="M4 4h7v7H4ZM13 4h7v7h-7ZM4 13h7v7H4ZM13 13h7v7h-7Z"/>',
  settings: '<path d="M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6ZM19.4 13.5a7.6 7.6 0 0 0 0-3l2-1.6l-2-3.4l-2.4 1a7.6 7.6 0 0 0-2.6-1.5L14 2.5h-4l-.4 2.5a7.6 7.6 0 0 0-2.6 1.5l-2.4-1l-2 3.4l2 1.6a7.6 7.6 0 0 0 0 3l-2 1.6l2 3.4l2.4-1a7.6 7.6 0 0 0 2.6 1.5l.4 2.5h4l.4-2.5a7.6 7.6 0 0 0 2.6-1.5l2.4 1l2-3.4Z"/>',
  search: '<path d="M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M20 20l-3.5-3.5"/>',
  sun: '<path d="M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
  moon: '<path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5Z"/>',
  sunrise: '<path d="M17 18a5 5 0 0 0-10 0M12 2v7M4.2 10.2l1.4 1.4M1 18h2M21 18h2M18.4 11.6l1.4-1.4M23 22H1M8 6l4-4 4 4"/>',
  sunset: '<path d="M17 18a5 5 0 0 0-10 0M12 9V2M4.2 10.2l1.4 1.4M1 18h2M21 18h2M18.4 11.6l1.4-1.4M23 22H1M16 5l-4 4-4-4"/>',
  cloudSun: '<path d="M10 4v2m-5 0 1.5 1.5M3 11h2m8-3a4 4 0 0 0-6.5 4M8 20h10.5a3.5 3.5 0 1 0-.8-6.9A5 5 0 0 0 8 15a2.5 2.5 0 0 0 0 5Z"/>',
  pin: '<path d="M12 21s7-5.6 7-11.5a7 7 0 0 0-14 0C5 15.4 12 21 12 21ZM12 7a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5Z"/>',
  chevron: '<path d="M15 6l-6 6 6 6"/>',
  next: '<path d="M9 6l6 6-6 6"/>',
  down: '<path d="m6 9 6 6 6-6"/>',
  close: '<path d="M6 6l12 12M18 6 6 18"/>',
  user: '<path d="M8 8a4 4 0 1 0 8 0a4 4 0 1 0-8 0M4 21c0-4 3.6-7 8-7s8 3 8 7"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  reset: '<path d="M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  star: '<path d="M12 2.5l2.6 6.3 6.9.6-5.2 4.5 1.6 6.7L12 17l-5.9 3.6 1.6-6.7-5.2-4.5 6.9-.6Z"/>',
  edit: '<path d="M4 20h4L19 9l-4-4L4 16v4ZM13.5 6.5l4 4"/>',
  minus: '<path d="M5 12h14"/>',
  locate: '<circle cx="12" cy="12" r="7"/><circle cx="12" cy="12" r="2"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3"/>',
  external: '<path d="M14 4h6v6m0-6-9 9m7 0v6H5V6h6"/>',
  mosque: '<path d="M2 21h20m-17 0v-8h14v8M7 13c0-4 5-6 5-8 0 2 5 4 5 8m-7 8v-3a2 2 0 0 1 4 0v3M3 17V8m18 9V8m-9-3V2"/>',
  trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14M10 11v6m4-6v6"/>',
  share: '<path d="M15 5a3 3 0 1 0 6 0a3 3 0 1 0-6 0M3 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0M15 19a3 3 0 1 0 6 0a3 3 0 1 0-6 0M8.6 13.5l6.8 4M15.4 6.5l-6.8 4"/>',
  copy: '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/>',
  back: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  undo: '<path d="M9 14l-5-5l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11"/>',
  list: '<path d="M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01"/>',
  card: '<path d="M3 6h18v12H3ZM3 10h18M7 15h3"/>',
  lock: '<path d="M5 11h14v10H5ZM8 11V7a4 4 0 0 1 8 0v4"/>',
  shield: '<path d="M12 3 4 6v6c0 5 3.4 8 8 9 4.6-1 8-4 8-9V6Z"/>',
  info: '<path d="M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M12 11v5.5M12 7.5v.01"/>',
  textsize: '<path d="M3 7V5h11v2M8.5 5v14M6.5 19h4M14 12v-1.5h7V12M17.5 10.5V19M16 19h3"/>',
};

export function icon(name, className = '') {
  return `<svg class="icon ${className}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] || paths.grid}</svg>`;
}
