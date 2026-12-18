import type { RequestFunctionParams } from 'yapi-to-typescript';
import http, { type CustomAxiosRequestConfig } from './axios';

/**
 * 统一的请求函数（供 yapi-to-typescript 生成的接口使用）
 * - GET/DELETE: 通过 axios.get/axios.delete，并支持额外的 options（headers、params 等）
 * - 其他方法: 使用 axios.request，可传递 FormData、JSON 等任意数据，并允许自定义 headers
 */
export default async function request<TResponseData>(
	payload: RequestFunctionParams,
	options?: Partial<CustomAxiosRequestConfig>
): Promise<TResponseData> {
	const upperMethod = payload.method.toUpperCase();
	const isGetLike = ['GET', 'DELETE'].includes(upperMethod);

	try {
		return await http.request<TResponseData>({
			url: payload.path,
			method: upperMethod,
			...(isGetLike ? { params: payload.data } : { data: payload.data }),
			...options
		});
	} catch (cause) {
		if (payload.extraInfo.recoverAuthorization) {
			const { recoverAuthorization } = await import('./authorization');
			await recoverAuthorization(cause);
		}
		throw cause;
	}
}

export function createLatestRequest() {
	let revision = 0;
	return {
		begin: () => ++revision,
		isCurrent: (request: number) => request === revision,
		invalidate: () => {
			revision++;
		}
	};
}
