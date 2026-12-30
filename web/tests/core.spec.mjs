import { expect, test } from '@playwright/test';

const damascus = { latitude: 33.5138, longitude: 36.2765 };
const fixedTime = new Date('2026-12-09T10:00:00Z');

async function locationDialog(page) {
  await page.goto('/#/prayer');
  await page.locator('button[data-action="city"]').first().click();
  return page.getByRole('dialog', { name: 'موقع مواقيت الصلاة' });
}

const noonLabel = page => page.locator('[data-prayer-list] .list-row')
  .filter({ hasText: 'الظهر' }).locator('bdi');

const aleppoTime = new Date('2026-12-20T06:26:00Z');
const aleppoLabels = ['٦:٠٣ ص', '٧:٣٨ ص', '١٢:٢٩ م', '٣:٠٢ م', '٥:٢٠ م', '٦:٥٠ م'];

test('city selection and GPS use regional calculations matching Android', async ({ context, page }) => {
  await page.clock.setFixedTime(aleppoTime);
  await context.grantPermissions(['geolocation']);
  await context.setGeolocation({ latitude: 36.2021, longitude: 37.1343 });
  const dialog = await locationDialog(page);
  const times = page.locator('[data-prayer-list] .list-row bdi');
  await expect(times).toHaveText(aleppoLabels);
  await dialog.getByLabel('المدينة').selectOption('idlib');
  await dialog.getByRole('button', { name: 'حفظ المدينة' }).click();
  await expect(page.locator('[data-method-note]')).toContainText('الهيئة المصرية');
  await page.getByRole('button', { name: 'إدلب، سوريا' }).click();
  await dialog.getByRole('button', { name: 'استخدم موقعي' }).click();
  await expect(dialog.getByRole('status')).toContainText('حُفظ موقعك الحالي');
  await dialog.getByRole('button', { name: 'إغلاق' }).click();
  await expect(times).toHaveText(aleppoLabels);
  await page.goto('/#/home');
  await expect(page.locator('[data-prayer-tiles] bdi')).toHaveText(['٦:٠٣', '١٢:٢٩', '٣:٠٢', '٥:٢٠', '٦:٥٠']);
});

test('changing Asr previews the difference without replacing the saved schedule', async ({ page, isMobile }) => {
  await page.clock.setFixedTime(aleppoTime);
  await page.goto('/#/prayer');
  const asr = page.locator('[data-prayer-list] .list-row').filter({ hasText: 'العصر' }).locator('bdi');
  if (isMobile) {
    await page.getByRole('button', { name: 'ضبط المواقيت' }).click();
    await expect(page.getByLabel('طريقة حساب المواقيت')).toBeFocused();
  }
  await page.getByLabel('طريقة حساب العصر').selectOption('hanafi');
  await expect(page.locator('[data-preview]')).toContainText('٣:٤١ م');
  await expect(asr).toHaveText('٣:٠٢ م');
  await page.getByRole('button', { name: 'حفظ المواقيت' }).click();
  await expect(asr).toHaveText('٣:٤١ م');
  await page.reload();
  await expect(asr).toHaveText('٣:٤١ م');
  await expect(page.locator('[data-preview]')).toBeHidden();
});

test('regional defaults change with the city and a manual method survives travel', async ({ page }) => {
  await page.clock.setFixedTime(aleppoTime);
  await page.goto('/#/prayer');
  const choose = async city => {
    await page.locator('.city-chip').click();
    await page.getByLabel('المدينة', { exact: true }).selectOption(city);
    await page.getByRole('button', { name: 'حفظ المدينة' }).click();
    await expect(page.locator('.city-chip')).toBeVisible();
  };
  const note = page.locator('[data-method-note]');
  for (const [city, method] of [['doha', 'قطر'], ['dubai', 'دبي'], ['istanbul', 'التركية'],
    ['london', 'رابطة العالم الإسلامي'], ['riyadh', 'أم القرى']]) {
    await choose(city);
    await expect(note).toContainText(method);
  }
  await page.getByLabel('طريقة حساب المواقيت').selectOption('Karachi');
  await page.getByRole('button', { name: 'حفظ المواقيت' }).click();
  await choose('aleppo');
  await expect(note).toContainText('كراتشي');
});

