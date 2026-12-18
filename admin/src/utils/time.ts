/** 将接口时间转换为本地时区的 YYYY-MM-DD HH:mm:ss。 */
export function formatDateTime(value: string | null | undefined): string {
	if (!value) return '—';
	const date = new Date(value);
	if (!Number.isFinite(date.getTime())) return '—';
	const pad = (part: number) => String(part).padStart(2, '0');
	return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

/**
 * @description 获取当前时间对应的提示语
 * @returns {String}
 */
export function getTimeState() {
	const timeNow = new Date();
	const hours = timeNow.getHours();
	if (hours >= 6 && hours <= 10) return `早上好 ⛅`;
	if (hours >= 10 && hours <= 14) return `中午好 🌞`;
	if (hours >= 14 && hours <= 18) return `下午好 🌞`;
	if (hours >= 18 && hours <= 24) return `晚上好 🌛`;
	if (hours >= 0 && hours <= 6) return `凌晨好 🌛`;
}

export function utcRange(from: string, to: string) {
	const parse = (value: string) => {
		if (!value) return undefined;
		const time = new Date(value);
		if (Number.isNaN(time.getTime())) throw new Error('请选择有效的创建时间');
		return time.toISOString();
	};
	const createdFrom = parse(from);
	const createdTo = parse(to);
	if (createdFrom && createdTo && createdFrom > createdTo) throw new Error('结束时间不能早于开始时间');
	return { createdFrom, createdTo };
}
