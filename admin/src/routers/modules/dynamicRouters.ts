import { useAuthStore } from '@/stores/modules/auth';
import { type RouteRecordRaw } from 'vue-router';
import router, { getDrawerLocation } from '@/routers/index';
import { ElNotification } from 'element-plus';
import { useUserStore } from '@/stores/modules/user';
import { LOGIN_URL } from '@/config';
// 引入 views 文件夹下所有 vue,tsx 文件
const vueFiles = import.meta.glob('@/views/**/*.vue');
const tsxFiles = import.meta.glob('@/views/**/*.tsx');
// 已保存菜单继续解析到整理后的页面目录。
const relocatedComponents: Record<string, string> = {
	'/orders/index': '/fulfilment/orders/index',
	'/delivery/tasks': '/fulfilment/delivery/index'
};
const dynamicRouteRemovers: Array<() => void> = [];

export const clearDynamicRouters = () => {
	for (const removeRoute of dynamicRouteRemovers) removeRoute();
	dynamicRouteRemovers.length = 0;
};
/**
 * @description 初始化动态路由
 */
export const initDynamicRouters = async () => {
	const authStore = useAuthStore();
	const userStore = useUserStore();
	try {
		await authStore.getAuthList();
		clearDynamicRouters();
		if (!authStore.authMenuListGet.length) {
			ElNotification({
				title: '无权限访问',
				message: '当前账号无任何菜单权限，请联系系统管理员！',
				type: 'warning',
				duration: 3000
			});
			userStore.setToken('');
			router.replace(LOGIN_URL);
			return Promise.reject('无权限');
		}
		//添加动态路由
		authStore.flatMenuListGet.forEach((item) => {
			if (getDrawerLocation(item.path)) return;
			//扁平化不需要子数组
			if (item.children) delete item.children;
			if (item.component && typeof item.component === 'string') {
				const componentPath = relocatedComponents[item.component] ?? item.component;
				const component = vueFiles['/src/views' + componentPath + '.vue'] ?? tsxFiles['/src/views' + componentPath + '.tsx'];
				item.component = component;
			}
			//将不是一级路由的进行嵌套在layout中
			if (item.meta.is_full) {
				dynamicRouteRemovers.push(router.addRoute(item as unknown as RouteRecordRaw));
			} else {
				dynamicRouteRemovers.push(router.addRoute('layout', item as unknown as RouteRecordRaw));
			}
		});
	} catch (error) {
		return Promise.reject(error);
	}
};