test('sunrise ends the active Fajr row without being an adhan', async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-20T04:37:00Z'));
  await page.goto('/#/prayer');
  await expect(page.locator('#next-prayer')).toHaveText('الظهر');
  await expect(page.locator('[data-next-time]')).toHaveText('١٢:٢٩ م');
  await expect(page.getByText('الحالية', { exact: true })).toBeVisible();
  await page.clock.setFixedTime(new Date('2026-12-20T04:38:00Z'));
  await expect(page.getByText('الحالية', { exact: true })).toHaveCount(0);
  await expect(page.locator('#next-prayer')).toHaveText('الظهر');
});

test('after Isha show tomorrow’s actual Fajr and refresh the page on city midnight', async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-20T20:59:58Z'));
  await page.goto('/#/prayer');
  await expect(page.locator('[data-next-time]')).toHaveText('غدًا ٦:٠٤ ص');
  await expect(page.locator('.is-next')).toHaveCount(0);
  await page.clock.setFixedTime(new Date('2026-12-20T21:00:01Z'));
  await expect(page.locator('[data-prayer-date]')).toHaveAttribute('data-prayer-date', '2026-12-21');
  await expect(page.locator('[data-next-time]')).toHaveText('٦:٠٤ ص');
  await expect(page.locator('[data-prayer-list] .is-next')).toContainText('الفجر');
});

test('Aleppo Umm al-Qura uses the same Ramadan Isha interval as Android', async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-03-01T10:00:00Z'));
  await page.goto('/#/prayer');
  const rows = page.locator('[data-prayer-list] .list-row');
  await expect(rows.filter({ hasText: 'المغرب' }).locator('bdi')).toHaveText('٦:٢٦ م');
  await expect(rows.filter({ hasText: 'العشاء' }).locator('bdi')).toHaveText('٨:٢٦ م');
});

test('saved Hanafi preference is preserved until the Aleppo preset is requested', async ({ page }) => {
  await page.clock.setFixedTime(aleppoTime);
  await page.addInitScript(() => {
    const key = 'ihsan-web-v1';
    if (!localStorage.getItem(key)) localStorage.setItem(key, JSON.stringify({
      city: 'gps', method: 'MuslimWorldLeague', madhab: 'hanafi',
      location: { id: 'gps', name: 'موقعي الحالي', lat: 36.2021, lon: 37.1343, zone: 'Asia/Damascus' },
    }));
  });
  await page.goto('/#/prayer');
  const times = page.locator('[data-prayer-list] .list-row bdi');
  await expect(times).toHaveText(['٦:٠٦ ص', '٧:٣٨ ص', '١٢:٣٠ م', '٣:٤١ م', '٥:٢٠ م', '٦:٤٧ م']);
  await expect(page.locator('.prayer-settings')).toContainText('العصر عند الحنفية');
  const preset = page.getByRole('button', { name: /استخدام إعدادات حلب/ });
  await preset.click();
  await expect(times).toHaveText(aleppoLabels);
  await page.reload();
  await expect(times).toHaveText(aleppoLabels);
  await expect(preset).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'موقعي الحالي' })).toBeVisible();
});

test('device fix in Damascus uses its local zone across a reload', async ({ context, page }) => {
  await context.grantPermissions(['geolocation']);
  await context.setGeolocation(damascus);
  await page.clock.setFixedTime(fixedTime);
  const dialog = await locationDialog(page);
  await dialog.getByLabel('المدينة').selectOption('damascus');
  await dialog.getByRole('button', { name: 'حفظ المدينة' }).click();
  await expect(noonLabel(page)).toHaveText('١٢:٢٨ م');
  await page.getByRole('button', { name: 'دمشق، سوريا' }).click();
  await dialog.getByRole('button', { name: 'استخدم موقعي' }).click();
  await expect(dialog.getByRole('status')).toContainText('حُفظ موقعك الحالي');
  await dialog.getByRole('button', { name: 'إغلاق' }).click();
  await expect(noonLabel(page)).toHaveText('١٢:٢٨ م');
  await page.reload();
  await expect(page.getByRole('button', { name: 'موقعي الحالي' })).toBeVisible();
  await expect(noonLabel(page)).toHaveText('١٢:٢٨ م');
});

