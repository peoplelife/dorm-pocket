import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';

const ok = (data) => ({ success: true, code: 0, message: '成功', data });

test('login failure has one readable message, preserves entries and can recover to the home page', async ({ page }) => {
	let fail = true;
	await page.route('**/api/v1/**', async (route) => {
		const path = new URL(route.request().url()).pathname;
		if (path === '/api/v1/auth/github/config') return route.fulfill({ json: ok({ enabled: false }) });
		if (path === '/api/v1/auth/login') {
			if (fail)
				return route.fulfill({
					status: 500,
					json: {
						success: false,
						code: 500000,
						message: 'java.sql.SQLException private-login-detail',
						traceId: 'login-retry-42'
					}
				});
			return route.fulfill({ json: ok({ token: 'login-fixture-token' }) });
		}
		if (path === '/api/v1/me') return route.fulfill({ json: ok({ id: '1', username: 'fixture', roleCodes: [] }) });
		if (path === '/api/v1/me/menus')
			return route.fulfill({
				json: ok({
					list: [
						{
							menuId: '1',
							parentId: '-1',
							type: 'C',
							path: '/home',
							component: '/home/index',
							name: '工作台',
							hidden: 0,
							isFull: 0,
							sort: 0
						}
					]
				})
			});
		return route.fulfill({ json: ok({}) });
	});
	await page.goto('/#/login');
	await page.getByPlaceholder('请输入用户名').fill('fixture');
	await page.getByPlaceholder('请输入密码').fill('fixture-password');
	await page.getByRole('button', { name: '登录', exact: true }).click();
	await expect(page.getByText(/服务暂不可用/)).toHaveCount(1);
	await expect(page.locator('.el-message--error')).toHaveCount(1);
	await expect(page.locator('.el-notification, .login-container .el-alert--error')).toHaveCount(0);
	await expect(page.locator('body')).not.toContainText('private-login-detail');
	await expect(page.getByPlaceholder('请输入用户名')).toHaveValue('fixture');
	await expect(page.getByPlaceholder('请输入密码')).toHaveValue('fixture-password');
	fail = false;
	await page.getByRole('button', { name: '登录', exact: true }).click();
	await expect(page).toHaveURL(/#\/home$/);
	await expect(page.getByRole('heading', { name: '工作台', exact: true })).toBeVisible();
});
