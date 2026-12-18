export function imageValidationError(file: { type: string; size: number }): string {
	if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) return '仅支持 PNG、JPEG 或 WebP 图片';
	if (file.size <= 0 || file.size > 5 * 1024 * 1024) return '图片须大于0且不超过5MB';
	return '';
}

export function isPublicImageUrl(url: string): boolean {
	if (/^\/(?!\/)[^\s\\]*$/.test(url)) return true;
	try {
		const parsed = new URL(url);
		return ['http:', 'https:'].includes(parsed.protocol) && !parsed.username && !parsed.password;
	} catch {
		return false;
	}
}

export function publicImageUrl(url: string): string {
	if (!isPublicImageUrl(url)) return '';
	return /^https?:\/\//i.test(url) ? url : `${import.meta.env?.VITE_API_URL || import.meta.env?.VITE_BASE_API || ''}${url}`;
}