test('a saved GPS fix is corrected even when a manual city is active', async ({ page }) => {
  await page.clock.setFixedTime(fixedTime);
  await page.addInitScript(coordinates => {
    const key = 'ihsan-web-v1';
    if (!localStorage.getItem(key)) {
      localStorage.setItem(key, JSON.stringify({
        city: 'aleppo',
        location: { id: 'gps', lat: coordinates.latitude, lon: coordinates.longitude, zone: 'UTC', name: 'موقعي الحالي' },
      }));
    }
  }, damascus);
  const dialog = await locationDialog(page);
  await dialog.getByLabel('المدينة').selectOption('gps');
  await dialog.getByRole('button', { name: 'حفظ المدينة' }).click();
  await expect(noonLabel(page)).toHaveText('١٢:٢٨ م');
  await expect.poll(() => page.evaluate(() => JSON.parse(localStorage.getItem('ihsan-web-v1')).location.zone))
    .toBe('Asia/Damascus');
});

for (const [errorCode, message] of [[1, 'إذن الموقع محظور'], [3, 'انتهت مهلة تحديد الموقع']]) {
  test(`location error ${errorCode} keeps manual city selection available`, async ({ page }) => {
    await page.addInitScript(code => {
      Object.defineProperty(navigator.geolocation, 'getCurrentPosition', {
        value: (_position, reject) => queueMicrotask(() => reject({ code })),
      });
    }, errorCode);
    const dialog = await locationDialog(page);
    await dialog.getByRole('button', { name: 'استخدم موقعي' }).click();
    await expect(dialog.getByRole('status')).toContainText(message);
    await dialog.getByLabel('المدينة').selectOption('damascus');
    await dialog.getByRole('button', { name: 'حفظ المدينة' }).click();
    await page.reload();
    await expect(page.getByRole('button', { name: 'دمشق، سوريا' })).toBeVisible();
  });
}

test('continue reading restores the saved verse and Mushaf page after closing the tab', async ({ page, context }) => {
  await page.goto('/#/quran/2/255');
  await expect(page.locator('#ayah-255.active-ayah')).toBeVisible();
  await page.close();
  const reopened = await context.newPage();
  await reopened.goto('/#/quran');
  await expect(reopened.getByText('الصفحة ٤٢، الآية ٢٥٥', { exact: true })).toBeVisible();
  await reopened.getByRole('link', { name: 'متابعة القراءة' }).click();
  await expect(reopened.locator('#ayah-255.active-ayah')).toBeInViewport();
});

test('each mosque card shows its matching photo and channel', async ({ page }) => {
  await page.goto('/#/live');
  for (const [title, image, channel] of [
    ['المسجد الحرام', 'ihsan_live_haram.jpg', 'UCos52azQNBgW63_9uDJoPDA'],
    ['المسجد النبوي', 'ihsan_live_nabawi.jpg', 'UCROKYPep-UuODNwyipe6JMw'],
  ]) {
    const card = page.locator('.stream-card').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
    const photo = card.getByRole('img');
    await expect(photo).toHaveAttribute('src', '/assets/media/' + image);
    await expect.poll(() => photo.evaluate(img => img.naturalWidth)).toBeGreaterThan(0);
    await expect(card.getByRole('link')).toHaveAttribute('href', `https://www.youtube.com/channel/${channel}/live`);
  }
});

test('settings exposes the deployed version and build', async ({ page }) => {
  await page.goto('/#/settings');
  await page.getByRole('button', { name: 'معلومات الإصدار' }).click();
  await expect(page.getByRole('dialog').getByRole('status')).toHaveText(/الإصدار \d+\.\d+\.\d+ · رقم البناء [A-Za-z0-9-]+/);
});

test('site header and browser icons use the approved Ihsan logo', async ({ page }) => {
  await page.goto('/');
  const logo = page.locator('.brand:visible img');
  const iconPath = '/assets/media/ihsan-brand.png';
  await expect(logo).toBeVisible();
  await expect(logo).toHaveAttribute('src', iconPath);
  await expect.poll(() => logo.evaluate(image => image.naturalWidth)).toBe(192);
  await expect(page.locator('link[rel="icon"]')).toHaveAttribute('href', iconPath);
  await expect(page.locator('link[rel="apple-touch-icon"]')).toHaveAttribute('href', iconPath);
});
