import { createUuid } from '@/utils/uuid';
import { LOGIN_URL } from '@/config';
import router from '@/routers';
import { useUserStore } from '@/stores/modules/user';
import axios, { type AxiosRequestConfig, type AxiosResponse } from 'axios';
import { ElMessage } from 'element-plus';
import { createSseParser } from './sse';

type RequestFailure = {
	code?: string | number;
	message?: string;
	traceId?: string;
	httpStatus?: number;
	config?: { method?: string; url?: string; headers?: Record<string, unknown> };
	response?: { status?: number; data?: RequestFailure; headers?: Record<string, unknown> };
};

const safeTraceId = (value: unknown) => (typeof value === 'string' && /^[\w][\w.:-]{0,127}$/.test(value) ? value : undefined);

export function requestFailureDiagnostic(error: unknown) {
	const failure = error as RequestFailure | undefined;
	const data = failure?.response?.data || failure;
	const method = failure?.config?.method?.toUpperCase() || 'UNKNOWN';
	let path = '';
	try {
		path = new URL(failure?.config?.url || '', 'http://request.local').pathname.slice(0, 512);
	} catch {
		/* Invalid routing data is omitted. */
	}
	return {
		method: /^[A-Z]+$/.test(method) ? method : 'UNKNOWN',
		path,
		status: failure?.response?.status || failure?.httpStatus,
		businessCode: typeof data?.code === 'number' && Number.isSafeInteger(data.code) ? data.code : undefined,
		traceId:
			safeTraceId(data?.traceId) ||
			safeTraceId(failure?.response?.headers?.['x-trace-id']) ||
			safeTraceId(failure?.config?.headers?.['X-Trace-Id'])
	};
}

export function requestErrorMessage(error: unknown): string {
	const failure = error as RequestFailure | undefined;
	const data = failure?.response?.data || failure;
	const { status } = requestFailureDiagnostic(error);
	let message = '请求未完成，请检查连接并刷新核对';
	if (status === 404) message = '请求的服务暂不可用，请稍后重试';
	else if ((status && status >= 500) || data?.code === 500000 || data?.code === 180101) message = '服务暂不可用，请稍后重试';
	else if (status === 401) message = '登录已失效，请重新登录';
	else if (status === 403) message = '暂无操作权限，请联系管理员';
	else if (status === 429) message = '请求过于频繁，请稍后重试';
	else if (status === 400 || status === 422) message = '提交的信息有误，请检查后重试';
	else if (status === 409) message = '数据已发生变化，请刷新后重试';
	else if (failure?.code === 'ECONNABORTED' || failure?.code === 'ETIMEDOUT') message = '请求超时，请检查连接后重试';
	else if (typeof data?.code === 'number' && data.code > 0) {
		const text =
			typeof data.message === 'string'
				? data.message
						.trim()
						.replace(/\s*(?:[（([]\s*)?(?:trace[\s_-]*id|x-trace-id)\s*[:：=]\s*[\w.:-]+\s*[）)\]]?\s*$/i, '')
						.trim()
				: '';
		const technical =
			/[<>\r\n]|https?:\/\/|\b(?:sql|select|insert|update|delete|traceback|bearer|token|password|secret|upstream|trace[\s_-]*id|x-trace-id)\b|\b[\w.]*Exception\b|request failed|network error|\bat (?:com|org|java)\./i;
		message = text && text.length <= 240 && !technical.test(text) ? text : '操作未成功，请核对后重试';
	}
	return message;
}

export function isUncertainWrite(error: unknown): boolean {
	const data = error as { code?: string | number; response?: unknown };
	return !data?.response && typeof data?.code !== 'number';
}

// 创建 axios 实例
const service = axios.create({
	baseURL: import.meta.env.VITE_BASE_API,
	timeout: 15000
});

// 请求拦截器
service.interceptors.request.use(
	(config) => {
		const userStore = useUserStore();
		config.headers['X-Trace-Id'] ||= createUuid();

		if (userStore.token) {
			config.headers['Authorization'] = `Bearer ${userStore.token}`;
		}

		return config;
	},
	(error) => {
		console.error('[请求失败]', requestFailureDiagnostic(error));
		return Promise.reject(error);
	}
);

