import NProgress from '@/config/nprogress';
import { staticRouter } from './modules/staticRouters';
import { useAuthStore } from '@/stores/modules/auth';
import { clearDynamicRouters, initDynamicRouters } from './modules/dynamicRouters';
import { LOGIN_URL } from '@/config';
import { useUserStore } from '@/stores/modules/user';
import type { LocationQuery, LocationQueryRaw } from 'vue-router';

const legacyPages: Record<string, string> = {
	'/catalog/products/edit': '/catalog/products',
	'/orders/detail': '/orders',
	'/refunds/detail': '/refunds',
	'/customers/detail': '/customers',
	'/groups/detail': '/groups'
};

/** Preserve existing bookmarks while all record interactions live in list drawers. */
export function getDrawerLocation(path: string, query: LocationQuery = {}) {
	const listPath = legacyPages[path];
	if (!listPath) return;
	const restored: LocationQueryRaw = {};
	const back = query.back;
	if (typeof back === 'string' && (back === listPath || back.startsWith(`${listPath}?`))) {
		const params = new URLSearchParams(back.slice(listPath.length + 1));
		for (const key of new Set(params.keys())) {
			const values = params.getAll(key);
			restored[key] = values.length > 1 ? values : values[0];
		}
	}
	Object.assign(restored, query);
	delete restored.back;
	if (path === '/catalog/products/edit' && !query.id) restored.create = '1';
	return { path: listPath, query: restored };
}

const router = createRouter({
	history: createWebHashHistory(),
	routes: [...staticRouter]
});

//路由拦截
router.beforeEach(async (to, from, next) => {
	const authStore = useAuthStore();
	const userStore = useUserStore();
	NProgress.start();
	if (to.path === '/oauth/github') return next();
	if (!userStore.token) clearDynamicRouters();
	//判断访问路由是否为/login,有token就在当前页，没有则重置路由到登录页
	if (to.path.toLocaleLowerCase() === '/login') {
		if (userStore.token) return next(from.fullPath);
		return next();
	}
	// 判断是否有 Token，没有重定向到 login 页面
	if (!userStore.token) return next({ path: LOGIN_URL, replace: true });

	// 如果没有菜单列表，就重新请求菜单列表并添加动态路由
	if (!authStore.authMenuListGet.length) {
		await initDynamicRouters();
		return next({ ...to, replace: true });
	}
	const drawerLocation = getDrawerLocation(to.path, to.query);
	if (drawerLocation) return next({ ...drawerLocation, replace: true });
	//正常访问页面
	next();
});
//路由跳转结束
router.onError((error) => {
	NProgress.done();
	console.log('路由错误', error.message);
});
router.afterEach(() => {
	NProgress.done();
});
export const setup = (app) => {
	app.use(router);
};
export default router;
