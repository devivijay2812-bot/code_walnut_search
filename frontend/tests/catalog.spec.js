import { expect, test } from '@playwright/test';

const products = [
  { id: 'FIX-001', name: 'Alpha Drill', category: 'TOOLS', priceCents: 10000 },
  { id: 'FIX-002', name: 'Alpha Drill', category: 'TOOLS', priceCents: 12000 },
  { id: 'FIX-003', name: 'Alpha Driver', category: 'TOOLS', priceCents: 9000 }
];

async function installApi(page) {
  await page.route('**/api/auth/login', async route => {
    const request = route.request().postDataJSON();
    if (request.password !== 'ViewerDemo123!' && request.password !== 'AdminDemo123!') {
      await route.fulfill({ status: 401, json: { message: 'Invalid username or password' } });
      return;
    }
    await route.fulfill({
      status: 200,
      json: {
        accessToken: 'test-token',
        role: request.username === 'admin' ? 'ADMIN' : 'VIEWER'
      }
    });
  });

  await page.route('**/api/products/search**', async route => {
    const url = new URL(route.request().url());
    const query = url.searchParams.get('q') || '';
    const pageNumber = Number(url.searchParams.get('page') || 0);
    const matches = query.toLowerCase().startsWith('alpha') ? products : [];
    const start = pageNumber * 2;
    const items = matches.slice(start, start + 2);
    await route.fulfill({
      status: 200,
      json: {
        items,
        page: pageNumber,
        size: 2,
        total: matches.length,
        totalPages: matches.length ? Math.ceil(matches.length / 2) : 0
      }
    });
  });

  await page.route('**/api/products/*/visibility', async route => {
    await route.fulfill({ status: 204 });
  });
}

async function signIn(page, username = 'viewer', password = 'ViewerDemo123!') {
  await page.goto('/');
  await page.getByLabel('Username').fill(username);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
}

test('viewer searches and pages through matching products', async ({ page }) => {
  await installApi(page);
  await signIn(page);
  await page.getByLabel('Name prefix').fill('alpha');

  await expect(page.getByText('3 results')).toBeVisible();
  await expect(page.getByText('Alpha Drill').first()).toBeVisible();
  await expect(page.getByText('Page 1 of 2')).toBeVisible();
  await page.getByRole('button', { name: 'Next' }).click();
  await expect(page.getByText('Alpha Driver')).toBeVisible();
  await expect(page.getByText('Page 2 of 2')).toBeVisible();
});

test('category filter resets pagination and empty searches are clear', async ({ page }) => {
  await installApi(page);
  const searchRequests = [];
  await page.route('**/api/products/search**', async route => {
    const url = new URL(route.request().url());
    const query = url.searchParams.get('q') || '';
    const category = url.searchParams.get('category') || '';
    const pageNumber = Number(url.searchParams.get('page') || 0);
    searchRequests.push({ query, category, page: pageNumber });

    if (category === 'OFFICE' && query.toLowerCase().startsWith('alpha')) {
      await route.fulfill({
        status: 200,
        json: {
          items: [{ id: 'FIX-007', name: 'Alpha Notebook', category: 'OFFICE', priceCents: 5000 }],
          page: pageNumber,
          size: 2,
          total: 1,
          totalPages: 1
        }
      });
      return;
    }
    if (query === 'missing') {
      await route.fulfill({
        status: 200,
        json: { items: [], page: pageNumber, size: 2, total: 0, totalPages: 0 }
      });
      return;
    }
    await route.fallback();
  });

  await signIn(page);
  await page.getByLabel('Name prefix').fill('alpha');
  await expect(page.getByText('Page 1 of 2')).toBeVisible();
  await page.getByRole('button', { name: 'Next' }).click();
  await expect(page.getByText('Page 2 of 2')).toBeVisible();

  await page.getByLabel('Category').selectOption('OFFICE');
  await expect(page.getByText('Alpha Notebook')).toBeVisible();
  await expect(page.getByText('Page 1 of 1')).toBeVisible();
  expect(searchRequests).toContainEqual({ query: 'alpha', category: 'OFFICE', page: 0 });

  await page.getByLabel('Name prefix').fill('missing');
  await expect(page.getByText('No products found.')).toBeVisible();
});

