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
  ['settings', 'الإعدادات', 'settings'],
];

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
};

export const cityList = [
  ['aleppo', 'حلب، سوريا', 36.2021, 37.1343, 'Asia/Damascus'],
  ['damascus', 'دمشق، سوريا', 33.5138, 36.2765, 'Asia/Damascus'],
  ['homs', 'حمص، سوريا', 34.7324, 36.7137, 'Asia/Damascus'],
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
  MuslimWorldLeague: 'رابطة العالم الإسلامي',
  Egyptian: 'الهيئة المصرية العامة للمساحة',
  UmmAlQura: 'جامعة أم القرى',
  Turkey: 'رئاسة الشؤون الدينية التركية',
  NorthAmerica: 'الجمعية الإسلامية لأمريكا الشمالية',
  Karachi: 'جامعة العلوم الإسلامية، كراتشي',
  Dubai: 'دبي',
};

export const prayers = [
  ['fajr', 'الفجر', 'sunrise'], ['sunrise', 'الشروق', 'sunrise'],
  ['dhuhr', 'الظهر', 'sun'], ['asr', 'العصر', 'cloudSun'],
  ['maghrib', 'المغرب', 'sunset'], ['isha', 'العشاء', 'moon'],
];

export const dailyItems = [
  ['azkar', 'أذكار الصباح', 'أذكار الصباح', 'sunrise', 'warm'],
  ['tasbih', 'ورد التسبيح', '', 'beads', 'mint'],
  ['daily-ayah', 'آية اليوم', '', 'book', 'cream'],
];

export const phrases = [
  ['subhan', 'سبحان الله', 'سُبْحَانَ اللَّهِ'],
  ['hamd', 'الحمد لله', 'الْحَمْدُ لِلَّهِ'],
  ['akbar', 'الله أكبر', 'اللَّهُ أَكْبَرُ'],
  ['istighfar', 'أستغفر الله', 'أَسْتَغْفِرُ اللَّهَ'],
  ['tahlil', 'لا إله إلا الله', 'لَا إِلَٰهَ إِلَّا اللَّهُ'],
];

const paths = {
  home: '<path d="M3 10.5 12 3l9 7.5V21h-6v-6H9v6H3z"/>',
  book: '<path d="M12 6c-2-2-7-3-10-1v15c3-2 8-1 10 1 2-2 7-3 10-1V5c-3-2-8-1-10 1Zm0 0v15M5.5 9c1.2-.2 2.4 0 3.5.5m-3.5 3c1.2-.2 2.4 0 3.5.5m6-3.5c1.1-.5 2.3-.7 3.5-.5m-3.5 4c1.1-.5 2.3-.7 3.5-.5"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  spark: '<path d="M12 3c.6 5.2 3.8 8.4 9 9-5.2.6-8.4 3.8-9 9-.6-5.2-3.8-8.4-9-9 5.2-.6 8.4-3.8 9-9Zm6 1v4m-2-2h4M5 16v4m-2-2h4"/>',
  beads: '<circle cx="12" cy="4" r="1.7"/><circle cx="6.4" cy="6.5" r="1.7"/><circle cx="17.6" cy="6.5" r="1.7"/><circle cx="4.5" cy="12" r="1.7"/><circle cx="19.5" cy="12" r="1.7"/><circle cx="7.3" cy="16.8" r="1.7"/><circle cx="16.7" cy="16.8" r="1.7"/><path d="M9 17.5 12 19l3-1.5M12 19v3"/>',
  compass: '<circle cx="12" cy="12" r="9"/><path d="m15.5 8.5-2 5-5 2 2-5z"/>',
  scroll: '<path d="M7 4h12v12a4 4 0 0 1-4 4H5a3 3 0 0 1-3-3v-1h12v1a3 3 0 0 0 3 3M7 16V4a2 2 0 1 0-4 0v2h4m3 2h6m-6 4h6"/>',
  hands: '<path d="M2 13h4l3 3h5a2 2 0 0 1 0 4H9l-4-2H2zm14 4 4-3a2 2 0 0 1 2 3l-6 4-7 1m2-16c0-4 5-4 6-1 1-3 6-3 6 1 0 2-3 5-6 7-3-2-6-5-6-7Z"/>',
  flower: '<path d="M12 3 15 6l4-1-1 4 3 3-3 3 1 4-4-1-3 3-3-3-4 1 1-4-3-3 3-3-1-4 4 1z"/><circle cx="12" cy="12" r="3"/>',
  calendar: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M7 3v4m10-4v4M3 10h18m-13 4h2m4 0h2m-8 3h2"/>',
  video: '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m10 9 5 3-5 3z"/>',
  heart: '<path d="M20.4 5.6a5 5 0 0 0-7.1 0L12 7l-1.3-1.4a5 5 0 0 0-7.1 7.1L12 21l8.4-8.3a5 5 0 0 0 0-7.1Z"/>',
  bookmark: '<path d="M6 4h12v17l-6-4-6 4z"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  settings: '<path d="M4 6h16M4 12h16M4 18h16M8 4v4m8 2v4m-6 2v4"/>',
  search: '<circle cx="10.8" cy="10.8" r="6.3"/><path d="m16 16 4 4"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M2 12h2m16 0h2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4m0-14.2-1.4 1.4M6.3 17.7l-1.4 1.4"/>',
  moon: '<path d="M20.9 14.2A9 9 0 0 1 9.8 3.1a9 9 0 1 0 11.1 11.1Z"/>',
  sunrise: '<path d="M3 18h18M5 22h14M7 15a5 5 0 1 1 10 0M12 2v4m-2-2 2-2 2 2M3 9l2 2m14 0 2-2"/>',
  sunset: '<path d="M3 18h18M5 22h14M7 15a5 5 0 1 1 10 0M12 2v4m-2-2 2 2 2-2M3 9l2 2m14 0 2-2"/>',
  cloudSun: '<path d="M10 4v2m-5 0 1.5 1.5M3 11h2m8-3a4 4 0 0 0-6.5 4M8 20h10.5a3.5 3.5 0 1 0-.8-6.9A5 5 0 0 0 8 15a2.5 2.5 0 0 0 0 5Z"/>',
  pin: '<path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/>',
  arrow: '<path d="M20 12H4m6-6-6 6 6 6"/>',
  chevron: '<path d="m14 6-6 6 6 6"/>',
  next: '<path d="m10 6 6 6-6 6"/>',
  down: '<path d="m6 9 6 6 6-6"/>',
  close: '<path d="m6 6 12 12M18 6 6 18"/>',
  user: '<circle cx="12" cy="8" r="3.5"/><path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2"/>',
  check: '<path d="m5 12 4 4L19 6"/>',
  reset: '<path d="M3 11a9 9 0 1 1 2 7M3 5v6h6"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  minus: '<path d="M5 12h14"/>',
  locate: '<circle cx="12" cy="12" r="7"/><circle cx="12" cy="12" r="2"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3"/>',
  external: '<path d="M14 4h6v6m0-6-9 9m7 0v6H5V6h6"/>',
  mosque: '<path d="M2 21h20m-17 0v-8h14v8M7 13c0-4 5-6 5-8 0 2 5 4 5 8m-7 8v-3a2 2 0 0 1 4 0v3M3 17V8m18 9V8m-9-3V2"/>',
  trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14M10 11v6m4-6v6"/>',
  share: '<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="m8.6 10.5 6.8-4m-6.8 7 6.8 4"/>',
  copy: '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/>',
};

export function icon(name, className = '') {
  return `<svg class="icon ${className}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] || paths.grid}</svg>`;
}
