// One loud button per screen (DESIGN.md Buttons, FAH-1064): at most one primary button is visible at once; a dialog is
// its own screen. Counted on the heaviest pages: every signed-out state the e2e server shows (the forgotten-password one needs mail), and the dialogs of Buttons and codes on Divers.
import { expect, test, type Locator, type Page } from '@playwright/test';
import { setPreferences } from './support.ts';

// Another spec in this worker may have left German or imperial units set.
test.beforeAll(async ({ request }) => {
  await setPreferences(request, { language: null, units: null });
});

const loud = (scope: Locator | Page) => scope.locator('.btn-primary:visible');

test.describe('signed out', () => {
  test.use({ storageState: { cookies: [], origins: [] } });

  for (const route of ['/', '/signup', '/setup', '/invite/some-token', '/reset/some-token']) {
    test(`at most one primary button on #${route}`, { tag: ['@account'] }, async ({ page }) => {
      await page.goto(`/#${route}`);
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
      expect(await loud(page).count()).toBeLessThanOrEqual(1);
    });
  }
});

test('at most one primary button on the Divers page and in its code dialog states', { tag: ['@divers'] }, async ({ page }) => {
  await page.goto('/#/divers');
  await expect(page.getByRole('heading', { name: 'Divers', level: 1 })).toBeVisible();
  expect(await loud(page).count()).toBeLessThanOrEqual(1);

  await page.getByRole('button', { name: 'Add from a code' }).click();
  const scan = page.getByRole('dialog', { name: 'Add a diver from an SSI code' });
  await expect(scan).toBeVisible();
  expect(await loud(scan).count()).toBeLessThanOrEqual(1);

  await scan.getByRole('textbox', { name: 'Text of the code' }).fill('buddy;4600099;firstName:Lou;lastName:Count;email:lou@example.com');
  await scan.getByRole('button', { name: 'Read code' }).click();
  await expect(scan.getByRole('button', { name: 'Add as a new diver' })).toBeVisible();
  expect(await loud(scan).count()).toBe(1);
});

test('at most one primary button on the admin and the connections settings tabs', { tag: ['@admin', '@account'] }, async ({ page }) => {
  for (const route of ['/settings/admin', '/settings/connections']) {
    await page.goto(`/#${route}`);
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await expect(page.locator('main table, main form').first()).toBeVisible();
    expect(await loud(page).count(), route).toBeLessThanOrEqual(1);
  }
});