// 响应拦截器
service.interceptors.response.use(
	async (response: AxiosResponse) => {
		let { data } = response;
		if (response.config.responseType === 'blob') {
			if (!(data instanceof Blob) || !data.type.includes('application/json')) return response;
			// Export rejections use the same feedback, diagnostics and authorization flow as JSON requests.
			data = JSON.parse(await data.text());
			if (data?.success !== false) throw new Error('导出响应不是文件');
			response.data = data;
		}
		if (data?.success === true) return Promise.resolve(data.data);
		if (data?.success === false) {
			console.error('[请求失败]', requestFailureDiagnostic({ config: response.config, response }));
			ElMessage.error({ message: requestErrorMessage(data), grouping: true });
			if (data.code === 110002) {
				useUserStore().setToken('');
				if (router.currentRoute.value.path !== LOGIN_URL) router.replace(LOGIN_URL);
			}
			return Promise.reject(data);
		}
		return Promise.resolve(data);
	},
	(error) => {
		const status = error.response?.status;
		const payload = error.response?.data;
		const diagnostic = requestFailureDiagnostic(error);
		const failure =
			payload && typeof payload === 'object' && !Array.isArray(payload)
				? { ...payload, httpStatus: status, traceId: diagnostic.traceId }
				: payload
					? { httpStatus: status, traceId: diagnostic.traceId }
					: error;
		const message = requestErrorMessage(failure);
		console.error('[请求失败]', diagnostic);
		const userStore = useUserStore();

		if (status === 401) {
			userStore.setToken('');
			if (router.currentRoute.value.path !== LOGIN_URL) router.replace(LOGIN_URL);
		}

		ElMessage.error({ message, grouping: true });

		return Promise.reject(failure);
	}
);
type StreamRequestCallbacks = StreamCallbacks & { signal?: AbortSignal };

const fetchStream = async (url: string, body: object, { onToken, onEvent, onError, signal }: StreamRequestCallbacks = {}) => {
	const userStore = useUserStore();
	try {
		const res = await fetch(url, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json',
				Accept: 'text/event-stream',
				'X-Trace-Id': createUuid(),
				Authorization: `Bearer ${userStore.token}`
			},
			body: JSON.stringify(body),
			signal
		});
		const contentType = res.headers.get('content-type') || '';
		if (!res.ok || !contentType.includes('text/event-stream')) {
			const payload = await res.json().catch(() => null);
			throw new Error(payload?.message || payload?.msg || `流式请求失败（HTTP ${res.status}）`);
		}

		const reader = res.body?.getReader();
		if (!reader) throw new Error('服务器没有返回流式响应');

		const decoder = new TextDecoder();
		const parser = createSseParser((event) => {
			onEvent?.(event);
			if (onToken) {
				try {
					onToken(JSON.parse(event.data));
				} catch {
					onToken(event.data);
				}
			}
		});

		while (true) {
			const { done, value } = await reader.read();
			if (done) break;
			parser.push(decoder.decode(value, { stream: true }));
		}
		parser.push(decoder.decode());
		parser.flush();
	} catch (error) {
		if (signal?.aborted) return;
		const streamError = error instanceof Error ? error : new Error(String(error));
		if (onError) onError(streamError);
		else throw streamError;
	}
};

// 封装请求方法
export const http = {
	get<T = any>(url: string, params?: object): Promise<T> {
		return service.get(url, { params });
	},

	post<T = any>(url: string, data?: object): Promise<T> {
		return service.post(url, data);
	},

	put<T = any>(url: string, data?: object): Promise<T> {
		return service.put(url, data);
	},

	patch<T = any>(url: string, data?: object): Promise<T> {
		return service.patch(url, data);
	},

	delete<T = any>(url: string, params?: object): Promise<T> {
		return service.delete(url, { params });
	},

	request<T = any>(config: any): Promise<T> {
		return service.request(config);
	},
	fetchStream(url: string, body: object, callbacks: StreamRequestCallbacks): Promise<void> {
		return fetchStream(url, body, callbacks);
	}
};

export type CustomAxiosRequestConfig = AxiosRequestConfig;
export default http;
