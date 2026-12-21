import { computed } from 'vue';
import { useAuthStore } from '@/stores/modules/auth';
import { useUserStore } from '@/stores/modules/user';

export function hasPermission(granted: readonly string[], userInfo: object, required: readonly string[]): boolean {
	const codes = (userInfo as { roleCodes?: unknown }).roleCodes;
	if (Array.isArray(codes) && codes.includes('super_admin')) return true;
	return required.every((permission) => granted.includes(permission));
}

/** UI visibility only. Every API still authorizes the current server identity. */
export function usePermission(...required: string[]) {
	const auth = useAuthStore();
	const user = useUserStore();
	return computed(() => hasPermission(auth.authButtonList, user.userInfo, required));
}
