import { expect, test } from '@playwright/test';

test('real login and search work against the seeded Compose services', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Username').fill('viewer');
  await page.getByLabel('Password').fill('ViewerDemo123!');
  await page.getByRole('button', { name: 'Sign in' }).click();

  const category = page.getByLabel('Category');
  const query = page.getByLabel('Name prefix');
  await category.selectOption('TOOLS');
  await query.fill('alpha');
  await expect(page.getByText('3 results')).toBeVisible();
  await expect(page.getByText('Page 1 of 1')).toBeVisible();
  await expect(page.getByText('Alpha Drill').first()).toBeVisible();

  await query.fill('A+B');
  await category.selectOption('');
  await expect(page.getByText('A+B Adapter')).toBeVisible();
  await expect(page.getByText('1 result')).toBeVisible();

  await query.fill('.*');
  await expect(page.getByText('No products found.')).toBeVisible();
});
