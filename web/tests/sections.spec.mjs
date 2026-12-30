import { expect, test } from '@playwright/test';

const action = (page, id) => page.locator('[data-action="' + id + '"]');

test('service pins are limited, persist and open the correct section', async ({ page }) => {
  await page.goto('/#/services');
  const search = page.locator('[data-filter=services]');
  await search.fill('المسبحه');
  const pins = action(page, 'pin-service');
  await expect(pins).toHaveCount(1);
  await pins.click();
  await action(page, 'clear-filter').click();
  await expect(pins).toHaveCount(13);
  for (const id of ['live', 'calendar', 'asma', 'quran', 'settings', 'prayer']) {
    await page.locator('[data-action=pin-service][data-key=' + id + ']').click();
  }
  await expect(page.locator('[data-action=pin-service][aria-pressed=true]')).toHaveCount(6);
  await page.reload();
  await expect(page.locator('[data-action=pin-service][aria-pressed=true]')).toHaveCount(6);
  await page.goto('/#/home');
  await page.locator('.service-grid a').first().click();
  await expect(page.locator('[data-counter]')).toBeVisible();
});

test('search resolves Arabic references and library content', async ({ page }) => {
  await page.goto('/#/home');
  await action(page, 'search').click();
  const query = page.locator('#global-search');
  for (const [q, path] of [['آية الكرسي', 'azkar/'], ['الرَّحْمَن', 'asma/'], ['البخاري', 'hadith/'],
    ['ربنا', 'duas/'], ['الحمد لله رب', 'quran/1/2'], ['٢:٢٥٥', 'quran/2/255']]) {
    await query.fill(q);
    await expect(page.locator('[data-search-result][href^="#/' + path + '"]').first()).toBeVisible();
  }
  await page.locator('[data-search-result]').first().click();
  const jump = page.locator('#jump-verse');
  await expect(jump).toHaveValue('٢٥٥');
  await jump.fill('٩٩٩');
  await jump.press('Enter');
  await expect(jump).toHaveJSProperty('validationMessage', 'أدخل رقم آية بين ١ و٢٨٦');
  await jump.fill('١٢');
  await jump.press('Enter');
  await expect(page).toHaveURL(/quran\/2\/12$/);
});

test('bookmarks link to exact adhkar, names and channels and counting is reversible', async ({ page }) => {
  await page.goto('/#/azkar/' + encodeURIComponent('أذكار الصباح'));
  const row = page.locator('#zikr-daily-2');
  await row.locator('[data-action=azkar-count]').click();
  await expect(row).toBeHidden();
  await page.locator('.azkar-card.is-current [data-action=azkar-undo]').click();
  await expect(row).toBeVisible();
  await expect(row.locator('[data-action=azkar-count]')).toBeEnabled();
  await page.goto('/#/home');
  await expect(page.locator('[data-daily=azkar]')).toContainText('٠ من');
  for (const section of ['azkar', 'asma', 'live']) {
    await page.goto('/#/' + section);
    const bookmark = page.locator('main [data-action=bookmark]:visible').first();
    await bookmark.click();
    await expect(bookmark).toHaveAttribute('aria-pressed', 'true');
  }
  await page.goto('/#/favorites');
  await expect(page.locator('#filtered a')).toHaveCount(3);
  await page.locator('[data-filter=favorites]').fill('الكرسي');
  await page.locator('#filtered a').click();
  await expect(page.locator('#zikr-daily-2.selected-card')).toBeVisible();
  await page.goBack();
  await expect(page.locator('[data-filter=favorites]')).toHaveValue('الكرسي');
});

test('tasbih counts survive switches and reset is scoped', async ({ page }) => {
  await page.goto('/#/tasbih');
  const press = id => page.locator('[data-action=phrase][data-key=' + id + ']').click();
  await action(page, 'goal').click();
  await page.locator('#goal-field').fill('٣٣');
  await page.locator('#goal-field').press('Enter');
  await expect(page.locator('dialog')).not.toBeVisible();
  await action(page, 'count').click();
  await press('hamd');
  await action(page, 'count').click();
  await action(page, 'count').click();
  await page.reload();
  await press('subhan');
  await expect(page.locator('[data-counter]')).toHaveText('١');
  await action(page, 'reset-count').click();
  await action(page, 'confirm-reset').click();
  await expect(page.locator('[data-counter]')).toHaveText('٠');
  await press('hamd');
  await expect(page.locator('[data-counter]')).toHaveText('٢');
});

test('editing an initiative keeps completion and safely renders text', async ({ page }) => {
  await page.goto('/#/community');
  await action(page, 'new-initiative').click();
  await page.locator('#initiative-title').fill('مبادرة');
  await page.locator('dialog [type=submit]').click();
  await action(page, 'initiative-done').click();
  await action(page, 'edit-initiative').click();
  await page.locator('#initiative-title').fill('<b>تحديث</b>');
  await page.locator('dialog [type=submit]').click();
  await page.reload();
  await expect(page.locator('.initiative-row strong')).toHaveText('<b>تحديث</b>');
  await expect(action(page, 'initiative-done')).toHaveAttribute('aria-pressed', 'true');
});

