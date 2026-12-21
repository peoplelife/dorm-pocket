export function createAuthorizationRecovery(effects: { refresh: () => Promise<void>; logout: () => Promise<void> }) {
	let refreshing: Promise<void> | undefined;
	return async (code: number) => {
		if ([110002, 110003, 110005, 110006, 110007].includes(code)) {
			await effects.logout();
			return;
		}
		if (code !== 110004) return;
		if (!refreshing) {
			refreshing = effects
				.refresh()
				.catch(async (cause) => {
					if ([110002, 110003, 110005, 110006, 110007].includes((cause as { code?: number })?.code)) await effects.logout();
				})
				.finally(() => {
					refreshing = undefined;
				});
		}
		await refreshing;
	};
}