test('invalid credentials show an error and keep sign-in available', async ({ page }) => {
  await installApi(page);
  await signIn(page, 'viewer', 'incorrect');

  await expect(page.getByRole('alert')).toContainText('Invalid username or password');
  await expect(page.getByRole('button', { name: 'Sign in' })).toBeVisible();
});

test('admin can hide a result while viewer has no hide control', async ({ page }) => {
  await installApi(page);
  await signIn(page);
  await expect(page.getByLabel('Name prefix')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Hide' })).toHaveCount(0);

  await page.getByRole('button', { name: 'Sign out' }).click();
  await signIn(page, 'admin', 'AdminDemo123!');
  await page.getByLabel('Name prefix').fill('alpha');
  await expect(page.getByRole('button', { name: 'Hide' }).first()).toBeVisible();
  await page.getByRole('button', { name: 'Hide' }).first().click();
  await expect(page.getByText('2 results')).toBeVisible();
});

test('rapid typing issues only the final debounced query', async ({ page }) => {
  await installApi(page);
  const searchQueries = [];
  page.on('request', request => {
    if (request.url().includes('/api/products/search')) {
      searchQueries.push(new URL(request.url()).searchParams.get('q'));
    }
  });
  await signIn(page);
  await page.getByLabel('Name prefix').pressSequentially('alpha', { delay: 75 });
  await expect(page.getByText('3 results')).toBeVisible();
  await page.waitForTimeout(500);
  expect(searchQueries.filter(query => query === 'alpha')).toEqual(['alpha']);
});

test('a late response from an older query cannot replace the latest results', async ({ page }) => {
  await installApi(page);
  await page.route('**/api/products/search**', async route => {
    const url = new URL(route.request().url());
    const query = url.searchParams.get('q') || '';
    if (query === 'alpha') {
      await page.waitForTimeout(800);
      if (route.request().failure()) return;
      await route.fulfill({
        status: 200,
        json: { items: [products[0]], page: 0, size: 20, total: 1, totalPages: 1 }
      });
      return;
    }
    if (query === 'alpha d') {
      await route.fulfill({
        status: 200,
        json: {
          items: [{ id: 'LATEST', name: 'Latest Alpha Driver', category: 'TOOLS', priceCents: 9000 }],
          page: 0,
          size: 20,
          total: 1,
          totalPages: 1
        }
      });
      return;
    }
    await route.fallback();
  });
  await signIn(page);
  const search = page.getByLabel('Name prefix');
  await search.fill('alpha');
  await page.waitForRequest(request =>
    request.url().includes('/api/products/search') &&
    new URL(request.url()).searchParams.get('q') === 'alpha');
  await search.fill('alpha d');

  await expect(page.getByText('Latest Alpha Driver')).toBeVisible();
  await page.waitForTimeout(900);
  await expect(page.getByText('Alpha Drill')).toHaveCount(0);
});

test('a 401 clears the session and prompts for sign-in', async ({ page }) => {
  await installApi(page);
  await page.route('**/api/products/search**', route =>
    route.fulfill({ status: 401, json: { message: 'Unauthorized' } }));
  await signIn(page);

  await expect(page.getByLabel('Username')).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('session has expired');
});

test('catalog failures are shown to the user', async ({ page }) => {
  await installApi(page);
  await page.route('**/api/products/search**', route =>
    route.fulfill({ status: 503, json: { message: 'Catalog unavailable' } }));
  await signIn(page);

  await expect(page.getByRole('alert')).toContainText('Catalog unavailable');
});
