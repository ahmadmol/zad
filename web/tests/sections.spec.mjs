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
  await expect(jump).toHaveValue('255');
  await jump.fill('٩٩٩');
  await jump.press('Enter');
  await expect(jump).toHaveJSProperty('validationMessage', 'أدخل رقم آية بين ١ و٢٨٦');
  await jump.fill('١٢');
  await jump.press('Enter');
  await expect(page).toHaveURL(/quran\/2\/12$/);
});

test('bookmarks link to exact adhkar, names and channels and counting is reversible', async ({ page }) => {
  await page.goto('/#/azkar');
  const row = page.locator('#zikr-daily-2');
  await row.locator('[data-action=azkar-count]').click();
  await expect(row.locator('[data-action=azkar-count]')).toBeDisabled();
  await row.locator('[data-action=azkar-undo]').click();
  await expect(row.locator('[data-action=azkar-count]')).toBeEnabled();
  await page.goto('/#/home');
  await expect(page.locator('[data-daily=azkar]')).toContainText('٠ من');
  for (const section of ['azkar', 'asma', 'live']) {
    await page.goto('/#/' + section);
    await page.locator('main [data-action=bookmark]').first().click();
    await expect(page.locator('main [data-action=bookmark]').first()).toHaveAttribute('aria-pressed', 'true');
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
  await expect(page.locator('dialog .list-row').nth(3)).toContainText('3:02');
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
  await page.selectOption('#scale-field', '125');
  await page.selectOption('#theme-field', 'dark');
  await page.locator('main form [type=submit]').click();
  await page.reload();
  await expect(page.locator('html')).toHaveCSS('font-size', '20px');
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