test('calendar uses Aleppo local date and compass can be stopped', async ({ page }) => {
  await page.goto('/#/calendar/2026/12');
  await page.locator('[data-date="2026-12-20"]').click();
  await expect(page.locator('dialog .list-row')).toHaveCount(6);
  await expect(page.locator('dialog')).toContainText('حلب');
  await expect(page.locator('dialog .list-row').nth(3)).toContainText('٣:٠٢');
  await action(page, 'close').click();
  await page.goto('/#/qibla');
  const compass = action(page, 'compass');
  await compass.click();
  await expect(compass).toHaveAttribute('aria-pressed', 'true');
  await compass.click();
  await expect(compass).toHaveAttribute('aria-pressed', 'false');
});

test('all sections fit narrow windows and retain reading preferences', async ({ page }) => {
  const errors = [];
  page.on('pageerror', e => errors.push(e.message));
  await page.setViewportSize({ width: 320, height: 750 });
  await page.goto('/#/settings');
  await page.locator('[data-action=set-scale][data-value="125"]').click();
  await page.locator('[data-action=set-theme][data-value=dark]').click();
  await page.reload();
  await expect(page.locator('html')).toHaveCSS('font-size', '20px');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  const overflow = [];
  for (const id of ['services', 'home', 'prayer', 'quran', 'quran/1', 'calendar', 'tasbih', 'azkar', 'hadith',
    'duas', 'asma', 'community', 'qibla', 'live', 'favorites', 'settings']) {
    await page.goto('/#/' + id);
    await page.locator('main h1').first().waitFor();
    await page.evaluate(() => document.fonts.ready);
    await expect(page.locator('main')).not.toContainText('تعذّر فتح القسم');
    const width = await page.evaluate(() => document.documentElement.scrollWidth);
    if (width > 320) overflow.push([id, width]);
  }
  expect(overflow).toEqual([]);
  expect(errors).toEqual([]);
});

test('a prayer is logged from home, can be undone, and past days can be filled in', async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-20T06:26:00Z'));
  await page.goto('/#/home');
  const fajr = page.locator('[data-day-ticks] button').first();
  await page.locator('[data-quick-log] button').click();
  await expect(fajr).toHaveAttribute('aria-pressed', 'true');
  await page.locator('#toast button').click();
  await expect(fajr).toHaveAttribute('aria-pressed', 'false');
  await page.goto('/#/prayer');
  const ticks = page.locator('.prayer-day .log-tick');
  await expect(page.locator('.prayer-day .log-tick:enabled')).toHaveCount(1);
  await page.locator('[data-action=prayer-day][data-step="-1"]').click();
  await expect(page.locator('.day-switch strong')).toContainText('أمس');
  await ticks.first().click();
  await page.goto('/#/prayer/log');
  await expect(page.locator('.log-table [aria-pressed=true]')).toHaveCount(1);
});

test('qibla dial turns with the phone and corrects for magnetic declination', async ({ page }) => {
  await page.goto('/#/qibla');
  await page.evaluate(() => { DeviceOrientationEvent.requestPermission = async () => 'granted'; });
  await expect(page.locator('[data-qibla-say]')).toContainText('١٧٠°');
  await action(page, 'compass').click();
  await expect(action(page, 'compass')).toHaveAttribute('aria-pressed', 'true');
  const declination = await page.evaluate(async () => {
    const { declination } = await import('/declination.js');
    // Published WMM2020 test values, at sea level on 2020-01-01.
    const known = [[80, 0], [0, 120], [-80, 240]].map(([lat, lon]) => declination(lat, lon, Date.UTC(2020, 0, 1)));
    const aleppo = declination(36.2021, 37.1343);
    for (let i = 0; i < 60; i += 1) {
      const event = new Event('deviceorientationabsolute');
      Object.assign(event, { absolute: true, alpha: 270 + aleppo, beta: 0, gamma: 0 });
      dispatchEvent(event);
    }
    return known;
  });
  [-1.28, 0.16, 69.36].forEach((value, index) => expect(declination[index]).toBeCloseTo(value, 1));
  await expect(page.locator('[data-qibla-say]')).toContainText('استدر يمينًا ٨٠°');
  const turn = await page.locator('[data-dial]').evaluate(dial => parseFloat(dial.style.getPropertyValue('--turn')));
  expect(turn).toBeCloseTo(-90, 1);
  await action(page, 'compass').click();
  await expect(page.locator('[data-qibla-say]')).toContainText('القبلة على ١٧٠°');
});

test('navigation shows the same five tabs as the app', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/#/tasbih');
  const tabs = page.locator('nav:visible a');
  await expect(tabs).toHaveText(['الرئيسية', 'القرآن', 'الصلاة', 'الأذكار', 'حسابي']);
  await expect(page.locator('nav:visible [aria-current]')).toHaveText('الأذكار');
});
