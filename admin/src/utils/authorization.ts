import { getV1Me } from '@/api';
import { useAuthStore } from '@/stores/modules/auth';
import { useUserStore } from '@/stores/modules/user';
import { createAuthorizationRecovery } from '@/utils/authorizationRecovery';
import { clearDynamicRouters, initDynamicRouters } from '@/routers/modules/dynamicRouters';

const recover = createAuthorizationRecovery({
	refresh: async () => {
		const auth = useAuthStore();
		const user = useUserStore();
		// Revoke cached grants before refreshing, including a formerly elevated role.
		auth.authButtonList = [];
		user.setUserInfo({ ...user.userInfo, roleCodes: [] });
		const profile = await getV1Me();
		await initDynamicRouters();
		user.setUserInfo(profile);
	},
	logout: async () => {
		clearDynamicRouters();
		useUserStore().setToken('');
		useUserStore().setUserInfo({});
		useAuthStore().$reset();
		const { default: router } = await import('@/routers');
		if (router.currentRoute.value.path !== '/login') await router.replace('/login');
	}
});

/** Shared by business APIs and the existing file uploader; never retries the failed write. */
export const recoverAuthorization = (cause: unknown) => recover((cause as { code?: number })?.code || 0);
