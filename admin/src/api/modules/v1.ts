/* prettier-ignore-start */
/* tslint:disable */
/* eslint-disable */

/* 该文件由 yapi-to-typescript 自动生成，请勿直接修改！！！ */

// @ts-ignore
// prettier-ignore
import { QueryStringArrayFormat, Method, RequestBodyType, ResponseBodyType, FileData, prepare } from 'yapi-to-typescript'
// @ts-ignore
// prettier-ignore
import type { RequestConfig, RequestFunctionRestArgs } from 'yapi-to-typescript'
// @ts-ignore
import request from '../../utils/request';

type UserRequestRestArgs = RequestFunctionRestArgs<typeof request>;

// Request: 目前 React Hooks 功能有用到
export type Request<
	TRequestData,
	TRequestConfig extends RequestConfig,
	TRequestResult
> = (TRequestConfig['requestDataOptional'] extends true
	? (requestData?: TRequestData, ...args: RequestFunctionRestArgs<typeof request>) => TRequestResult
	: (requestData: TRequestData, ...args: RequestFunctionRestArgs<typeof request>) => TRequestResult) & {
	requestConfig: TRequestConfig;
};

const mockUrl_0_0_0_1 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_1 = '' as any;
const prodUrl_0_0_0_1 = '' as any;
const dataKey_0_0_0_1 = 'data' as any;

/**
 * 接口 U03 调整客户启用状态 的 **请求类型**
 *
 * @分类 经营客户
 * @请求头 `PUT /v1/admin/customers/{id}/status`
 */
export interface IPutV1AdminCustomersByIdStatusReq {
	/**
	 * 必填，实际客户状态active或disabled
	 */
	status: string;
	/**
	 * 必填原因，1～240字符且非空白
	 */
	reason: string;
	/**
	 * 必填，上次读取的UTC更新时间，原样回传微秒
	 */
	expectedUpdatedAt: string;
	/**
	 * 客户ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 U03 调整客户启用状态 的 **返回类型**
 *
 * @分类 经营客户
 * @请求头 `PUT /v1/admin/customers/{id}/status`
 */
export interface IPutV1AdminCustomersByIdStatusRes {
	/**
	 * 客户经营基础资料，默认脱敏，不含账号凭据
	 */
	customer?: {
		/**
		 * 客户ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 密码登录账号，可空
		 */
		username?: string;
		/**
		 * 昵称，非空
		 */
		nickname?: string;
		/**
		 * 已验证手机号，默认仅显示前三/后四位，可空
		 */
		phone?: string;
		/**
		 * 实际客户状态active/disabled
		 */
		status?: string;
		/**
		 * UTC注册时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 实时orders:read授权时返回最新最多5条订单，无权为null
	 */
	recentOrders?: {
		/**
		 * 订单ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单生命周期pending_payment/processing/completed/closed
		 */
		lifecycleStatus?: string;
		/**
		 * 订单应付金额，非负整数分
		 */
		totalCents?: number;
		/**
		 * UTC下单时间
		 */
		createdAt?: string;
	}[];
	/**
	 * 实时group:read授权时返回最新最多5条参与拼单，无权为null
	 */
	recentGroups?: {
		/**
		 * 拼单ID，正整数字符串
		 */
		id?: string;
		/**
		 * open/locked/completed/expired/cancelled
		 */
		status?: string;
		/**
		 * UTC开团时间
		 */
		createdAt?: string;
	}[];
}

/**
 * 接口 U03 调整客户启用状态 的 **请求配置的类型**
 *
 * @分类 经营客户
 * @请求头 `PUT /v1/admin/customers/{id}/status`
 */
type PutV1AdminCustomersByIdStatusRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/customers/{id}/status', 'data', 'id', string, false>
>;

/**
 * 接口 U03 调整客户启用状态 的 **请求配置**
 *
 * @分类 经营客户
 * @请求头 `PUT /v1/admin/customers/{id}/status`
 */
const putV1AdminCustomersByIdStatusRequestConfig: PutV1AdminCustomersByIdStatusRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_1,
	devUrl: devUrl_0_0_0_1,
	prodUrl: prodUrl_0_0_0_1,
	path: '/v1/admin/customers/{id}/status',
	method: Method.PUT,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_1,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'putV1AdminCustomersByIdStatus',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 U03 调整客户启用状态 的 **请求函数**
 *
 * @分类 经营客户
 * @请求头 `PUT /v1/admin/customers/{id}/status`
 */
export const putV1AdminCustomersByIdStatus = /*#__PURE__*/ (
	requestData: IPutV1AdminCustomersByIdStatusReq,
	...args: UserRequestRestArgs
) => {
	return request<IPutV1AdminCustomersByIdStatusRes>(prepare(putV1AdminCustomersByIdStatusRequestConfig, requestData), ...args);
};

putV1AdminCustomersByIdStatus.requestConfig = putV1AdminCustomersByIdStatusRequestConfig;

/**
 * 接口 U01 客户列表 的 **请求类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers`
 */
export interface IGetV1AdminCustomersReq {
	/**
	 * 精确客户ID，可省略
	 */
	id?: string;
	/**
	 * 账号或昵称包含匹配，最多80字符
	 */
	keyword?: string;
	/**
	 * active/disabled，可省略
	 */
	status?: string;
	/**
	 * UTC注册开始时间，可省略
	 */
	createdFrom?: string;
	/**
	 * UTC注册结束时间，可省略
	 */
	createdTo?: string;
	/**
	 * 页码默认1
	 */
	page?: string;
	/**
	 * 每页1～50，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 U01 客户列表 的 **返回类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers`
 */
export interface IGetV1AdminCustomersRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 客户ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 密码登录账号，可空
		 */
		username?: string;
		/**
		 * 昵称，非空
		 */
		nickname?: string;
		/**
		 * 已验证手机号，默认仅显示前三/后四位，可空
		 */
		phone?: string;
		/**
		 * 实际客户状态active/disabled
		 */
		status?: string;
		/**
		 * UTC注册时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 U01 客户列表 的 **请求配置的类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers`
 */
type GetV1AdminCustomersRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/customers',
		'data',
		string,
		'id' | 'keyword' | 'status' | 'createdFrom' | 'createdTo' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 U01 客户列表 的 **请求配置**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers`
 */
const getV1AdminCustomersRequestConfig: GetV1AdminCustomersRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_1,
	devUrl: devUrl_0_0_0_1,
	prodUrl: prodUrl_0_0_0_1,
	path: '/v1/admin/customers',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_1,
	paramNames: [],
	queryNames: ['id', 'keyword', 'status', 'createdFrom', 'createdTo', 'page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminCustomers',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 U01 客户列表 的 **请求函数**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers`
 */
export const getV1AdminCustomers = /*#__PURE__*/ (requestData: IGetV1AdminCustomersReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminCustomersRes>(prepare(getV1AdminCustomersRequestConfig, requestData), ...args);
};

getV1AdminCustomers.requestConfig = getV1AdminCustomersRequestConfig;

/**
 * 接口 U02 客户脱敏详情 的 **请求类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers/{id}`
 */
export interface IGetV1AdminCustomersByIdReq {
	/**
	 * 客户ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 U02 客户脱敏详情 的 **返回类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers/{id}`
 */
export interface IGetV1AdminCustomersByIdRes {
	/**
	 * 客户经营基础资料，默认脱敏，不含账号凭据
	 */
	customer?: {
		/**
		 * 客户ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 密码登录账号，可空
		 */
		username?: string;
		/**
		 * 昵称，非空
		 */
		nickname?: string;
		/**
		 * 已验证手机号，默认仅显示前三/后四位，可空
		 */
		phone?: string;
		/**
		 * 实际客户状态active/disabled
		 */
		status?: string;
		/**
		 * UTC注册时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 实时orders:read授权时返回最新最多5条订单，无权为null
	 */
	recentOrders?: {
		/**
		 * 订单ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单生命周期pending_payment/processing/completed/closed
		 */
		lifecycleStatus?: string;
		/**
		 * 订单应付金额，非负整数分
		 */
		totalCents?: number;
		/**
		 * UTC下单时间
		 */
		createdAt?: string;
	}[];
	/**
	 * 实时group:read授权时返回最新最多5条参与拼单，无权为null
	 */
	recentGroups?: {
		/**
		 * 拼单ID，正整数字符串
		 */
		id?: string;
		/**
		 * open/locked/completed/expired/cancelled
		 */
		status?: string;
		/**
		 * UTC开团时间
		 */
		createdAt?: string;
	}[];
}

/**
 * 接口 U02 客户脱敏详情 的 **请求配置的类型**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers/{id}`
 */
type GetV1AdminCustomersByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/customers/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 U02 客户脱敏详情 的 **请求配置**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers/{id}`
 */
const getV1AdminCustomersByIdRequestConfig: GetV1AdminCustomersByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_1,
	devUrl: devUrl_0_0_0_1,
	prodUrl: prodUrl_0_0_0_1,
	path: '/v1/admin/customers/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_1,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminCustomersById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 U02 客户脱敏详情 的 **请求函数**
 *
 * @分类 经营客户
 * @请求头 `GET /v1/admin/customers/{id}`
 */
export const getV1AdminCustomersById = /*#__PURE__*/ (requestData: IGetV1AdminCustomersByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminCustomersByIdRes>(prepare(getV1AdminCustomersByIdRequestConfig, requestData), ...args);
};

getV1AdminCustomersById.requestConfig = getV1AdminCustomersByIdRequestConfig;

const mockUrl_0_0_0_3 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_3 = '' as any;
const prodUrl_0_0_0_3 = '' as any;
const dataKey_0_0_0_3 = 'data' as any;

/**
 * 接口 L01 分页查询操作审计 的 **请求类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs`
 */
export interface IGetV1AdminOperationLogsReq {
	page?: string;
	pageSize?: string;
	actorRef?: string;
	objectType?: string;
	objectId?: string;
	action?: string;
	result?: string;
	traceId?: string;
	createdFrom?: string;
	createdTo?: string;
}

/**
 * 接口 L01 分页查询操作审计 的 **返回类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs`
 */
export interface IGetV1AdminOperationLogsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 审计ID，十进制字符串
		 */
		id?: string;
		/**
		 * 服务端操作人引用，例如admin:1
		 */
		actorRef?: string;
		/**
		 * 操作时账号名快照
		 */
		actorName?: string;
		/**
		 * 动作标识
		 */
		action?: string;
		/**
		 * 对象类型
		 */
		objectType?: string;
		/**
		 * 对象ID；对象未确定时为空
		 */
		objectId?: string;
		/**
		 * 受控变更摘要
		 */
		summary?: string;
		/**
		 * 结果
		 */
		result?: 'success' | 'failed';
		/**
		 * 失败类别，成功为空
		 */
		failureCategory?: string;
		/**
		 * 追踪ID；无请求上下文时为空
		 */
		traceId?: string;
		/**
		 * UTC发生时间
		 */
		createdAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 L01 分页查询操作审计 的 **请求配置的类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs`
 */
type GetV1AdminOperationLogsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/operation-logs',
		'data',
		string,
		'page' | 'pageSize' | 'actorRef' | 'objectType' | 'objectId' | 'action' | 'result' | 'traceId' | 'createdFrom' | 'createdTo',
		false
	>
>;

/**
 * 接口 L01 分页查询操作审计 的 **请求配置**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs`
 */
const getV1AdminOperationLogsRequestConfig: GetV1AdminOperationLogsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_3,
	devUrl: devUrl_0_0_0_3,
	prodUrl: prodUrl_0_0_0_3,
	path: '/v1/admin/operation-logs',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_3,
	paramNames: [],
	queryNames: [
		'page',
		'pageSize',
		'actorRef',
		'objectType',
		'objectId',
		'action',
		'result',
		'traceId',
		'createdFrom',
		'createdTo'
	],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminOperationLogs',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 L01 分页查询操作审计 的 **请求函数**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs`
 */
export const getV1AdminOperationLogs = /*#__PURE__*/ (requestData: IGetV1AdminOperationLogsReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminOperationLogsRes>(prepare(getV1AdminOperationLogsRequestConfig, requestData), ...args);
};

getV1AdminOperationLogs.requestConfig = getV1AdminOperationLogsRequestConfig;

/**
 * 接口 L02 查询受控审计详情 的 **请求类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs/{id}`
 */
export interface IGetV1AdminOperationLogsByIdReq {
	id: string;
}

/**
 * 接口 L02 查询受控审计详情 的 **返回类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs/{id}`
 */
export interface IGetV1AdminOperationLogsByIdRes {
	/**
	 * 审计ID，十进制字符串
	 */
	id?: string;
	/**
	 * 服务端操作人引用，例如admin:1
	 */
	actorRef?: string;
	/**
	 * 操作时账号名快照
	 */
	actorName?: string;
	/**
	 * 动作标识
	 */
	action?: string;
	/**
	 * 对象类型
	 */
	objectType?: string;
	/**
	 * 对象ID；对象未确定时为空
	 */
	objectId?: string;
	/**
	 * 受控变更摘要
	 */
	summary?: string;
	/**
	 * 结果
	 */
	result?: 'success' | 'failed';
	/**
	 * 失败类别，成功为空
	 */
	failureCategory?: string;
	/**
	 * 追踪ID；无请求上下文时为空
	 */
	traceId?: string;
	/**
	 * UTC发生时间
	 */
	createdAt?: string;
}

/**
 * 接口 L02 查询受控审计详情 的 **请求配置的类型**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs/{id}`
 */
type GetV1AdminOperationLogsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/operation-logs/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 L02 查询受控审计详情 的 **请求配置**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs/{id}`
 */
const getV1AdminOperationLogsByIdRequestConfig: GetV1AdminOperationLogsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_3,
	devUrl: devUrl_0_0_0_3,
	prodUrl: prodUrl_0_0_0_3,
	path: '/v1/admin/operation-logs/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_3,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminOperationLogsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 L02 查询受控审计详情 的 **请求函数**
 *
 * @分类 经营操作审计
 * @请求头 `GET /v1/admin/operation-logs/{id}`
 */
export const getV1AdminOperationLogsById = /*#__PURE__*/ (
	requestData: IGetV1AdminOperationLogsByIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminOperationLogsByIdRes>(prepare(getV1AdminOperationLogsByIdRequestConfig, requestData), ...args);
};

getV1AdminOperationLogsById.requestConfig = getV1AdminOperationLogsByIdRequestConfig;

const mockUrl_0_0_0_4 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_4 = '' as any;
const prodUrl_0_0_0_4 = '' as any;
const dataKey_0_0_0_4 = 'data' as any;

/**
 * 接口 V03 设置规格启停 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/variants/{id}/enabled`
 */
export interface IPutV1AdminVariantsByIdEnabledReq {
	/**
	 * 目标启用状态，必填
	 */
	enabled: boolean;
	/**
	 * 上次读取的规格UTC更新时间，必填
	 */
	expectedUpdatedAt: string;
	/**
	 * 规格ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 V03 设置规格启停 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/variants/{id}/enabled`
 */
export interface IPutV1AdminVariantsByIdEnabledRes {
	/**
	 * 规格ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 商品ID，非空十进制字符串
	 */
	productId?: string;
	/**
	 * 规格名称，非空
	 */
	name?: string;
	/**
	 * 单买价，正整数分
	 */
	priceCents?: number;
	/**
	 * 拼单价，可空；正整数分且不高于单买价
	 */
	groupPriceCents?: number;
	/**
	 * 是否启用
	 */
	enabled?: boolean;
	/**
	 * 实存，非负整数，只读
	 */
	onHandQuantity?: number;
	/**
	 * 占用，非负整数且不大于实存，只读
	 */
	reservedQuantity?: number;
	/**
	 * 可售，实存减占用，只读
	 */
	availableQuantity?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空；库存操作也可能更新
	 */
	updatedAt?: string;
}

/**
 * 接口 V03 设置规格启停 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/variants/{id}/enabled`
 */
type PutV1AdminVariantsByIdEnabledRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/variants/{id}/enabled', 'data', 'id', string, false>
>;

/**
 * 接口 V03 设置规格启停 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/variants/{id}/enabled`
 */
const putV1AdminVariantsByIdEnabledRequestConfig: PutV1AdminVariantsByIdEnabledRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/variants/{id}/enabled',
	method: Method.PUT,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'putV1AdminVariantsByIdEnabled',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 V03 设置规格启停 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/variants/{id}/enabled`
 */
export const putV1AdminVariantsByIdEnabled = /*#__PURE__*/ (
	requestData: IPutV1AdminVariantsByIdEnabledReq,
	...args: UserRequestRestArgs
) => {
	return request<IPutV1AdminVariantsByIdEnabledRes>(prepare(putV1AdminVariantsByIdEnabledRequestConfig, requestData), ...args);
};

putV1AdminVariantsByIdEnabled.requestConfig = putV1AdminVariantsByIdEnabledRequestConfig;

/**
 * 接口 P05 设置商品上下架 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/products/{id}/status`
 */
export interface IPutV1AdminProductsByIdStatusReq {
	/**
	 * 目标状态，必填；active上架、inactive下架
	 */
	status: 'active' | 'inactive';
	/**
	 * 上次读取的UTC更新时间，必填
	 */
	expectedUpdatedAt: string;
	/**
	 * 商品ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 P05 设置商品上下架 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/products/{id}/status`
 */
export interface IPutV1AdminProductsByIdStatusRes {
	/**
	 * 商品ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类ID，非空十进制字符串
	 */
	categoryId?: string;
	/**
	 * 当前分类名称，非空
	 */
	categoryName?: string;
	/**
	 * 商品名称，非空
	 */
	name?: string;
	/**
	 * 主图URL，可空
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本描述，可空
	 */
	description?: string;
	/**
	 * 商品状态
	 */
	status?: 'draft' | 'active' | 'inactive';
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空
	 */
	updatedAt?: string;
	/**
	 * ID最小的启用规格ID，无启用规格时为null；售罄不切换
	 */
	defaultVariantId?: string;
	/**
	 * 全部规格，含停用项；按ID升序，非空数组
	 */
	variants?: {
		/**
		 * 规格ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 商品ID，非空十进制字符串
		 */
		productId?: string;
		/**
		 * 规格名称，非空
		 */
		name?: string;
		/**
		 * 单买价，正整数分
		 */
		priceCents?: number;
		/**
		 * 拼单价，可空；正整数分且不高于单买价
		 */
		groupPriceCents?: number;
		/**
		 * 是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数，只读
		 */
		onHandQuantity?: number;
		/**
		 * 占用，非负整数且不大于实存，只读
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用，只读
		 */
		availableQuantity?: number;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空；库存操作也可能更新
		 */
		updatedAt?: string;
	}[];
	/**
	 * 状态层面的动作提示；仍须对应权限及执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 P05 设置商品上下架 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/products/{id}/status`
 */
type PutV1AdminProductsByIdStatusRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/products/{id}/status', 'data', 'id', string, false>
>;

/**
 * 接口 P05 设置商品上下架 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/products/{id}/status`
 */
const putV1AdminProductsByIdStatusRequestConfig: PutV1AdminProductsByIdStatusRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products/{id}/status',
	method: Method.PUT,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'putV1AdminProductsByIdStatus',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 P05 设置商品上下架 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `PUT /v1/admin/products/{id}/status`
 */
export const putV1AdminProductsByIdStatus = /*#__PURE__*/ (
	requestData: IPutV1AdminProductsByIdStatusReq,
	...args: UserRequestRestArgs
) => {
	return request<IPutV1AdminProductsByIdStatusRes>(prepare(putV1AdminProductsByIdStatusRequestConfig, requestData), ...args);
};

putV1AdminProductsByIdStatus.requestConfig = putV1AdminProductsByIdStatusRequestConfig;

/**
 * 接口 P01 商品经营列表 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products`
 */
export interface IGetV1AdminProductsReq {
	/**
	 * 商品名称包含匹配，可省略，最多160字符
	 */
	name?: string;
	/**
	 * 分类ID，十进制正整数字符串，可省略
	 */
	categoryId?: string;
	/**
	 * 商品状态，可省略：draft、active、inactive
	 */
	status?: string;
	/**
	 * 页码，默认1
	 */
	page?: string;
	/**
	 * 每页1～50项，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 P01 商品经营列表 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products`
 */
export interface IGetV1AdminProductsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 商品ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 分类ID，非空十进制字符串
		 */
		categoryId?: string;
		/**
		 * 当前分类名称，非空
		 */
		categoryName?: string;
		/**
		 * 商品名称，非空
		 */
		name?: string;
		/**
		 * 主图URL，可空
		 */
		coverImageUrl?: string;
		/**
		 * 纯文本描述，可空
		 */
		description?: string;
		/**
		 * 商品状态
		 */
		status?: 'draft' | 'active' | 'inactive';
		/**
		 * 非负排序值
		 */
		sortOrder?: number;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 P01 商品经营列表 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products`
 */
type GetV1AdminProductsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/products',
		'data',
		string,
		'name' | 'categoryId' | 'status' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 P01 商品经营列表 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products`
 */
const getV1AdminProductsRequestConfig: GetV1AdminProductsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: [],
	queryNames: ['name', 'categoryId', 'status', 'page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminProducts',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 P01 商品经营列表 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products`
 */
export const getV1AdminProducts = /*#__PURE__*/ (requestData: IGetV1AdminProductsReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminProductsRes>(prepare(getV1AdminProductsRequestConfig, requestData), ...args);
};

getV1AdminProducts.requestConfig = getV1AdminProductsRequestConfig;

/**
 * 接口 P03 新增商品草稿 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products`
 */
export interface IPostV1AdminProductsReq {
	/**
	 * 所属分类ID，必填十进制正整数字符串
	 */
	categoryId: string;
	/**
	 * 商品名称，必填非空，最多160字符
	 */
	name: string;
	/**
	 * 单张商品主图URL，可空；上架前须提供有效图片URL
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本商品描述，可空，最多20000字符
	 */
	description?: string;
	/**
	 * 排序，必填非负整数
	 */
	sortOrder: number;
	/**
	 * 初始规格，可省略或null；最多50项，每项库存固定0
	 */
	variants?: {
		/**
		 * 规格名称，必填非空，最多120字符
		 */
		name: string;
		/**
		 * 单买价，必填正整数分
		 */
		priceCents: number;
		/**
		 * 拼单价，可空正整数分；不高于单买价，null使用单买价
		 */
		groupPriceCents?: number;
		/**
		 * 是否启用，必填
		 */
		enabled: boolean;
	}[];
}

/**
 * 接口 P03 新增商品草稿 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products`
 */
export interface IPostV1AdminProductsRes {
	/**
	 * 商品ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类ID，非空十进制字符串
	 */
	categoryId?: string;
	/**
	 * 当前分类名称，非空
	 */
	categoryName?: string;
	/**
	 * 商品名称，非空
	 */
	name?: string;
	/**
	 * 主图URL，可空
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本描述，可空
	 */
	description?: string;
	/**
	 * 商品状态
	 */
	status?: 'draft' | 'active' | 'inactive';
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空
	 */
	updatedAt?: string;
	/**
	 * ID最小的启用规格ID，无启用规格时为null；售罄不切换
	 */
	defaultVariantId?: string;
	/**
	 * 全部规格，含停用项；按ID升序，非空数组
	 */
	variants?: {
		/**
		 * 规格ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 商品ID，非空十进制字符串
		 */
		productId?: string;
		/**
		 * 规格名称，非空
		 */
		name?: string;
		/**
		 * 单买价，正整数分
		 */
		priceCents?: number;
		/**
		 * 拼单价，可空；正整数分且不高于单买价
		 */
		groupPriceCents?: number;
		/**
		 * 是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数，只读
		 */
		onHandQuantity?: number;
		/**
		 * 占用，非负整数且不大于实存，只读
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用，只读
		 */
		availableQuantity?: number;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空；库存操作也可能更新
		 */
		updatedAt?: string;
	}[];
	/**
	 * 状态层面的动作提示；仍须对应权限及执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 P03 新增商品草稿 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products`
 */
type PostV1AdminProductsRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/products', 'data', string, string, false>
>;

/**
 * 接口 P03 新增商品草稿 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products`
 */
const postV1AdminProductsRequestConfig: PostV1AdminProductsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminProducts',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 P03 新增商品草稿 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products`
 */
export const postV1AdminProducts = /*#__PURE__*/ (requestData: IPostV1AdminProductsReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AdminProductsRes>(prepare(postV1AdminProductsRequestConfig, requestData), ...args);
};

postV1AdminProducts.requestConfig = postV1AdminProductsRequestConfig;

/**
 * 接口 V01 新增零库存规格 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products/{productId}/variants`
 */
export interface IPostV1AdminProductsByProductIdVariantsReq {
	/**
	 * 规格名称，必填非空，最多120字符
	 */
	name: string;
	/**
	 * 单买价，必填正整数分
	 */
	priceCents: number;
	/**
	 * 拼单价，可空正整数分；不高于单买价，null使用单买价
	 */
	groupPriceCents?: number;
	/**
	 * 是否启用，必填
	 */
	enabled: boolean;
	/**
	 * 商品ID，正整数字符串
	 */
	productId: string;
}

/**
 * 接口 V01 新增零库存规格 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products/{productId}/variants`
 */
export interface IPostV1AdminProductsByProductIdVariantsRes {
	/**
	 * 规格ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 商品ID，非空十进制字符串
	 */
	productId?: string;
	/**
	 * 规格名称，非空
	 */
	name?: string;
	/**
	 * 单买价，正整数分
	 */
	priceCents?: number;
	/**
	 * 拼单价，可空；正整数分且不高于单买价
	 */
	groupPriceCents?: number;
	/**
	 * 是否启用
	 */
	enabled?: boolean;
	/**
	 * 实存，非负整数，只读
	 */
	onHandQuantity?: number;
	/**
	 * 占用，非负整数且不大于实存，只读
	 */
	reservedQuantity?: number;
	/**
	 * 可售，实存减占用，只读
	 */
	availableQuantity?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空；库存操作也可能更新
	 */
	updatedAt?: string;
}

/**
 * 接口 V01 新增零库存规格 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products/{productId}/variants`
 */
type PostV1AdminProductsByProductIdVariantsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/products/{productId}/variants',
		'data',
		'productId',
		string,
		false
	>
>;

/**
 * 接口 V01 新增零库存规格 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products/{productId}/variants`
 */
const postV1AdminProductsByProductIdVariantsRequestConfig: PostV1AdminProductsByProductIdVariantsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products/{productId}/variants',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['productId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminProductsByProductIdVariants',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 V01 新增零库存规格 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/products/{productId}/variants`
 */
export const postV1AdminProductsByProductIdVariants = /*#__PURE__*/ (
	requestData: IPostV1AdminProductsByProductIdVariantsReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminProductsByProductIdVariantsRes>(
		prepare(postV1AdminProductsByProductIdVariantsRequestConfig, requestData),
		...args
	);
};

postV1AdminProductsByProductIdVariants.requestConfig = postV1AdminProductsByProductIdVariantsRequestConfig;

/**
 * 接口 C01 分类经营列表 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/categories`
 */
export interface IGetV1AdminCategoriesReq {
	/**
	 * 分类名称包含匹配，可省略，最多160字符
	 */
	name?: string;
	/**
	 * 启用状态，可省略；true或false
	 */
	enabled?: string;
	/**
	 * 页码，从1开始，默认1
	 */
	page?: string;
	/**
	 * 每页1～50项，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 C01 分类经营列表 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/categories`
 */
export interface IGetV1AdminCategoriesRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 分类ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 分类名称，非空
		 */
		name?: string;
		/**
		 * 图标URL，可空
		 */
		iconUrl?: string;
		/**
		 * 非负排序值
		 */
		sortOrder?: number;
		/**
		 * 是否启用
		 */
		enabled?: boolean;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空；更新时原样回传
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 C01 分类经营列表 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/categories`
 */
type GetV1AdminCategoriesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/categories',
		'data',
		string,
		'name' | 'enabled' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 C01 分类经营列表 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/categories`
 */
const getV1AdminCategoriesRequestConfig: GetV1AdminCategoriesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/categories',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: [],
	queryNames: ['name', 'enabled', 'page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminCategories',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 C01 分类经营列表 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/categories`
 */
export const getV1AdminCategories = /*#__PURE__*/ (requestData: IGetV1AdminCategoriesReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminCategoriesRes>(prepare(getV1AdminCategoriesRequestConfig, requestData), ...args);
};

getV1AdminCategories.requestConfig = getV1AdminCategoriesRequestConfig;

/**
 * 接口 C02 新增分类 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/categories`
 */
export interface IPostV1AdminCategoriesReq {
	/**
	 * 分类名称，必填非空，最多64字符
	 */
	name: string;
	/**
	 * 分类图标URL，可空；公开图片路径或HTTP(S) URL
	 */
	iconUrl?: string;
	/**
	 * 排序，必填非负整数，越小越靠前
	 */
	sortOrder: number;
	/**
	 * 是否启用，必填
	 */
	enabled: boolean;
}

/**
 * 接口 C02 新增分类 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/categories`
 */
export interface IPostV1AdminCategoriesRes {
	/**
	 * 分类ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类名称，非空
	 */
	name?: string;
	/**
	 * 图标URL，可空
	 */
	iconUrl?: string;
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * 是否启用
	 */
	enabled?: boolean;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空；更新时原样回传
	 */
	updatedAt?: string;
}

/**
 * 接口 C02 新增分类 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/categories`
 */
type PostV1AdminCategoriesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/categories', 'data', string, string, false>
>;

/**
 * 接口 C02 新增分类 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/categories`
 */
const postV1AdminCategoriesRequestConfig: PostV1AdminCategoriesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/categories',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminCategories',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 C02 新增分类 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `POST /v1/admin/categories`
 */
export const postV1AdminCategories = /*#__PURE__*/ (requestData: IPostV1AdminCategoriesReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AdminCategoriesRes>(prepare(postV1AdminCategoriesRequestConfig, requestData), ...args);
};

postV1AdminCategories.requestConfig = postV1AdminCategoriesRequestConfig;

/**
 * 接口 V02 修改规格名称和价格 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/variants/{id}`
 */
export interface IPatchV1AdminVariantsByIdReq {
	/**
	 * 规格名称，必填非空，最多120字符
	 */
	name: string;
	/**
	 * 单买价，必填正整数分
	 */
	priceCents: number;
	/**
	 * 拼单价，可空正整数分且不高于单买价；null或省略清除
	 */
	groupPriceCents?: number;
	/**
	 * 上次读取的规格UTC更新时间，必填
	 */
	expectedUpdatedAt: string;
	/**
	 * 规格ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 V02 修改规格名称和价格 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/variants/{id}`
 */
export interface IPatchV1AdminVariantsByIdRes {
	/**
	 * 规格ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 商品ID，非空十进制字符串
	 */
	productId?: string;
	/**
	 * 规格名称，非空
	 */
	name?: string;
	/**
	 * 单买价，正整数分
	 */
	priceCents?: number;
	/**
	 * 拼单价，可空；正整数分且不高于单买价
	 */
	groupPriceCents?: number;
	/**
	 * 是否启用
	 */
	enabled?: boolean;
	/**
	 * 实存，非负整数，只读
	 */
	onHandQuantity?: number;
	/**
	 * 占用，非负整数且不大于实存，只读
	 */
	reservedQuantity?: number;
	/**
	 * 可售，实存减占用，只读
	 */
	availableQuantity?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空；库存操作也可能更新
	 */
	updatedAt?: string;
}

/**
 * 接口 V02 修改规格名称和价格 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/variants/{id}`
 */
type PatchV1AdminVariantsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/variants/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 V02 修改规格名称和价格 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/variants/{id}`
 */
const patchV1AdminVariantsByIdRequestConfig: PatchV1AdminVariantsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/variants/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1AdminVariantsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 V02 修改规格名称和价格 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/variants/{id}`
 */
export const patchV1AdminVariantsById = /*#__PURE__*/ (
	requestData: IPatchV1AdminVariantsByIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPatchV1AdminVariantsByIdRes>(prepare(patchV1AdminVariantsByIdRequestConfig, requestData), ...args);
};

patchV1AdminVariantsById.requestConfig = patchV1AdminVariantsByIdRequestConfig;

/**
 * 接口 P02 商品经营详情 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products/{id}`
 */
export interface IGetV1AdminProductsByIdReq {
	/**
	 * 商品ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 P02 商品经营详情 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products/{id}`
 */
export interface IGetV1AdminProductsByIdRes {
	/**
	 * 商品ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类ID，非空十进制字符串
	 */
	categoryId?: string;
	/**
	 * 当前分类名称，非空
	 */
	categoryName?: string;
	/**
	 * 商品名称，非空
	 */
	name?: string;
	/**
	 * 主图URL，可空
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本描述，可空
	 */
	description?: string;
	/**
	 * 商品状态
	 */
	status?: 'draft' | 'active' | 'inactive';
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空
	 */
	updatedAt?: string;
	/**
	 * ID最小的启用规格ID，无启用规格时为null；售罄不切换
	 */
	defaultVariantId?: string;
	/**
	 * 全部规格，含停用项；按ID升序，非空数组
	 */
	variants?: {
		/**
		 * 规格ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 商品ID，非空十进制字符串
		 */
		productId?: string;
		/**
		 * 规格名称，非空
		 */
		name?: string;
		/**
		 * 单买价，正整数分
		 */
		priceCents?: number;
		/**
		 * 拼单价，可空；正整数分且不高于单买价
		 */
		groupPriceCents?: number;
		/**
		 * 是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数，只读
		 */
		onHandQuantity?: number;
		/**
		 * 占用，非负整数且不大于实存，只读
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用，只读
		 */
		availableQuantity?: number;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空；库存操作也可能更新
		 */
		updatedAt?: string;
	}[];
	/**
	 * 状态层面的动作提示；仍须对应权限及执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 P02 商品经营详情 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products/{id}`
 */
type GetV1AdminProductsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/products/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 P02 商品经营详情 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products/{id}`
 */
const getV1AdminProductsByIdRequestConfig: GetV1AdminProductsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminProductsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 P02 商品经营详情 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `GET /v1/admin/products/{id}`
 */
export const getV1AdminProductsById = /*#__PURE__*/ (requestData: IGetV1AdminProductsByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminProductsByIdRes>(prepare(getV1AdminProductsByIdRequestConfig, requestData), ...args);
};

getV1AdminProductsById.requestConfig = getV1AdminProductsByIdRequestConfig;

/**
 * 接口 P04 修改商品资料 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/products/{id}`
 */
export interface IPatchV1AdminProductsByIdReq {
	/**
	 * 所属分类ID，必填十进制正整数字符串
	 */
	categoryId: string;
	/**
	 * 商品名称，必填非空，最多160字符
	 */
	name: string;
	/**
	 * 单张主图URL，可空；null或省略清除，已上架商品必须有效
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本描述，可空；null或省略清除，最多20000字符
	 */
	description?: string;
	/**
	 * 排序，必填非负整数
	 */
	sortOrder: number;
	/**
	 * 上次读取的UTC更新时间，必填，须原样回传
	 */
	expectedUpdatedAt: string;
	/**
	 * 商品ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 P04 修改商品资料 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/products/{id}`
 */
export interface IPatchV1AdminProductsByIdRes {
	/**
	 * 商品ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类ID，非空十进制字符串
	 */
	categoryId?: string;
	/**
	 * 当前分类名称，非空
	 */
	categoryName?: string;
	/**
	 * 商品名称，非空
	 */
	name?: string;
	/**
	 * 主图URL，可空
	 */
	coverImageUrl?: string;
	/**
	 * 纯文本描述，可空
	 */
	description?: string;
	/**
	 * 商品状态
	 */
	status?: 'draft' | 'active' | 'inactive';
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空
	 */
	updatedAt?: string;
	/**
	 * ID最小的启用规格ID，无启用规格时为null；售罄不切换
	 */
	defaultVariantId?: string;
	/**
	 * 全部规格，含停用项；按ID升序，非空数组
	 */
	variants?: {
		/**
		 * 规格ID，非空十进制字符串
		 */
		id?: string;
		/**
		 * 商品ID，非空十进制字符串
		 */
		productId?: string;
		/**
		 * 规格名称，非空
		 */
		name?: string;
		/**
		 * 单买价，正整数分
		 */
		priceCents?: number;
		/**
		 * 拼单价，可空；正整数分且不高于单买价
		 */
		groupPriceCents?: number;
		/**
		 * 是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数，只读
		 */
		onHandQuantity?: number;
		/**
		 * 占用，非负整数且不大于实存，只读
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用，只读
		 */
		availableQuantity?: number;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空；库存操作也可能更新
		 */
		updatedAt?: string;
	}[];
	/**
	 * 状态层面的动作提示；仍须对应权限及执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 P04 修改商品资料 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/products/{id}`
 */
type PatchV1AdminProductsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/products/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 P04 修改商品资料 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/products/{id}`
 */
const patchV1AdminProductsByIdRequestConfig: PatchV1AdminProductsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/products/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1AdminProductsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 P04 修改商品资料 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/products/{id}`
 */
export const patchV1AdminProductsById = /*#__PURE__*/ (
	requestData: IPatchV1AdminProductsByIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPatchV1AdminProductsByIdRes>(prepare(patchV1AdminProductsByIdRequestConfig, requestData), ...args);
};

patchV1AdminProductsById.requestConfig = patchV1AdminProductsByIdRequestConfig;

/**
 * 接口 C03 修改分类资料和启停 的 **请求类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/categories/{id}`
 */
export interface IPatchV1AdminCategoriesByIdReq {
	/**
	 * 分类名称，必填非空，最多64字符
	 */
	name: string;
	/**
	 * 分类图标URL，可空；null或省略清除图标
	 */
	iconUrl?: string;
	/**
	 * 排序，必填非负整数
	 */
	sortOrder: number;
	/**
	 * 是否启用，必填；停用不删除历史引用
	 */
	enabled: boolean;
	/**
	 * 上次读取的UTC更新时间，必填，须原样回传
	 */
	expectedUpdatedAt: string;
	/**
	 * 分类ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 C03 修改分类资料和启停 的 **返回类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/categories/{id}`
 */
export interface IPatchV1AdminCategoriesByIdRes {
	/**
	 * 分类ID，非空十进制字符串
	 */
	id?: string;
	/**
	 * 分类名称，非空
	 */
	name?: string;
	/**
	 * 图标URL，可空
	 */
	iconUrl?: string;
	/**
	 * 非负排序值
	 */
	sortOrder?: number;
	/**
	 * 是否启用
	 */
	enabled?: boolean;
	/**
	 * UTC创建时间，非空
	 */
	createdAt?: string;
	/**
	 * UTC更新时间，非空；更新时原样回传
	 */
	updatedAt?: string;
}

/**
 * 接口 C03 修改分类资料和启停 的 **请求配置的类型**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/categories/{id}`
 */
type PatchV1AdminCategoriesByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/categories/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 C03 修改分类资料和启停 的 **请求配置**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/categories/{id}`
 */
const patchV1AdminCategoriesByIdRequestConfig: PatchV1AdminCategoriesByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_4,
	devUrl: devUrl_0_0_0_4,
	prodUrl: prodUrl_0_0_0_4,
	path: '/v1/admin/categories/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_4,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1AdminCategoriesById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 C03 修改分类资料和启停 的 **请求函数**
 *
 * @分类 经营商品目录
 * @请求头 `PATCH /v1/admin/categories/{id}`
 */
export const patchV1AdminCategoriesById = /*#__PURE__*/ (
	requestData: IPatchV1AdminCategoriesByIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPatchV1AdminCategoriesByIdRes>(prepare(patchV1AdminCategoriesByIdRequestConfig, requestData), ...args);
};

patchV1AdminCategoriesById.requestConfig = patchV1AdminCategoriesByIdRequestConfig;

const mockUrl_0_0_0_5 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_5 = '' as any;
const prodUrl_0_0_0_5 = '' as any;
const dataKey_0_0_0_5 = 'data' as any;

/**
 * 接口 R03 审核原退款申请 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/review`
 */
export interface IPostV1AdminRefundRequestsByIdReviewReq {
	/**
	 * 审核决定，必填approve或reject
	 */
	decision: string;
	/**
	 * 审核备注，最多500字符，可空；reject必须非空白
	 */
	note?: string;
	/**
	 * 是否确认中止正在履约，必填；批准履约中原收款退款时须true
	 */
	stopFulfilment: boolean;
	/**
	 * 退款申请ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 R03 审核原退款申请 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/review`
 */
export interface IPostV1AdminRefundRequestsByIdReviewRes {
	/**
	 * 退款申请及原始审核事实
	 */
	request?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，正整数字符串
		 */
		orderId?: string;
		/**
		 * 原支付ID，正整数字符串
		 */
		paymentId?: string;
		/**
		 * 原支付付款客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 申请客户ID，系统申请时可空
		 */
		requestedByCustomerId?: string;
		/**
		 * 来源customer/system
		 */
		source?: string;
		/**
		 * 原申请原因，非空，最多500字符
		 */
		reason?: string;
		/**
		 * 原申请金额，只读正整数分
		 */
		amountCents?: number;
		/**
		 * 该申请渠道成功退款累计，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * pending_review/approved/processing/succeeded/rejected/failed
		 */
		status?: string;
		/**
		 * 原审核备注，可空
		 */
		reviewNote?: string;
		/**
		 * 原审核处理人，如admin:ID/system，可空
		 */
		handledBy?: string;
		/**
		 * UTC原审核时间，可空
		 */
		reviewedAt?: string;
		/**
		 * UTC申请时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	};
	/**
	 * 支付事实和持久可信来源；金额整数分，时间UTC
	 */
	payment?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 订单独立生命周期状态
	 */
	orderLifecycleStatus?: string;
	delivery?: {
		/**
		 * preparing/delivering/delivered/stopped
		 */
		status?: string;
		/**
		 * UTC开始配送时间，可空
		 */
		startedAt?: string;
		/**
		 * UTC送达时间，可空
		 */
		deliveredAt?: string;
		/**
		 * UTC停止配送时间，可空
		 */
		stoppedAt?: string;
	};
	/**
	 * 渠道退款白名单流水，按ID升序，非空数组
	 */
	transactions?: {
		/**
		 * 渠道退款记录ID，正整数字符串
		 */
		id?: string;
		/**
		 * 原商户退款号，非空
		 */
		merchantRefundNo?: string;
		/**
		 * 渠道退款号，可空
		 */
		providerRefundNo?: string;
		/**
		 * 原路渠道wechat/alipay
		 */
		provider?: string;
		/**
		 * 原渠道单号创建来源：admin:ID/system:refund-reconciliation，旧行system:legacy
		 */
		initiatedBy?: string;
		/**
		 * 请求退款金额，正整数分
		 */
		amountCents?: number;
		/**
		 * created/processing/succeeded/failed
		 */
		status?: string;
		/**
		 * 白名单失败标识，可空，不包含渠道原文
		 */
		failureCode?: string;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
		/**
		 * UTC渠道确认成功时间，可空
		 */
		succeededAt?: string;
	}[];
	/**
	 * 状态动作提示approve/reject/execute，仍须权限与执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 R03 审核原退款申请 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/review`
 */
type PostV1AdminRefundRequestsByIdReviewRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/refund-requests/{id}/review', 'data', 'id', string, false>
>;

/**
 * 接口 R03 审核原退款申请 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/review`
 */
const postV1AdminRefundRequestsByIdReviewRequestConfig: PostV1AdminRefundRequestsByIdReviewRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/refund-requests/{id}/review',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminRefundRequestsByIdReview',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 R03 审核原退款申请 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/review`
 */
export const postV1AdminRefundRequestsByIdReview = /*#__PURE__*/ (
	requestData: IPostV1AdminRefundRequestsByIdReviewReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminRefundRequestsByIdReviewRes>(
		prepare(postV1AdminRefundRequestsByIdReviewRequestConfig, requestData),
		...args
	);
};

postV1AdminRefundRequestsByIdReview.requestConfig = postV1AdminRefundRequestsByIdReviewRequestConfig;

/**
 * 接口 R04 触发或核验原退款 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/execute`
 */
export interface IPostV1AdminRefundRequestsByIdExecuteReq {
	/**
	 * 退款申请ID，正整数字符串
	 */
	id: string;
	[k: string]: unknown;
}

/**
 * 接口 R04 触发或核验原退款 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/execute`
 */
export interface IPostV1AdminRefundRequestsByIdExecuteRes {
	/**
	 * 退款申请及原始审核事实
	 */
	request?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，正整数字符串
		 */
		orderId?: string;
		/**
		 * 原支付ID，正整数字符串
		 */
		paymentId?: string;
		/**
		 * 原支付付款客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 申请客户ID，系统申请时可空
		 */
		requestedByCustomerId?: string;
		/**
		 * 来源customer/system
		 */
		source?: string;
		/**
		 * 原申请原因，非空，最多500字符
		 */
		reason?: string;
		/**
		 * 原申请金额，只读正整数分
		 */
		amountCents?: number;
		/**
		 * 该申请渠道成功退款累计，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * pending_review/approved/processing/succeeded/rejected/failed
		 */
		status?: string;
		/**
		 * 原审核备注，可空
		 */
		reviewNote?: string;
		/**
		 * 原审核处理人，如admin:ID/system，可空
		 */
		handledBy?: string;
		/**
		 * UTC原审核时间，可空
		 */
		reviewedAt?: string;
		/**
		 * UTC申请时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	};
	/**
	 * 支付事实和持久可信来源；金额整数分，时间UTC
	 */
	payment?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 订单独立生命周期状态
	 */
	orderLifecycleStatus?: string;
	delivery?: {
		/**
		 * preparing/delivering/delivered/stopped
		 */
		status?: string;
		/**
		 * UTC开始配送时间，可空
		 */
		startedAt?: string;
		/**
		 * UTC送达时间，可空
		 */
		deliveredAt?: string;
		/**
		 * UTC停止配送时间，可空
		 */
		stoppedAt?: string;
	};
	/**
	 * 渠道退款白名单流水，按ID升序，非空数组
	 */
	transactions?: {
		/**
		 * 渠道退款记录ID，正整数字符串
		 */
		id?: string;
		/**
		 * 原商户退款号，非空
		 */
		merchantRefundNo?: string;
		/**
		 * 渠道退款号，可空
		 */
		providerRefundNo?: string;
		/**
		 * 原路渠道wechat/alipay
		 */
		provider?: string;
		/**
		 * 原渠道单号创建来源：admin:ID/system:refund-reconciliation，旧行system:legacy
		 */
		initiatedBy?: string;
		/**
		 * 请求退款金额，正整数分
		 */
		amountCents?: number;
		/**
		 * created/processing/succeeded/failed
		 */
		status?: string;
		/**
		 * 白名单失败标识，可空，不包含渠道原文
		 */
		failureCode?: string;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
		/**
		 * UTC渠道确认成功时间，可空
		 */
		succeededAt?: string;
	}[];
	/**
	 * 状态动作提示approve/reject/execute，仍须权限与执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 R04 触发或核验原退款 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/execute`
 */
type PostV1AdminRefundRequestsByIdExecuteRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/refund-requests/{id}/execute', 'data', 'id', string, false>
>;

/**
 * 接口 R04 触发或核验原退款 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/execute`
 */
const postV1AdminRefundRequestsByIdExecuteRequestConfig: PostV1AdminRefundRequestsByIdExecuteRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/refund-requests/{id}/execute',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminRefundRequestsByIdExecute',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 R04 触发或核验原退款 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/refund-requests/{id}/execute`
 */
export const postV1AdminRefundRequestsByIdExecute = /*#__PURE__*/ (
	requestData: IPostV1AdminRefundRequestsByIdExecuteReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminRefundRequestsByIdExecuteRes>(
		prepare(postV1AdminRefundRequestsByIdExecuteRequestConfig, requestData),
		...args
	);
};

postV1AdminRefundRequestsByIdExecute.requestConfig = postV1AdminRefundRequestsByIdExecuteRequestConfig;

/**
 * 接口 F03 服务端核验原支付 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/payments/{id}/reconcile`
 */
export interface IPostV1AdminPaymentsByIdReconcileReq {
	/**
	 * 支付ID，正整数字符串
	 */
	id: string;
	[k: string]: unknown;
}

/**
 * 接口 F03 服务端核验原支付 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/payments/{id}/reconcile`
 */
export interface IPostV1AdminPaymentsByIdReconcileRes {
	/**
	 * 支付事实和持久可信来源；金额整数分，时间UTC
	 */
	payment?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 关联退款申请摘要，非空数组，最新最多100条
	 */
	refundRequests?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * customer/system
		 */
		source?: string;
		/**
		 * 退款申请状态
		 */
		status?: string;
		/**
		 * 只读申请金额，正整数分
		 */
		amountCents?: number;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
	}[];
	/**
	 * 受控来源/异常说明，可空
	 */
	safetyNote?: string;
	/**
	 * 状态动作提示，reconcile；仍须对应权限
	 */
	allowedActions?: string[];
}

/**
 * 接口 F03 服务端核验原支付 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/payments/{id}/reconcile`
 */
type PostV1AdminPaymentsByIdReconcileRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/payments/{id}/reconcile', 'data', 'id', string, false>
>;

/**
 * 接口 F03 服务端核验原支付 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/payments/{id}/reconcile`
 */
const postV1AdminPaymentsByIdReconcileRequestConfig: PostV1AdminPaymentsByIdReconcileRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/payments/{id}/reconcile',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminPaymentsByIdReconcile',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 F03 服务端核验原支付 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `POST /v1/admin/payments/{id}/reconcile`
 */
export const postV1AdminPaymentsByIdReconcile = /*#__PURE__*/ (
	requestData: IPostV1AdminPaymentsByIdReconcileReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminPaymentsByIdReconcileRes>(
		prepare(postV1AdminPaymentsByIdReconcileRequestConfig, requestData),
		...args
	);
};

postV1AdminPaymentsByIdReconcile.requestConfig = postV1AdminPaymentsByIdReconcileRequestConfig;

/**
 * 接口 R01 退款申请列表 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests`
 */
export interface IGetV1AdminRefundRequestsReq {
	/**
	 * 精确申请ID，可省略
	 */
	id?: string;
	/**
	 * 订单ID，可省略
	 */
	orderId?: string;
	/**
	 * 原付款客户ID，可省略
	 */
	customerId?: string;
	/**
	 * customer/system，可省略
	 */
	source?: string;
	/**
	 * pending_review/approved/processing/succeeded/rejected/failed，可省略
	 */
	status?: string;
	/**
	 * UTC创建时间下界，可省略
	 */
	createdFrom?: string;
	/**
	 * UTC创建时间上界，可省略
	 */
	createdTo?: string;
	/**
	 * 页码从1开始，默认1
	 */
	page?: string;
	/**
	 * 每页1～50，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 R01 退款申请列表 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests`
 */
export interface IGetV1AdminRefundRequestsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，正整数字符串
		 */
		orderId?: string;
		/**
		 * 原支付ID，正整数字符串
		 */
		paymentId?: string;
		/**
		 * 原支付付款客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 申请客户ID，系统申请时可空
		 */
		requestedByCustomerId?: string;
		/**
		 * 来源customer/system
		 */
		source?: string;
		/**
		 * 原申请原因，非空，最多500字符
		 */
		reason?: string;
		/**
		 * 原申请金额，只读正整数分
		 */
		amountCents?: number;
		/**
		 * 该申请渠道成功退款累计，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * pending_review/approved/processing/succeeded/rejected/failed
		 */
		status?: string;
		/**
		 * 原审核备注，可空
		 */
		reviewNote?: string;
		/**
		 * 原审核处理人，如admin:ID/system，可空
		 */
		handledBy?: string;
		/**
		 * UTC原审核时间，可空
		 */
		reviewedAt?: string;
		/**
		 * UTC申请时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 R01 退款申请列表 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests`
 */
type GetV1AdminRefundRequestsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/refund-requests',
		'data',
		string,
		'id' | 'orderId' | 'customerId' | 'source' | 'status' | 'createdFrom' | 'createdTo' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 R01 退款申请列表 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests`
 */
const getV1AdminRefundRequestsRequestConfig: GetV1AdminRefundRequestsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/refund-requests',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: [],
	queryNames: ['id', 'orderId', 'customerId', 'source', 'status', 'createdFrom', 'createdTo', 'page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminRefundRequests',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 R01 退款申请列表 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests`
 */
export const getV1AdminRefundRequests = /*#__PURE__*/ (
	requestData: IGetV1AdminRefundRequestsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminRefundRequestsRes>(prepare(getV1AdminRefundRequestsRequestConfig, requestData), ...args);
};

getV1AdminRefundRequests.requestConfig = getV1AdminRefundRequestsRequestConfig;

/**
 * 接口 R02 退款经营详情 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests/{id}`
 */
export interface IGetV1AdminRefundRequestsByIdReq {
	/**
	 * 退款申请ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 R02 退款经营详情 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests/{id}`
 */
export interface IGetV1AdminRefundRequestsByIdRes {
	/**
	 * 退款申请及原始审核事实
	 */
	request?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，正整数字符串
		 */
		orderId?: string;
		/**
		 * 原支付ID，正整数字符串
		 */
		paymentId?: string;
		/**
		 * 原支付付款客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 申请客户ID，系统申请时可空
		 */
		requestedByCustomerId?: string;
		/**
		 * 来源customer/system
		 */
		source?: string;
		/**
		 * 原申请原因，非空，最多500字符
		 */
		reason?: string;
		/**
		 * 原申请金额，只读正整数分
		 */
		amountCents?: number;
		/**
		 * 该申请渠道成功退款累计，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * pending_review/approved/processing/succeeded/rejected/failed
		 */
		status?: string;
		/**
		 * 原审核备注，可空
		 */
		reviewNote?: string;
		/**
		 * 原审核处理人，如admin:ID/system，可空
		 */
		handledBy?: string;
		/**
		 * UTC原审核时间，可空
		 */
		reviewedAt?: string;
		/**
		 * UTC申请时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	};
	/**
	 * 支付事实和持久可信来源；金额整数分，时间UTC
	 */
	payment?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 订单独立生命周期状态
	 */
	orderLifecycleStatus?: string;
	delivery?: {
		/**
		 * preparing/delivering/delivered/stopped
		 */
		status?: string;
		/**
		 * UTC开始配送时间，可空
		 */
		startedAt?: string;
		/**
		 * UTC送达时间，可空
		 */
		deliveredAt?: string;
		/**
		 * UTC停止配送时间，可空
		 */
		stoppedAt?: string;
	};
	/**
	 * 渠道退款白名单流水，按ID升序，非空数组
	 */
	transactions?: {
		/**
		 * 渠道退款记录ID，正整数字符串
		 */
		id?: string;
		/**
		 * 原商户退款号，非空
		 */
		merchantRefundNo?: string;
		/**
		 * 渠道退款号，可空
		 */
		providerRefundNo?: string;
		/**
		 * 原路渠道wechat/alipay
		 */
		provider?: string;
		/**
		 * 原渠道单号创建来源：admin:ID/system:refund-reconciliation，旧行system:legacy
		 */
		initiatedBy?: string;
		/**
		 * 请求退款金额，正整数分
		 */
		amountCents?: number;
		/**
		 * created/processing/succeeded/failed
		 */
		status?: string;
		/**
		 * 白名单失败标识，可空，不包含渠道原文
		 */
		failureCode?: string;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
		/**
		 * UTC渠道确认成功时间，可空
		 */
		succeededAt?: string;
	}[];
	/**
	 * 状态动作提示approve/reject/execute，仍须权限与执行时校验
	 */
	allowedActions?: string[];
}

/**
 * 接口 R02 退款经营详情 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests/{id}`
 */
type GetV1AdminRefundRequestsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/refund-requests/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 R02 退款经营详情 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests/{id}`
 */
const getV1AdminRefundRequestsByIdRequestConfig: GetV1AdminRefundRequestsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/refund-requests/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminRefundRequestsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 R02 退款经营详情 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/refund-requests/{id}`
 */
export const getV1AdminRefundRequestsById = /*#__PURE__*/ (
	requestData: IGetV1AdminRefundRequestsByIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminRefundRequestsByIdRes>(prepare(getV1AdminRefundRequestsByIdRequestConfig, requestData), ...args);
};

getV1AdminRefundRequestsById.requestConfig = getV1AdminRefundRequestsByIdRequestConfig;

/**
 * 接口 F01 支付经营列表 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments`
 */
export interface IGetV1AdminPaymentsReq {
	/**
	 * 订单ID，可省略
	 */
	orderId?: string;
	/**
	 * 原商户支付号精确匹配，最多64字符，可省略
	 */
	merchantPaymentNo?: string;
	/**
	 * wechat/alipay，可省略
	 */
	provider?: string;
	/**
	 * created/processing/succeeded/closed，可省略
	 */
	status?: string;
	/**
	 * simulated/real/unverified，可省略
	 */
	fundingSource?: string;
	/**
	 * UTC创建时间下界，可省略
	 */
	createdFrom?: string;
	/**
	 * UTC创建时间上界，可省略
	 */
	createdTo?: string;
	/**
	 * 页码从1开始，默认1
	 */
	page?: string;
	/**
	 * 每页1～50，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 F01 支付经营列表 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments`
 */
export interface IGetV1AdminPaymentsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 F01 支付经营列表 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments`
 */
type GetV1AdminPaymentsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/payments',
		'data',
		string,
		'orderId' | 'merchantPaymentNo' | 'provider' | 'status' | 'fundingSource' | 'createdFrom' | 'createdTo' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 F01 支付经营列表 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments`
 */
const getV1AdminPaymentsRequestConfig: GetV1AdminPaymentsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/payments',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: [],
	queryNames: [
		'orderId',
		'merchantPaymentNo',
		'provider',
		'status',
		'fundingSource',
		'createdFrom',
		'createdTo',
		'page',
		'pageSize'
	],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminPayments',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 F01 支付经营列表 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments`
 */
export const getV1AdminPayments = /*#__PURE__*/ (requestData: IGetV1AdminPaymentsReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminPaymentsRes>(prepare(getV1AdminPaymentsRequestConfig, requestData), ...args);
};

getV1AdminPayments.requestConfig = getV1AdminPaymentsRequestConfig;

/**
 * 接口 F02 原支付经营详情 的 **请求类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments/{id}`
 */
export interface IGetV1AdminPaymentsByIdReq {
	/**
	 * 支付ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 F02 原支付经营详情 的 **返回类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments/{id}`
 */
export interface IGetV1AdminPaymentsByIdRes {
	/**
	 * 支付事实和持久可信来源；金额整数分，时间UTC
	 */
	payment?: {
		/**
		 * 支付ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 订单ID，非空正整数字符串
		 */
		orderId?: string;
		/**
		 * 付款客户ID，非空正整数字符串
		 */
		payerCustomerId?: string;
		/**
		 * 原商户支付号，非空
		 */
		merchantPaymentNo?: string;
		/**
		 * 渠道wechat或alipay
		 */
		provider?: string;
		/**
		 * wechat_h5/wechat_app/alipay_wap/alipay_app
		 */
		scene?: string;
		/**
		 * created/processing/succeeded/closed
		 */
		status?: string;
		/**
		 * 请求金额，正整数分
		 */
		requestedAmountCents?: number;
		/**
		 * 核验实收，非负整数分，可空
		 */
		receivedAmountCents?: number;
		/**
		 * 是否被订单认领用于履约
		 */
		accepted?: boolean;
		/**
		 * 渠道已核验成功退款总额，非负整数分
		 */
		refundedAmountCents?: number;
		/**
		 * created/processing渠道退款的金额合计，非负整数分
		 */
		inFlightRefundAmountCents?: number;
		/**
		 * 持久来源simulated/real/unverified；旧行不按单号推定
		 */
		fundingSource?: string;
		/**
		 * 渠道收款流水，可空
		 */
		providerTransactionNo?: string;
		/**
		 * UTC原支付到期时间，非空
		 */
		expiresAt?: string;
		/**
		 * UTC渠道成功时间，可空
		 */
		succeededAt?: string;
		/**
		 * UTC渠道关闭时间，可空
		 */
		closedAt?: string;
		/**
		 * UTC创建时间，非空
		 */
		createdAt?: string;
		/**
		 * UTC更新时间，非空
		 */
		updatedAt?: string;
	};
	/**
	 * 关联退款申请摘要，非空数组，最新最多100条
	 */
	refundRequests?: {
		/**
		 * 退款申请ID，正整数字符串
		 */
		id?: string;
		/**
		 * customer/system
		 */
		source?: string;
		/**
		 * 退款申请状态
		 */
		status?: string;
		/**
		 * 只读申请金额，正整数分
		 */
		amountCents?: number;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
	}[];
	/**
	 * 受控来源/异常说明，可空
	 */
	safetyNote?: string;
	/**
	 * 状态动作提示，reconcile；仍须对应权限
	 */
	allowedActions?: string[];
}

/**
 * 接口 F02 原支付经营详情 的 **请求配置的类型**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments/{id}`
 */
type GetV1AdminPaymentsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/payments/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 F02 原支付经营详情 的 **请求配置**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments/{id}`
 */
const getV1AdminPaymentsByIdRequestConfig: GetV1AdminPaymentsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_5,
	devUrl: devUrl_0_0_0_5,
	prodUrl: prodUrl_0_0_0_5,
	path: '/v1/admin/payments/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_5,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminPaymentsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 F02 原支付经营详情 的 **请求函数**
 *
 * @分类 经营售后与资金
 * @请求头 `GET /v1/admin/payments/{id}`
 */
export const getV1AdminPaymentsById = /*#__PURE__*/ (requestData: IGetV1AdminPaymentsByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminPaymentsByIdRes>(prepare(getV1AdminPaymentsByIdRequestConfig, requestData), ...args);
};

getV1AdminPaymentsById.requestConfig = getV1AdminPaymentsByIdRequestConfig;

const mockUrl_0_0_0_6 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_6 = '' as any;
const prodUrl_0_0_0_6 = '' as any;
const dataKey_0_0_0_6 = 'data' as any;

/**
 * 接口 G01 拼单经营列表 的 **请求类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups`
 */
export interface IGetV1AdminGroupsReq {
	/**
	 * 精确拼单ID，可省略
	 */
	id?: string;
	/**
	 * 发起客户ID，可省略
	 */
	ownerCustomerId?: string;
	/**
	 * open/locked/completed/expired/cancelled，可省略
	 */
	status?: string;
	/**
	 * UTC创建时间下界，可省略
	 */
	createdFrom?: string;
	/**
	 * UTC创建时间上界，可省略
	 */
	createdTo?: string;
	/**
	 * 页码默认1
	 */
	page?: string;
	/**
	 * 每页1～50，默认20
	 */
	pageSize?: string;
}

/**
 * 接口 G01 拼单经营列表 的 **返回类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups`
 */
export interface IGetV1AdminGroupsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 拼单ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 发起客户ID，非空正整数字符串
		 */
		ownerCustomerId?: string;
		/**
		 * open/locked/completed/expired/cancelled；completed表示认领付款
		 */
		status?: string;
		/**
		 * 最低人数快照，2～20
		 */
		minMembers?: number;
		/**
		 * 人数上限快照，不小于最低人数且不大于20
		 */
		maxMembers?: number;
		/**
		 * 尚未退出的成员数量，非负
		 */
		memberCount?: number;
		/**
		 * 关联订单ID，可空
		 */
		orderId?: string;
		/**
		 * UTC选购截止时间
		 */
		expiresAt?: string;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 G01 拼单经营列表 的 **请求配置的类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups`
 */
type GetV1AdminGroupsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/groups',
		'data',
		string,
		'id' | 'ownerCustomerId' | 'status' | 'createdFrom' | 'createdTo' | 'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 G01 拼单经营列表 的 **请求配置**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups`
 */
const getV1AdminGroupsRequestConfig: GetV1AdminGroupsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_6,
	devUrl: devUrl_0_0_0_6,
	prodUrl: prodUrl_0_0_0_6,
	path: '/v1/admin/groups',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_6,
	paramNames: [],
	queryNames: ['id', 'ownerCustomerId', 'status', 'createdFrom', 'createdTo', 'page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminGroups',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 G01 拼单经营列表 的 **请求函数**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups`
 */
export const getV1AdminGroups = /*#__PURE__*/ (requestData: IGetV1AdminGroupsReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminGroupsRes>(prepare(getV1AdminGroupsRequestConfig, requestData), ...args);
};

getV1AdminGroups.requestConfig = getV1AdminGroupsRequestConfig;

/**
 * 接口 G02 拼单经营详情 的 **请求类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups/{id}`
 */
export interface IGetV1AdminGroupsByIdReq {
	/**
	 * 拼单ID，正整数字符串
	 */
	id: string;
}

/**
 * 接口 G02 拼单经营详情 的 **返回类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups/{id}`
 */
export interface IGetV1AdminGroupsByIdRes {
	group?: {
		/**
		 * 拼单ID，非空正整数字符串
		 */
		id?: string;
		/**
		 * 发起客户ID，非空正整数字符串
		 */
		ownerCustomerId?: string;
		/**
		 * open/locked/completed/expired/cancelled；completed表示认领付款
		 */
		status?: string;
		/**
		 * 最低人数快照，2～20
		 */
		minMembers?: number;
		/**
		 * 人数上限快照，不小于最低人数且不大于20
		 */
		maxMembers?: number;
		/**
		 * 尚未退出的成员数量，非负
		 */
		memberCount?: number;
		/**
		 * 关联订单ID，可空
		 */
		orderId?: string;
		/**
		 * UTC选购截止时间
		 */
		expiresAt?: string;
		/**
		 * UTC创建时间
		 */
		createdAt?: string;
		/**
		 * UTC更新时间
		 */
		updatedAt?: string;
	};
	/**
	 * 清单版本，正整数字符串，只读
	 */
	version?: string;
	/**
	 * 原邀请码；仅group:invite:read额外授权时提供，否则JSON省略
	 */
	invitationCode?: string;
	shipping?: {
		/**
		 * 收货楼栋文字快照
		 */
		buildingName?: string;
		/**
		 * 房间文字快照，可空
		 */
		room?: string;
		/**
		 * 收货姓名快照
		 */
		recipientName?: string;
		/**
		 * 收货电话快照，与登录手机独立
		 */
		recipientPhone?: string;
	};
	/**
	 * 成员资料，按ID升序，最多100；可能包含退出成员
	 */
	members?: {
		/**
		 * 成员记录ID，正整数字符串
		 */
		id?: string;
		/**
		 * 客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 当前昵称
		 */
		nickname?: string;
		/**
		 * 登录手机，可空；无orders:privacy:read时脱敏
		 */
		phone?: string;
		/**
		 * UTC最近加入时间
		 */
		joinedAt?: string;
		/**
		 * UTC退出时间，未退出为空
		 */
		leftAt?: string;
	}[];
	/**
	 * 当前成员选购，按ID升序，最多1000
	 */
	items?: {
		/**
		 * 成员选购行ID，正整数字符串
		 */
		id?: string;
		/**
		 * 选购成员记录ID，正整数字符串
		 */
		memberId?: string;
		/**
		 * 选购客户ID，正整数字符串
		 */
		customerId?: string;
		/**
		 * 规格ID，正整数字符串
		 */
		variantId?: string;
		/**
		 * 选购数量，1～99
		 */
		quantity?: number;
		/**
		 * 当前商品名称；成交快照由关联订单读取
		 */
		productName?: string;
		/**
		 * 当前规格名称
		 */
		variantName?: string;
		/**
		 * 当前单买价，正整数分
		 */
		priceCents?: number;
		/**
		 * 当前拼单价，可空整数分
		 */
		groupPriceCents?: number;
	}[];
	/**
	 * 是否有超过100条的成员记录未包含
	 */
	membersTruncated?: boolean;
	/**
	 * 是否有超过1000条的选购行未包含
	 */
	itemsTruncated?: boolean;
}

/**
 * 接口 G02 拼单经营详情 的 **请求配置的类型**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups/{id}`
 */
type GetV1AdminGroupsByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/groups/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 G02 拼单经营详情 的 **请求配置**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups/{id}`
 */
const getV1AdminGroupsByIdRequestConfig: GetV1AdminGroupsByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_6,
	devUrl: devUrl_0_0_0_6,
	prodUrl: prodUrl_0_0_0_6,
	path: '/v1/admin/groups/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_6,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminGroupsById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 G02 拼单经营详情 的 **请求函数**
 *
 * @分类 经营拼单监控
 * @请求头 `GET /v1/admin/groups/{id}`
 */
export const getV1AdminGroupsById = /*#__PURE__*/ (requestData: IGetV1AdminGroupsByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminGroupsByIdRes>(prepare(getV1AdminGroupsByIdRequestConfig, requestData), ...args);
};

getV1AdminGroupsById.requestConfig = getV1AdminGroupsByIdRequestConfig;

const mockUrl_0_0_0_7 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_7 = '' as any;
const prodUrl_0_0_0_7 = '' as any;
const dataKey_0_0_0_7 = 'data' as any;

/**
 * 接口 退出登录 的 **请求类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/logout`
 */
export interface IPostV1AuthLogoutReq {}

/**
 * 接口 退出登录 的 **返回类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/logout`
 */
export interface IPostV1AuthLogoutRes {
	[k: string]: unknown;
}

/**
 * 接口 退出登录 的 **请求配置的类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/logout`
 */
type PostV1AuthLogoutRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/auth/logout', 'data', string, string, true>
>;

/**
 * 接口 退出登录 的 **请求配置**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/logout`
 */
const postV1AuthLogoutRequestConfig: PostV1AuthLogoutRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_7,
	devUrl: devUrl_0_0_0_7,
	prodUrl: prodUrl_0_0_0_7,
	path: '/v1/auth/logout',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_7,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AuthLogout',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 退出登录 的 **请求函数**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/logout`
 */
export const postV1AuthLogout = /*#__PURE__*/ (requestData?: IPostV1AuthLogoutReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AuthLogoutRes>(prepare(postV1AuthLogoutRequestConfig, requestData), ...args);
};

postV1AuthLogout.requestConfig = postV1AuthLogoutRequestConfig;

/**
 * 接口 账号登录 的 **请求类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/login`
 */
export interface IPostV1AuthLoginReq {
	/**
	 * 登录用户名
	 */
	username: string;
	/**
	 * 登录密码
	 */
	password: string;
}

/**
 * 接口 账号登录 的 **返回类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/login`
 */
export interface IPostV1AuthLoginRes {
	/**
	 * JWT 访问令牌，后续请求使用 Authorization: Bearer <token>
	 */
	token?: string;
	/**
	 * 是否首次登录
	 */
	initialPasswordFlag?: boolean;
}

/**
 * 接口 账号登录 的 **请求配置的类型**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/login`
 */
type PostV1AuthLoginRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/auth/login', 'data', string, string, false>
>;

/**
 * 接口 账号登录 的 **请求配置**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/login`
 */
const postV1AuthLoginRequestConfig: PostV1AuthLoginRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_7,
	devUrl: devUrl_0_0_0_7,
	prodUrl: prodUrl_0_0_0_7,
	path: '/v1/auth/login',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_7,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AuthLogin',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 账号登录 的 **请求函数**
 *
 * @分类 认证管理
 * @请求头 `POST /v1/auth/login`
 */
export const postV1AuthLogin = /*#__PURE__*/ (requestData: IPostV1AuthLoginReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AuthLoginRes>(prepare(postV1AuthLoginRequestConfig, requestData), ...args);
};

postV1AuthLogin.requestConfig = postV1AuthLoginRequestConfig;

const mockUrl_0_0_0_8 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_8 = '' as any;
const prodUrl_0_0_0_8 = '' as any;
const dataKey_0_0_0_8 = 'data' as any;

/**
 * 接口 分页查询角色 的 **请求类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles`
 */
export interface IGetV1RolesReq {
	/**
	 * 页码，从 1 开始
	 */
	page?: string;
	/**
	 * 每页条数，范围 1～100
	 */
	pageSize?: string;
	/**
	 * 角色名称或代码，模糊匹配
	 */
	name?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: string;
}

/**
 * 接口 分页查询角色 的 **返回类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles`
 */
export interface IGetV1RolesRes {
	/**
	 * 当前页的角色列表
	 */
	list?: {
		/**
		 * 角色数据库 ID
		 */
		id?: number;
		/**
		 * 唯一角色代码
		 */
		code?: string;
		/**
		 * 角色名称
		 */
		name?: string;
		/**
		 * 角色描述
		 */
		description?: string;
		/**
		 * 角色状态：0 禁用，1 启用
		 */
		status?: number;
		/**
		 * 已授权菜单的业务 ID 列表
		 */
		menuIds?: string[];
		/**
		 * 创建时间（UTC）
		 */
		createdAt?: string;
		/**
		 * 更新时间（UTC）
		 */
		updatedAt?: string;
	}[];
	/**
	 * 角色分页信息
	 */
	pagination?: {
		/**
		 * 当前页码，从 1 开始
		 */
		page?: number;
		/**
		 * 每页条数
		 */
		pageSize?: number;
		/**
		 * 符合条件的角色总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 分页查询角色 的 **请求配置的类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles`
 */
type GetV1RolesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/roles',
		'data',
		string,
		'page' | 'pageSize' | 'name' | 'status',
		false
	>
>;

/**
 * 接口 分页查询角色 的 **请求配置**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles`
 */
const getV1RolesRequestConfig: GetV1RolesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_8,
	devUrl: devUrl_0_0_0_8,
	prodUrl: prodUrl_0_0_0_8,
	path: '/v1/roles',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_8,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'name', 'status'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1Roles',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 分页查询角色 的 **请求函数**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles`
 */
export const getV1Roles = /*#__PURE__*/ (requestData: IGetV1RolesReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1RolesRes>(prepare(getV1RolesRequestConfig, requestData), ...args);
};

getV1Roles.requestConfig = getV1RolesRequestConfig;

/**
 * 接口 创建角色 的 **请求类型**
 *
 * @分类 角色管理
 * @请求头 `POST /v1/roles`
 */
export interface IPostV1RolesReq {
	/**
	 * 唯一角色代码，仅允许字母、数字、下划线及连字符
	 */
	code: string;
	/**
	 * 角色名称
	 */
	name: string;
	/**
	 * 角色描述，默认空字符串
	 */
	description?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 授权菜单的业务 ID 列表，默认为空列表
	 */
	menuIds?: string[];
}

/**
 * 接口 创建角色 的 **返回类型**
 *
 * @分类 角色管理
 * @请求头 `POST /v1/roles`
 */
export interface IPostV1RolesRes {
	/**
	 * 角色数据库 ID
	 */
	id?: number;
	/**
	 * 唯一角色代码
	 */
	code?: string;
	/**
	 * 角色名称
	 */
	name?: string;
	/**
	 * 角色描述
	 */
	description?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 已授权菜单的业务 ID 列表
	 */
	menuIds?: string[];
	/**
	 * 创建时间（UTC）
	 */
	createdAt?: string;
	/**
	 * 更新时间（UTC）
	 */
	updatedAt?: string;
}

/**
 * 接口 创建角色 的 **请求配置的类型**
 *
 * @分类 角色管理
 * @请求头 `POST /v1/roles`
 */
type PostV1RolesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/roles', 'data', string, string, false>
>;

/**
 * 接口 创建角色 的 **请求配置**
 *
 * @分类 角色管理
 * @请求头 `POST /v1/roles`
 */
const postV1RolesRequestConfig: PostV1RolesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_8,
	devUrl: devUrl_0_0_0_8,
	prodUrl: prodUrl_0_0_0_8,
	path: '/v1/roles',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_8,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1Roles',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 创建角色 的 **请求函数**
 *
 * @分类 角色管理
 * @请求头 `POST /v1/roles`
 */
export const postV1Roles = /*#__PURE__*/ (requestData: IPostV1RolesReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1RolesRes>(prepare(postV1RolesRequestConfig, requestData), ...args);
};

postV1Roles.requestConfig = postV1RolesRequestConfig;

/**
 * 接口 查询角色详情 的 **请求类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles/{id}`
 */
export interface IGetV1RolesByIdReq {
	/**
	 * 角色数据库 ID，正整数
	 */
	id: string;
}

/**
 * 接口 查询角色详情 的 **返回类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles/{id}`
 */
export interface IGetV1RolesByIdRes {
	/**
	 * 角色数据库 ID
	 */
	id?: number;
	/**
	 * 唯一角色代码
	 */
	code?: string;
	/**
	 * 角色名称
	 */
	name?: string;
	/**
	 * 角色描述
	 */
	description?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 已授权菜单的业务 ID 列表
	 */
	menuIds?: string[];
	/**
	 * 创建时间（UTC）
	 */
	createdAt?: string;
	/**
	 * 更新时间（UTC）
	 */
	updatedAt?: string;
}

/**
 * 接口 查询角色详情 的 **请求配置的类型**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles/{id}`
 */
type GetV1RolesByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/roles/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 查询角色详情 的 **请求配置**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles/{id}`
 */
const getV1RolesByIdRequestConfig: GetV1RolesByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_8,
	devUrl: devUrl_0_0_0_8,
	prodUrl: prodUrl_0_0_0_8,
	path: '/v1/roles/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_8,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1RolesById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 查询角色详情 的 **请求函数**
 *
 * @分类 角色管理
 * @请求头 `GET /v1/roles/{id}`
 */
export const getV1RolesById = /*#__PURE__*/ (requestData: IGetV1RolesByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1RolesByIdRes>(prepare(getV1RolesByIdRequestConfig, requestData), ...args);
};

getV1RolesById.requestConfig = getV1RolesByIdRequestConfig;

/**
 * 接口 删除角色 的 **请求类型**
 *
 * @分类 角色管理
 * @请求头 `DELETE /v1/roles/{id}`
 */
export interface IDeleteV1RolesByIdReq {
	/**
	 * 角色数据库 ID，正整数
	 */
	id: string;
}

/**
 * 接口 删除角色 的 **返回类型**
 *
 * @分类 角色管理
 * @请求头 `DELETE /v1/roles/{id}`
 */
export type IDeleteV1RolesByIdRes = any;

/**
 * 接口 删除角色 的 **请求配置的类型**
 *
 * @分类 角色管理
 * @请求头 `DELETE /v1/roles/{id}`
 */
type DeleteV1RolesByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/roles/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 删除角色 的 **请求配置**
 *
 * @分类 角色管理
 * @请求头 `DELETE /v1/roles/{id}`
 */
const deleteV1RolesByIdRequestConfig: DeleteV1RolesByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_8,
	devUrl: devUrl_0_0_0_8,
	prodUrl: prodUrl_0_0_0_8,
	path: '/v1/roles/{id}',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_8,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1RolesById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 删除角色 的 **请求函数**
 *
 * @分类 角色管理
 * @请求头 `DELETE /v1/roles/{id}`
 */
export const deleteV1RolesById = /*#__PURE__*/ (requestData: IDeleteV1RolesByIdReq, ...args: UserRequestRestArgs) => {
	return request<IDeleteV1RolesByIdRes>(prepare(deleteV1RolesByIdRequestConfig, requestData), ...args);
};

deleteV1RolesById.requestConfig = deleteV1RolesByIdRequestConfig;

/**
 * 接口 修改角色 的 **请求类型**
 *
 * @分类 角色管理
 * @请求头 `PATCH /v1/roles/{id}`
 */
export interface IPatchV1RolesByIdReq {
	/**
	 * 唯一角色代码，仅允许字母、数字、下划线及连字符
	 */
	code?: string;
	/**
	 * 角色名称
	 */
	name?: string;
	/**
	 * 角色描述
	 */
	description?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 替换角色菜单权限的业务 ID 列表，空列表表示清空
	 */
	menuIds?: string[];
	/**
	 * 角色数据库 ID，正整数
	 */
	id: string;
}

/**
 * 接口 修改角色 的 **返回类型**
 *
 * @分类 角色管理
 * @请求头 `PATCH /v1/roles/{id}`
 */
export interface IPatchV1RolesByIdRes {
	/**
	 * 角色数据库 ID
	 */
	id?: number;
	/**
	 * 唯一角色代码
	 */
	code?: string;
	/**
	 * 角色名称
	 */
	name?: string;
	/**
	 * 角色描述
	 */
	description?: string;
	/**
	 * 角色状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 已授权菜单的业务 ID 列表
	 */
	menuIds?: string[];
	/**
	 * 创建时间（UTC）
	 */
	createdAt?: string;
	/**
	 * 更新时间（UTC）
	 */
	updatedAt?: string;
}

/**
 * 接口 修改角色 的 **请求配置的类型**
 *
 * @分类 角色管理
 * @请求头 `PATCH /v1/roles/{id}`
 */
type PatchV1RolesByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/roles/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 修改角色 的 **请求配置**
 *
 * @分类 角色管理
 * @请求头 `PATCH /v1/roles/{id}`
 */
const patchV1RolesByIdRequestConfig: PatchV1RolesByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_8,
	devUrl: devUrl_0_0_0_8,
	prodUrl: prodUrl_0_0_0_8,
	path: '/v1/roles/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_8,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1RolesById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 修改角色 的 **请求函数**
 *
 * @分类 角色管理
 * @请求头 `PATCH /v1/roles/{id}`
 */
export const patchV1RolesById = /*#__PURE__*/ (requestData: IPatchV1RolesByIdReq, ...args: UserRequestRestArgs) => {
	return request<IPatchV1RolesByIdRes>(prepare(patchV1RolesByIdRequestConfig, requestData), ...args);
};

patchV1RolesById.requestConfig = patchV1RolesByIdRequestConfig;

const mockUrl_0_0_0_9 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_9 = '' as any;
const prodUrl_0_0_0_9 = '' as any;
const dataKey_0_0_0_9 = 'data' as any;

/**
 * 接口 D02 开始配送 的 **请求类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/start`
 */
export interface IPostV1AdminOrdersByOrderIdDeliveryStartReq {
	/**
	 * 配送联系人，1至80字符
	 */
	courierName: string;
	/**
	 * 配送电话，7至32字符且至少7个数字；允许空格+()-
	 */
	courierPhone: string;
	orderId: string;
}

/**
 * 接口 D02 开始配送 的 **返回类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/start`
 */
export interface IPostV1AdminOrdersByOrderIdDeliveryStartRes {
	id?: string;
	orderId?: string;
	status?: string;
	courierName?: string;
	courierPhone?: string;
	startedAt?: string;
	deliveredAt?: string;
	stoppedAt?: string;
	changed?: boolean;
}

/**
 * 接口 D02 开始配送 的 **请求配置的类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/start`
 */
type PostV1AdminOrdersByOrderIdDeliveryStartRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/orders/{orderId}/delivery/start',
		'data',
		'orderId',
		string,
		false
	>
>;

/**
 * 接口 D02 开始配送 的 **请求配置**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/start`
 */
const postV1AdminOrdersByOrderIdDeliveryStartRequestConfig: PostV1AdminOrdersByOrderIdDeliveryStartRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_9,
	devUrl: devUrl_0_0_0_9,
	prodUrl: prodUrl_0_0_0_9,
	path: '/v1/admin/orders/{orderId}/delivery/start',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_9,
	paramNames: ['orderId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminOrdersByOrderIdDeliveryStart',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 D02 开始配送 的 **请求函数**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/start`
 */
export const postV1AdminOrdersByOrderIdDeliveryStart = /*#__PURE__*/ (
	requestData: IPostV1AdminOrdersByOrderIdDeliveryStartReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminOrdersByOrderIdDeliveryStartRes>(
		prepare(postV1AdminOrdersByOrderIdDeliveryStartRequestConfig, requestData),
		...args
	);
};

postV1AdminOrdersByOrderIdDeliveryStart.requestConfig = postV1AdminOrdersByOrderIdDeliveryStartRequestConfig;

/**
 * 接口 D03 确认送达 的 **请求类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/complete`
 */
export interface IPostV1AdminOrdersByOrderIdDeliveryCompleteReq {
	orderId: string;
	[k: string]: unknown;
}

/**
 * 接口 D03 确认送达 的 **返回类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/complete`
 */
export interface IPostV1AdminOrdersByOrderIdDeliveryCompleteRes {
	id?: string;
	orderId?: string;
	status?: string;
	courierName?: string;
	courierPhone?: string;
	startedAt?: string;
	deliveredAt?: string;
	stoppedAt?: string;
	changed?: boolean;
}

/**
 * 接口 D03 确认送达 的 **请求配置的类型**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/complete`
 */
type PostV1AdminOrdersByOrderIdDeliveryCompleteRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/orders/{orderId}/delivery/complete',
		'data',
		'orderId',
		string,
		false
	>
>;

/**
 * 接口 D03 确认送达 的 **请求配置**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/complete`
 */
const postV1AdminOrdersByOrderIdDeliveryCompleteRequestConfig: PostV1AdminOrdersByOrderIdDeliveryCompleteRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_9,
		devUrl: devUrl_0_0_0_9,
		prodUrl: prodUrl_0_0_0_9,
		path: '/v1/admin/orders/{orderId}/delivery/complete',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_9,
		paramNames: ['orderId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AdminOrdersByOrderIdDeliveryComplete',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: { recoverAuthorization: true }
	};

/**
 * 接口 D03 确认送达 的 **请求函数**
 *
 * @分类 经营配送
 * @请求头 `POST /v1/admin/orders/{orderId}/delivery/complete`
 */
export const postV1AdminOrdersByOrderIdDeliveryComplete = /*#__PURE__*/ (
	requestData: IPostV1AdminOrdersByOrderIdDeliveryCompleteReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminOrdersByOrderIdDeliveryCompleteRes>(
		prepare(postV1AdminOrdersByOrderIdDeliveryCompleteRequestConfig, requestData),
		...args
	);
};

postV1AdminOrdersByOrderIdDeliveryComplete.requestConfig = postV1AdminOrdersByOrderIdDeliveryCompleteRequestConfig;

/**
 * 接口 D01 配送工作台分页 的 **请求类型**
 *
 * @分类 经营配送
 * @请求头 `GET /v1/admin/deliveries`
 */
export interface IGetV1AdminDeliveriesReq {
	/**
	 * 页码，默认1
	 */
	page?: string;
	/**
	 * 每页1至50，默认20
	 */
	pageSize?: string;
	/**
	 * preparing/delivering/delivered/stopped
	 */
	status?: string;
	/**
	 * 订单号字面包含
	 */
	orderNo?: string;
	/**
	 * 用户填写楼栋文字字面包含
	 */
	buildingName?: string;
	/**
	 * UTC任务创建起点
	 */
	createdFrom?: string;
	/**
	 * UTC任务创建终点
	 */
	createdTo?: string;
}

/**
 * 接口 D01 配送工作台分页 的 **返回类型**
 *
 * @分类 经营配送
 * @请求头 `GET /v1/admin/deliveries`
 */
export interface IGetV1AdminDeliveriesRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		id?: string;
		orderId?: string;
		orderNo?: string;
		groupId?: string;
		type?: string;
		lifecycleStatus?: string;
		status?: string;
		/**
		 * 成交收货快照；无历史隐私权限且非当前履约时姓名电话脱敏，房间隐藏
		 */
		deliveryAddress?: {
			buildingName?: string;
			room?: string;
			recipientName?: string;
			recipientPhone?: string;
		};
		contactVisible?: boolean;
		customerNote?: string;
		items?: {
			id?: string;
			selectedByCustomerId?: string;
			selectedByNickname?: string;
			variantId?: string;
			productName?: string;
			variantName?: string;
			coverImageUrl?: string;
			quantity?: number;
			unitPriceCents?: number;
			payableUnitPriceCents?: number;
			originalCents?: number;
			discountCents?: number;
			subtotalCents?: number;
		}[];
		quantity?: number;
		courierName?: string;
		courierPhone?: string;
		startedAt?: string;
		deliveredAt?: string;
		stoppedAt?: string;
		createdAt?: string;
		allowedActions?: string[];
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 D01 配送工作台分页 的 **请求配置的类型**
 *
 * @分类 经营配送
 * @请求头 `GET /v1/admin/deliveries`
 */
type GetV1AdminDeliveriesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/deliveries',
		'data',
		string,
		'page' | 'pageSize' | 'status' | 'orderNo' | 'buildingName' | 'createdFrom' | 'createdTo',
		false
	>
>;

/**
 * 接口 D01 配送工作台分页 的 **请求配置**
 *
 * @分类 经营配送
 * @请求头 `GET /v1/admin/deliveries`
 */
const getV1AdminDeliveriesRequestConfig: GetV1AdminDeliveriesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_9,
	devUrl: devUrl_0_0_0_9,
	prodUrl: prodUrl_0_0_0_9,
	path: '/v1/admin/deliveries',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_9,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'status', 'orderNo', 'buildingName', 'createdFrom', 'createdTo'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminDeliveries',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 D01 配送工作台分页 的 **请求函数**
 *
 * @分类 经营配送
 * @请求头 `GET /v1/admin/deliveries`
 */
export const getV1AdminDeliveries = /*#__PURE__*/ (requestData: IGetV1AdminDeliveriesReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminDeliveriesRes>(prepare(getV1AdminDeliveriesRequestConfig, requestData), ...args);
};

getV1AdminDeliveries.requestConfig = getV1AdminDeliveriesRequestConfig;

const mockUrl_0_0_0_10 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_10 = '' as any;
const prodUrl_0_0_0_10 = '' as any;
const dataKey_0_0_0_10 = 'data' as any;

/**
 * 接口 O03 关闭明确未付款订单 的 **请求类型**
 *
 * @分类 经营订单
 * @请求头 `POST /v1/admin/orders/{id}/close`
 */
export interface IPostV1AdminOrdersByIdCloseReq {
	/**
	 * 人工关单原因，1至240字符
	 */
	reason: string;
	id: string;
}

/**
 * 接口 O03 关闭明确未付款订单 的 **返回类型**
 *
 * @分类 经营订单
 * @请求头 `POST /v1/admin/orders/{id}/close`
 */
export interface IPostV1AdminOrdersByIdCloseRes {
	/**
	 * 订单ID字符串
	 */
	id?: string;
	lifecycleStatus?: string;
	closedAt?: string;
	closeReason?: string;
	/**
	 * 是否本次首次关闭；false返回原事实
	 */
	changed?: boolean;
}

/**
 * 接口 O03 关闭明确未付款订单 的 **请求配置的类型**
 *
 * @分类 经营订单
 * @请求头 `POST /v1/admin/orders/{id}/close`
 */
type PostV1AdminOrdersByIdCloseRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/orders/{id}/close', 'data', 'id', string, false>
>;

/**
 * 接口 O03 关闭明确未付款订单 的 **请求配置**
 *
 * @分类 经营订单
 * @请求头 `POST /v1/admin/orders/{id}/close`
 */
const postV1AdminOrdersByIdCloseRequestConfig: PostV1AdminOrdersByIdCloseRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_10,
	devUrl: devUrl_0_0_0_10,
	prodUrl: prodUrl_0_0_0_10,
	path: '/v1/admin/orders/{id}/close',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_10,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminOrdersByIdClose',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 O03 关闭明确未付款订单 的 **请求函数**
 *
 * @分类 经营订单
 * @请求头 `POST /v1/admin/orders/{id}/close`
 */
export const postV1AdminOrdersByIdClose = /*#__PURE__*/ (
	requestData: IPostV1AdminOrdersByIdCloseReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminOrdersByIdCloseRes>(prepare(postV1AdminOrdersByIdCloseRequestConfig, requestData), ...args);
};

postV1AdminOrdersByIdClose.requestConfig = postV1AdminOrdersByIdCloseRequestConfig;

/**
 * 接口 O01 经营订单分页 的 **请求类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders`
 */
export interface IGetV1AdminOrdersReq {
	/**
	 * 页码，默认1
	 */
	page?: string;
	/**
	 * 每页1至50，默认20
	 */
	pageSize?: string;
	/**
	 * 订单号字面包含，最多40字符
	 */
	orderNo?: string;
	/**
	 * 付款客户正整数ID字符串
	 */
	payerCustomerId?: string;
	/**
	 * single或group
	 */
	type?: string;
	/**
	 * 订单独立阶段
	 */
	lifecycleStatus?: string;
	/**
	 * 配送阶段；none表示无配送任务
	 */
	deliveryStatus?: string;
	/**
	 * 存在相应付款状态；none表示无付款记录
	 */
	paymentStatus?: string;
	/**
	 * 存在相应退款申请状态；none表示无申请
	 */
	refundStatus?: string;
	/**
	 * UTC创建起点，包含边界
	 */
	createdFrom?: string;
	/**
	 * UTC创建终点，包含边界
	 */
	createdTo?: string;
}

/**
 * 接口 O01 经营订单分页 的 **返回类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders`
 */
export interface IGetV1AdminOrdersRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		id?: string;
		orderNo?: string;
		payerCustomerId?: string;
		groupId?: string;
		type?: string;
		lifecycleStatus?: string;
		inventoryStatus?: string;
		deliveryStatus?: string;
		paymentStatuses?: string[];
		refundStatuses?: string[];
		quantity?: number;
		totalCents?: number;
		buildingName?: string;
		createdAt?: string;
		paymentExpiresAt?: string;
		allowedActions?: string[];
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 O01 经营订单分页 的 **请求配置的类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders`
 */
type GetV1AdminOrdersRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/orders',
		'data',
		string,
		| 'page'
		| 'pageSize'
		| 'orderNo'
		| 'payerCustomerId'
		| 'type'
		| 'lifecycleStatus'
		| 'deliveryStatus'
		| 'paymentStatus'
		| 'refundStatus'
		| 'createdFrom'
		| 'createdTo',
		false
	>
>;

/**
 * 接口 O01 经营订单分页 的 **请求配置**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders`
 */
const getV1AdminOrdersRequestConfig: GetV1AdminOrdersRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_10,
	devUrl: devUrl_0_0_0_10,
	prodUrl: prodUrl_0_0_0_10,
	path: '/v1/admin/orders',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_10,
	paramNames: [],
	queryNames: [
		'page',
		'pageSize',
		'orderNo',
		'payerCustomerId',
		'type',
		'lifecycleStatus',
		'deliveryStatus',
		'paymentStatus',
		'refundStatus',
		'createdFrom',
		'createdTo'
	],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminOrders',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 O01 经营订单分页 的 **请求函数**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders`
 */
export const getV1AdminOrders = /*#__PURE__*/ (requestData: IGetV1AdminOrdersReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminOrdersRes>(prepare(getV1AdminOrdersRequestConfig, requestData), ...args);
};

getV1AdminOrders.requestConfig = getV1AdminOrdersRequestConfig;

/**
 * 接口 O02 成交订单详情 的 **请求类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders/{id}`
 */
export interface IGetV1AdminOrdersByIdReq {
	id: string;
}

/**
 * 接口 O02 成交订单详情 的 **返回类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders/{id}`
 */
export interface IGetV1AdminOrdersByIdRes {
	id?: string;
	orderNo?: string;
	payerCustomerId?: string;
	groupId?: string;
	type?: string;
	lifecycleStatus?: string;
	inventoryStatus?: string;
	deliveryStatus?: string;
	paymentStatuses?: string[];
	refundStatuses?: string[];
	quantity?: number;
	totalCents?: number;
	buildingName?: string;
	createdAt?: string;
	paymentExpiresAt?: string;
	allowedActions?: string[];
	items?: {
		id?: string;
		selectedByCustomerId?: string;
		selectedByNickname?: string;
		variantId?: string;
		productName?: string;
		variantName?: string;
		coverImageUrl?: string;
		quantity?: number;
		unitPriceCents?: number;
		payableUnitPriceCents?: number;
		originalCents?: number;
		discountCents?: number;
		subtotalCents?: number;
	}[];
	money?: {
		itemsAmountCents?: number;
		discountCents?: number;
		deliveryFeeCents?: number;
		totalCents?: number;
	};
	/**
	 * 成交收货快照；无历史隐私权限且非当前履约时姓名电话脱敏，房间隐藏
	 */
	deliveryAddress?: {
		buildingName?: string;
		room?: string;
		recipientName?: string;
		recipientPhone?: string;
	};
	contactVisible?: boolean;
	customerNote?: string;
	etaStart?: string;
	etaEnd?: string;
	paidAt?: string;
	completedAt?: string;
	closedAt?: string;
	closeReason?: string;
	delivery?: {
		id?: string;
		status?: string;
		courierName?: string;
		courierPhone?: string;
		startedAt?: string;
		deliveredAt?: string;
		stoppedAt?: string;
	};
	/**
	 * 有finance:payment:read才返回
	 */
	payments?: {
		id?: string;
		status?: string;
		provider?: string;
		scene?: string;
		requestedAmountCents?: number;
		receivedAmountCents?: number;
		refundedAmountCents?: number;
		accepted?: boolean;
		createdAt?: string;
		succeededAt?: string;
		closedAt?: string;
	}[];
	/**
	 * 有finance:refund:read才返回
	 */
	refunds?: {
		id?: string;
		paymentId?: string;
		source?: string;
		amountCents?: number;
		status?: string;
		createdAt?: string;
	}[];
}

/**
 * 接口 O02 成交订单详情 的 **请求配置的类型**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders/{id}`
 */
type GetV1AdminOrdersByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/orders/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 O02 成交订单详情 的 **请求配置**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders/{id}`
 */
const getV1AdminOrdersByIdRequestConfig: GetV1AdminOrdersByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_10,
	devUrl: devUrl_0_0_0_10,
	prodUrl: prodUrl_0_0_0_10,
	path: '/v1/admin/orders/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_10,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminOrdersById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 O02 成交订单详情 的 **请求函数**
 *
 * @分类 经营订单
 * @请求头 `GET /v1/admin/orders/{id}`
 */
export const getV1AdminOrdersById = /*#__PURE__*/ (requestData: IGetV1AdminOrdersByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminOrdersByIdRes>(prepare(getV1AdminOrdersByIdRequestConfig, requestData), ...args);
};

getV1AdminOrdersById.requestConfig = getV1AdminOrdersByIdRequestConfig;

const mockUrl_0_0_0_11 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_11 = '' as any;
const prodUrl_0_0_0_11 = '' as any;
const dataKey_0_0_0_11 = 'data' as any;

/**
 * 接口 完成当前账号的 GitHub 绑定 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/complete`
 */
export interface IPostV1MeGithubCompleteReq {
	/**
	 * 发起授权时收到的 state
	 */
	state: string;
}

/**
 * 接口 完成当前账号的 GitHub 绑定 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/complete`
 */
export interface IPostV1MeGithubCompleteRes {
	/**
	 * 是否启用 GitHub 登录
	 */
	enabled?: boolean;
	/**
	 * 是否已绑定 GitHub
	 */
	bound?: boolean;
	/**
	 * 已绑定的 GitHub 登录名；未绑定时为 null
	 */
	login?: string;
}

/**
 * 接口 完成当前账号的 GitHub 绑定 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/complete`
 */
type PostV1MeGithubCompleteRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me/github/complete', 'data', string, string, false>
>;

/**
 * 接口 完成当前账号的 GitHub 绑定 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/complete`
 */
const postV1MeGithubCompleteRequestConfig: PostV1MeGithubCompleteRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/me/github/complete',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1MeGithubComplete',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 完成当前账号的 GitHub 绑定 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/complete`
 */
export const postV1MeGithubComplete = /*#__PURE__*/ (requestData: IPostV1MeGithubCompleteReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1MeGithubCompleteRes>(prepare(postV1MeGithubCompleteRequestConfig, requestData), ...args);
};

postV1MeGithubComplete.requestConfig = postV1MeGithubCompleteRequestConfig;

/**
 * 接口 发起当前账号的 GitHub 绑定 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/authorize`
 */
export interface IPostV1MeGithubAuthorizeReq {}

/**
 * 接口 发起当前账号的 GitHub 绑定 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/authorize`
 */
export interface IPostV1MeGithubAuthorizeRes {
	/**
	 * 固定 GitHub 授权地址，使用当前窗口跳转
	 */
	authorizationUrl?: string;
	/**
	 * 五分钟有效的一次性状态值
	 */
	state?: string;
}

/**
 * 接口 发起当前账号的 GitHub 绑定 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/authorize`
 */
type PostV1MeGithubAuthorizeRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me/github/authorize', 'data', string, string, true>
>;

/**
 * 接口 发起当前账号的 GitHub 绑定 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/authorize`
 */
const postV1MeGithubAuthorizeRequestConfig: PostV1MeGithubAuthorizeRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/me/github/authorize',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1MeGithubAuthorize',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 发起当前账号的 GitHub 绑定 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/me/github/authorize`
 */
export const postV1MeGithubAuthorize = /*#__PURE__*/ (
	requestData?: IPostV1MeGithubAuthorizeReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1MeGithubAuthorizeRes>(prepare(postV1MeGithubAuthorizeRequestConfig, requestData), ...args);
};

postV1MeGithubAuthorize.requestConfig = postV1MeGithubAuthorizeRequestConfig;

/**
 * 接口 完成 GitHub 登录或注册 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/complete`
 */
export interface IPostV1AuthGithubCompleteReq {
	/**
	 * 发起授权时收到的 state
	 */
	state: string;
}

/**
 * 接口 完成 GitHub 登录或注册 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/complete`
 */
export interface IPostV1AuthGithubCompleteRes {
	/**
	 * JWT 访问令牌，后续请求使用 Authorization: Bearer <token>
	 */
	token?: string;
	/**
	 * 是否首次登录
	 */
	initialPasswordFlag?: boolean;
}

/**
 * 接口 完成 GitHub 登录或注册 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/complete`
 */
type PostV1AuthGithubCompleteRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/auth/github/complete', 'data', string, string, false>
>;

/**
 * 接口 完成 GitHub 登录或注册 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/complete`
 */
const postV1AuthGithubCompleteRequestConfig: PostV1AuthGithubCompleteRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/auth/github/complete',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AuthGithubComplete',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 完成 GitHub 登录或注册 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/complete`
 */
export const postV1AuthGithubComplete = /*#__PURE__*/ (
	requestData: IPostV1AuthGithubCompleteReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AuthGithubCompleteRes>(prepare(postV1AuthGithubCompleteRequestConfig, requestData), ...args);
};

postV1AuthGithubComplete.requestConfig = postV1AuthGithubCompleteRequestConfig;

/**
 * 接口 发起 GitHub 登录或注册 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/authorize`
 */
export interface IPostV1AuthGithubAuthorizeReq {}

/**
 * 接口 发起 GitHub 登录或注册 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/authorize`
 */
export interface IPostV1AuthGithubAuthorizeRes {
	/**
	 * 固定 GitHub 授权地址，使用当前窗口跳转
	 */
	authorizationUrl?: string;
	/**
	 * 五分钟有效的一次性状态值
	 */
	state?: string;
}

/**
 * 接口 发起 GitHub 登录或注册 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/authorize`
 */
type PostV1AuthGithubAuthorizeRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/auth/github/authorize', 'data', string, string, true>
>;

/**
 * 接口 发起 GitHub 登录或注册 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/authorize`
 */
const postV1AuthGithubAuthorizeRequestConfig: PostV1AuthGithubAuthorizeRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/auth/github/authorize',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AuthGithubAuthorize',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 发起 GitHub 登录或注册 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `POST /v1/auth/github/authorize`
 */
export const postV1AuthGithubAuthorize = /*#__PURE__*/ (
	requestData?: IPostV1AuthGithubAuthorizeReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AuthGithubAuthorizeRes>(prepare(postV1AuthGithubAuthorizeRequestConfig, requestData), ...args);
};

postV1AuthGithubAuthorize.requestConfig = postV1AuthGithubAuthorizeRequestConfig;

/**
 * 接口 查看当前账号的 GitHub 绑定 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/me/github`
 */
export interface IGetV1MeGithubReq {}

/**
 * 接口 查看当前账号的 GitHub 绑定 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/me/github`
 */
export interface IGetV1MeGithubRes {
	/**
	 * 是否启用 GitHub 登录
	 */
	enabled?: boolean;
	/**
	 * 是否已绑定 GitHub
	 */
	bound?: boolean;
	/**
	 * 已绑定的 GitHub 登录名；未绑定时为 null
	 */
	login?: string;
}

/**
 * 接口 查看当前账号的 GitHub 绑定 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/me/github`
 */
type GetV1MeGithubRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me/github', 'data', string, string, true>
>;

/**
 * 接口 查看当前账号的 GitHub 绑定 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/me/github`
 */
const getV1MeGithubRequestConfig: GetV1MeGithubRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/me/github',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1MeGithub',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查看当前账号的 GitHub 绑定 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/me/github`
 */
export const getV1MeGithub = /*#__PURE__*/ (requestData?: IGetV1MeGithubReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1MeGithubRes>(prepare(getV1MeGithubRequestConfig, requestData), ...args);
};

getV1MeGithub.requestConfig = getV1MeGithubRequestConfig;

/**
 * 接口 解除当前账号的 GitHub 绑定 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `DELETE /v1/me/github`
 */
export interface IDeleteV1MeGithubReq {}

/**
 * 接口 解除当前账号的 GitHub 绑定 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `DELETE /v1/me/github`
 */
export type IDeleteV1MeGithubRes = any;

/**
 * 接口 解除当前账号的 GitHub 绑定 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `DELETE /v1/me/github`
 */
type DeleteV1MeGithubRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me/github', 'data', string, string, true>
>;

/**
 * 接口 解除当前账号的 GitHub 绑定 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `DELETE /v1/me/github`
 */
const deleteV1MeGithubRequestConfig: DeleteV1MeGithubRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/me/github',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1MeGithub',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 解除当前账号的 GitHub 绑定 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `DELETE /v1/me/github`
 */
export const deleteV1MeGithub = /*#__PURE__*/ (requestData?: IDeleteV1MeGithubReq, ...args: UserRequestRestArgs) => {
	return request<IDeleteV1MeGithubRes>(prepare(deleteV1MeGithubRequestConfig, requestData), ...args);
};

deleteV1MeGithub.requestConfig = deleteV1MeGithubRequestConfig;

/**
 * 接口 查询 GitHub 登录是否启用 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/config`
 */
export interface IGetV1AuthGithubConfigReq {}

/**
 * 接口 查询 GitHub 登录是否启用 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/config`
 */
export interface IGetV1AuthGithubConfigRes {
	/**
	 * 是否启用 GitHub 登录
	 */
	enabled?: boolean;
}

/**
 * 接口 查询 GitHub 登录是否启用 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/config`
 */
type GetV1AuthGithubConfigRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/auth/github/config', 'data', string, string, true>
>;

/**
 * 接口 查询 GitHub 登录是否启用 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/config`
 */
const getV1AuthGithubConfigRequestConfig: GetV1AuthGithubConfigRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/auth/github/config',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AuthGithubConfig',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询 GitHub 登录是否启用 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/config`
 */
export const getV1AuthGithubConfig = /*#__PURE__*/ (requestData?: IGetV1AuthGithubConfigReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AuthGithubConfigRes>(prepare(getV1AuthGithubConfigRequestConfig, requestData), ...args);
};

getV1AuthGithubConfig.requestConfig = getV1AuthGithubConfigRequestConfig;

/**
 * 接口 GitHub 授权回调 的 **请求类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/callback`
 */
export interface IGetV1AuthGithubCallbackReq {
	/**
	 * GitHub 一次性授权码
	 */
	code?: string;
	/**
	 * 原授权 state
	 */
	state?: string;
	/**
	 * GitHub 授权错误
	 */
	error?: string;
}

/**
 * 接口 GitHub 授权回调 的 **返回类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/callback`
 */
export type IGetV1AuthGithubCallbackRes = any;

/**
 * 接口 GitHub 授权回调 的 **请求配置的类型**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/callback`
 */
type GetV1AuthGithubCallbackRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/auth/github/callback',
		'data',
		string,
		'code' | 'state' | 'error',
		false
	>
>;

/**
 * 接口 GitHub 授权回调 的 **请求配置**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/callback`
 */
const getV1AuthGithubCallbackRequestConfig: GetV1AuthGithubCallbackRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_11,
	devUrl: devUrl_0_0_0_11,
	prodUrl: prodUrl_0_0_0_11,
	path: '/v1/auth/github/callback',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_11,
	paramNames: [],
	queryNames: ['code', 'state', 'error'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AuthGithubCallback',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 GitHub 授权回调 的 **请求函数**
 *
 * @分类 GitHub 认证
 * @请求头 `GET /v1/auth/github/callback`
 */
export const getV1AuthGithubCallback = /*#__PURE__*/ (requestData: IGetV1AuthGithubCallbackReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AuthGithubCallbackRes>(prepare(getV1AuthGithubCallbackRequestConfig, requestData), ...args);
};

getV1AuthGithubCallback.requestConfig = getV1AuthGithubCallbackRequestConfig;

const mockUrl_0_0_0_12 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_12 = '' as any;
const prodUrl_0_0_0_12 = '' as any;
const dataKey_0_0_0_12 = 'data' as any;

/**
 * 接口 修改评测集 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}`
 */
export interface IPutV1AiEvaluationDatasetsByDatasetIdReq {
	name: string;
	knowledgeBaseId: string;
	description?: string;
	datasetId: string;
}

/**
 * 接口 修改评测集 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}`
 */
export interface IPutV1AiEvaluationDatasetsByDatasetIdRes {
	id?: string;
	name?: string;
	knowledgeBaseId?: string;
	description?: string;
	createdAt?: string;
}

/**
 * 接口 修改评测集 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}`
 */
type PutV1AiEvaluationDatasetsByDatasetIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}',
		'data',
		'datasetId',
		string,
		false
	>
>;

/**
 * 接口 修改评测集 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}`
 */
const putV1AiEvaluationDatasetsByDatasetIdRequestConfig: PutV1AiEvaluationDatasetsByDatasetIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_12,
	devUrl: devUrl_0_0_0_12,
	prodUrl: prodUrl_0_0_0_12,
	path: '/v1/ai/evaluation-datasets/{datasetId}',
	method: Method.PUT,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_12,
	paramNames: ['datasetId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'putV1AiEvaluationDatasetsByDatasetId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 修改评测集 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}`
 */
export const putV1AiEvaluationDatasetsByDatasetId = /*#__PURE__*/ (
	requestData: IPutV1AiEvaluationDatasetsByDatasetIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPutV1AiEvaluationDatasetsByDatasetIdRes>(
		prepare(putV1AiEvaluationDatasetsByDatasetIdRequestConfig, requestData),
		...args
	);
};

putV1AiEvaluationDatasetsByDatasetId.requestConfig = putV1AiEvaluationDatasetsByDatasetIdRequestConfig;

/**
 * 接口 删除评测数据 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}`
 */
export interface IDeleteV1AiEvaluationDatasetsByDatasetIdReq {
	datasetId: string;
}

/**
 * 接口 删除评测数据 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}`
 */
export type IDeleteV1AiEvaluationDatasetsByDatasetIdRes = any;

/**
 * 接口 删除评测数据 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}`
 */
type DeleteV1AiEvaluationDatasetsByDatasetIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}',
		'data',
		'datasetId',
		string,
		false
	>
>;

/**
 * 接口 删除评测数据 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}`
 */
const deleteV1AiEvaluationDatasetsByDatasetIdRequestConfig: DeleteV1AiEvaluationDatasetsByDatasetIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_12,
	devUrl: devUrl_0_0_0_12,
	prodUrl: prodUrl_0_0_0_12,
	path: '/v1/ai/evaluation-datasets/{datasetId}',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_12,
	paramNames: ['datasetId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1AiEvaluationDatasetsByDatasetId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 删除评测数据 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}`
 */
export const deleteV1AiEvaluationDatasetsByDatasetId = /*#__PURE__*/ (
	requestData: IDeleteV1AiEvaluationDatasetsByDatasetIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IDeleteV1AiEvaluationDatasetsByDatasetIdRes>(
		prepare(deleteV1AiEvaluationDatasetsByDatasetIdRequestConfig, requestData),
		...args
	);
};

deleteV1AiEvaluationDatasetsByDatasetId.requestConfig = deleteV1AiEvaluationDatasetsByDatasetIdRequestConfig;

/**
 * 接口 修改评测样本 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export interface IPutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdReq {
	question: string;
	category?: string;
	difficulty?: 'easy' | 'medium' | 'hard';
	answerable: boolean;
	expectedEvidence: {
		documentId: string;
		text: string;
	}[];
	expectedAnswer?: string;
	notes?: string;
	datasetId: string;
	caseId: string;
}

/**
 * 接口 修改评测样本 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export interface IPutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRes {
	id?: string;
	datasetId?: string;
	createdAt?: string;
	question?: string;
	category?: string;
	difficulty?: string;
	answerable?: boolean;
	expectedEvidence?: {
		documentId: string;
		text: string;
	}[];
	expectedAnswer?: string;
	notes?: string;
}

/**
 * 接口 修改评测样本 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
type PutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}',
		'data',
		'datasetId' | 'caseId',
		string,
		false
	>
>;

/**
 * 接口 修改评测样本 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
const putV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig: PutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}',
		method: Method.PUT,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId', 'caseId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'putV1AiEvaluationDatasetsByDatasetIdCasesByCaseId',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 修改评测样本 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `PUT /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export const putV1AiEvaluationDatasetsByDatasetIdCasesByCaseId = /*#__PURE__*/ (
	requestData: IPutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPutV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRes>(
		prepare(putV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig, requestData),
		...args
	);
};

putV1AiEvaluationDatasetsByDatasetIdCasesByCaseId.requestConfig = putV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig;

/**
 * 接口 删除评测数据 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export interface IDeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdReq {
	datasetId: string;
	caseId: string;
}

/**
 * 接口 删除评测数据 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export type IDeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRes = any;

/**
 * 接口 删除评测数据 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
type DeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}',
		'data',
		'datasetId' | 'caseId',
		string,
		false
	>
>;

/**
 * 接口 删除评测数据 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
const deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig: DeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}',
		method: Method.DELETE,
		requestHeaders: {},
		requestBodyType: RequestBodyType.raw,
		responseBodyType: ResponseBodyType.raw,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId', 'caseId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseId',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 删除评测数据 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}`
 */
export const deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseId = /*#__PURE__*/ (
	requestData: IDeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IDeleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRes>(
		prepare(deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig, requestData),
		...args
	);
};

deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseId.requestConfig =
	deleteV1AiEvaluationDatasetsByDatasetIdCasesByCaseIdRequestConfig;

/**
 * 接口 查询评测集 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets`
 */
export interface IGetV1AiEvaluationDatasetsReq {
	page?: string;
	pageSize?: string;
}

/**
 * 接口 查询评测集 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets`
 */
export interface IGetV1AiEvaluationDatasetsRes {
	items?: {
		id?: string;
		name?: string;
		knowledgeBaseId?: string;
		description?: string;
		createdAt?: string;
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询评测集 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets`
 */
type GetV1AiEvaluationDatasetsRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/evaluation-datasets', 'data', string, 'page' | 'pageSize', false>
>;

/**
 * 接口 查询评测集 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets`
 */
const getV1AiEvaluationDatasetsRequestConfig: GetV1AiEvaluationDatasetsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_12,
	devUrl: devUrl_0_0_0_12,
	prodUrl: prodUrl_0_0_0_12,
	path: '/v1/ai/evaluation-datasets',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_12,
	paramNames: [],
	queryNames: ['page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiEvaluationDatasets',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询评测集 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets`
 */
export const getV1AiEvaluationDatasets = /*#__PURE__*/ (
	requestData: IGetV1AiEvaluationDatasetsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiEvaluationDatasetsRes>(prepare(getV1AiEvaluationDatasetsRequestConfig, requestData), ...args);
};

getV1AiEvaluationDatasets.requestConfig = getV1AiEvaluationDatasetsRequestConfig;

/**
 * 接口 创建评测集 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets`
 */
export interface IPostV1AiEvaluationDatasetsReq {
	name: string;
	knowledgeBaseId: string;
	description?: string;
}

/**
 * 接口 创建评测集 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets`
 */
export interface IPostV1AiEvaluationDatasetsRes {
	id?: string;
	name?: string;
	knowledgeBaseId?: string;
	description?: string;
	createdAt?: string;
}

/**
 * 接口 创建评测集 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets`
 */
type PostV1AiEvaluationDatasetsRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/evaluation-datasets', 'data', string, string, false>
>;

/**
 * 接口 创建评测集 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets`
 */
const postV1AiEvaluationDatasetsRequestConfig: PostV1AiEvaluationDatasetsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_12,
	devUrl: devUrl_0_0_0_12,
	prodUrl: prodUrl_0_0_0_12,
	path: '/v1/ai/evaluation-datasets',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_12,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AiEvaluationDatasets',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 创建评测集 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets`
 */
export const postV1AiEvaluationDatasets = /*#__PURE__*/ (
	requestData: IPostV1AiEvaluationDatasetsReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiEvaluationDatasetsRes>(prepare(postV1AiEvaluationDatasetsRequestConfig, requestData), ...args);
};

postV1AiEvaluationDatasets.requestConfig = postV1AiEvaluationDatasetsRequestConfig;

/**
 * 接口 查询运行历史 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdRunsReq {
	page?: string;
	pageSize?: string;
	datasetId: string;
}

/**
 * 接口 查询运行历史 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdRunsRes {
	items?: {
		id?: string;
		datasetId?: string;
		status?: string;
		topK?: number;
		totalCases?: number;
		metrics?: {
			hitAtK?: number;
			recallAtK?: number;
			mrr?: number;
			evaluatedCases?: number;
			unanswerableCases?: number;
			failedCases?: number;
			generatedCases?: number;
			generationFailedCases?: number;
			answerRelevance?: number;
			answerCorrectness?: number;
			faithfulness?: number;
		};
		config?: {
			dataset_name?: string;
			knowledge_base_id?: string;
			embedding_model?: string;
			chunk_size?: number;
			chunk_overlap?: number;
			scorer_version?: string;
			documents?: {
				document_id?: string;
				generation?: number;
				file_hash?: string;
				parser_version?: string;
				splitter_version?: string;
			}[];
		};
		createdAt?: string;
		completedAt?: string;
		results?: {
			id?: string;
			caseId?: string;
			caseSnapshot?: {
				question: string;
				category?: string;
				difficulty?: 'easy' | 'medium' | 'hard';
				answerable: boolean;
				expectedEvidence: {
					documentId: string;
					text: string;
				}[];
				expectedAnswer?: string;
				notes?: string;
			};
			status?: string;
			retrievedItems?: {
				chunkId?: string;
				documentId?: string;
				generation?: number;
				content?: string;
				fileName?: string;
				similarity?: number;
				pageFrom?: number;
				pageTo?: number;
				sectionTitle?: string;
			}[];
			hitAtK?: number;
			recallAtK?: number;
			mrr?: number;
			elapsedMs?: number;
			errorCode?: number;
			generatedAnswer?: string;
			generationModel?: string;
			promptVersion?: string;
			generationStatus?: string;
			answerRelevance?: number;
			answerCorrectness?: number;
			faithfulness?: number;
			unsupportedClaims?: string[];
			generationDetails?: {
				context?: string;
				judge?: {
					status?: string;
					model?: string;
					prompt_version?: string;
					reason?: string;
				};
			};
		}[];
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询运行历史 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
type GetV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/runs',
		'data',
		'datasetId',
		'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 查询运行历史 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
const getV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig: GetV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/runs',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId'],
		queryNames: ['page', 'pageSize'],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiEvaluationDatasetsByDatasetIdRuns',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询运行历史 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export const getV1AiEvaluationDatasetsByDatasetIdRuns = /*#__PURE__*/ (
	requestData: IGetV1AiEvaluationDatasetsByDatasetIdRunsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiEvaluationDatasetsByDatasetIdRunsRes>(
		prepare(getV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig, requestData),
		...args
	);
};

getV1AiEvaluationDatasetsByDatasetIdRuns.requestConfig = getV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig;

/**
 * 接口 执行检索评测（同步 1 至 50 题） 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export interface IPostV1AiEvaluationDatasetsByDatasetIdRunsReq {
	topK?: number;
	generateAnswers?: boolean;
	datasetId: string;
}

/**
 * 接口 执行检索评测（同步 1 至 50 题） 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export interface IPostV1AiEvaluationDatasetsByDatasetIdRunsRes {
	id?: string;
	datasetId?: string;
	status?: string;
	topK?: number;
	totalCases?: number;
	metrics?: {
		hitAtK?: number;
		recallAtK?: number;
		mrr?: number;
		evaluatedCases?: number;
		unanswerableCases?: number;
		failedCases?: number;
		generatedCases?: number;
		generationFailedCases?: number;
		answerRelevance?: number;
		answerCorrectness?: number;
		faithfulness?: number;
	};
	config?: {
		dataset_name?: string;
		knowledge_base_id?: string;
		embedding_model?: string;
		chunk_size?: number;
		chunk_overlap?: number;
		scorer_version?: string;
		documents?: {
			document_id?: string;
			generation?: number;
			file_hash?: string;
			parser_version?: string;
			splitter_version?: string;
		}[];
	};
	createdAt?: string;
	completedAt?: string;
	results?: {
		id?: string;
		caseId?: string;
		caseSnapshot?: {
			question: string;
			category?: string;
			difficulty?: 'easy' | 'medium' | 'hard';
			answerable: boolean;
			expectedEvidence: {
				documentId: string;
				text: string;
			}[];
			expectedAnswer?: string;
			notes?: string;
		};
		status?: string;
		retrievedItems?: {
			chunkId?: string;
			documentId?: string;
			generation?: number;
			content?: string;
			fileName?: string;
			similarity?: number;
			pageFrom?: number;
			pageTo?: number;
			sectionTitle?: string;
		}[];
		hitAtK?: number;
		recallAtK?: number;
		mrr?: number;
		elapsedMs?: number;
		errorCode?: number;
		generatedAnswer?: string;
		generationModel?: string;
		promptVersion?: string;
		generationStatus?: string;
		answerRelevance?: number;
		answerCorrectness?: number;
		faithfulness?: number;
		unsupportedClaims?: string[];
		generationDetails?: {
			context?: string;
			judge?: {
				status?: string;
				model?: string;
				prompt_version?: string;
				reason?: string;
			};
		};
	}[];
}

/**
 * 接口 执行检索评测（同步 1 至 50 题） 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
type PostV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/runs',
		'data',
		'datasetId',
		string,
		false
	>
>;

/**
 * 接口 执行检索评测（同步 1 至 50 题） 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
const postV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig: PostV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/runs',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiEvaluationDatasetsByDatasetIdRuns',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 执行检索评测（同步 1 至 50 题） 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/runs`
 */
export const postV1AiEvaluationDatasetsByDatasetIdRuns = /*#__PURE__*/ (
	requestData: IPostV1AiEvaluationDatasetsByDatasetIdRunsReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiEvaluationDatasetsByDatasetIdRunsRes>(
		prepare(postV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig, requestData),
		...args
	);
};

postV1AiEvaluationDatasetsByDatasetIdRuns.requestConfig = postV1AiEvaluationDatasetsByDatasetIdRunsRequestConfig;

/**
 * 接口 查询评测样本 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdCasesReq {
	page?: string;
	pageSize?: string;
	datasetId: string;
}

/**
 * 接口 查询评测样本 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdCasesRes {
	items?: {
		id?: string;
		datasetId?: string;
		createdAt?: string;
		question?: string;
		category?: string;
		difficulty?: string;
		answerable?: boolean;
		expectedEvidence?: {
			documentId: string;
			text: string;
		}[];
		expectedAnswer?: string;
		notes?: string;
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询评测样本 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
type GetV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/cases',
		'data',
		'datasetId',
		'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 查询评测样本 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
const getV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig: GetV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/cases',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId'],
		queryNames: ['page', 'pageSize'],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiEvaluationDatasetsByDatasetIdCases',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询评测样本 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export const getV1AiEvaluationDatasetsByDatasetIdCases = /*#__PURE__*/ (
	requestData: IGetV1AiEvaluationDatasetsByDatasetIdCasesReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiEvaluationDatasetsByDatasetIdCasesRes>(
		prepare(getV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig, requestData),
		...args
	);
};

getV1AiEvaluationDatasetsByDatasetIdCases.requestConfig = getV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig;

/**
 * 接口 新增评测样本 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export interface IPostV1AiEvaluationDatasetsByDatasetIdCasesReq {
	question: string;
	category?: string;
	difficulty?: 'easy' | 'medium' | 'hard';
	answerable: boolean;
	expectedEvidence: {
		documentId: string;
		text: string;
	}[];
	expectedAnswer?: string;
	notes?: string;
	datasetId: string;
}

/**
 * 接口 新增评测样本 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export interface IPostV1AiEvaluationDatasetsByDatasetIdCasesRes {
	id?: string;
	datasetId?: string;
	createdAt?: string;
	question?: string;
	category?: string;
	difficulty?: string;
	answerable?: boolean;
	expectedEvidence?: {
		documentId: string;
		text: string;
	}[];
	expectedAnswer?: string;
	notes?: string;
}

/**
 * 接口 新增评测样本 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
type PostV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/cases',
		'data',
		'datasetId',
		string,
		false
	>
>;

/**
 * 接口 新增评测样本 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
const postV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig: PostV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/cases',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiEvaluationDatasetsByDatasetIdCases',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 新增评测样本 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `POST /v1/ai/evaluation-datasets/{datasetId}/cases`
 */
export const postV1AiEvaluationDatasetsByDatasetIdCases = /*#__PURE__*/ (
	requestData: IPostV1AiEvaluationDatasetsByDatasetIdCasesReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiEvaluationDatasetsByDatasetIdCasesRes>(
		prepare(postV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig, requestData),
		...args
	);
};

postV1AiEvaluationDatasetsByDatasetIdCases.requestConfig = postV1AiEvaluationDatasetsByDatasetIdCasesRequestConfig;

/**
 * 接口 查询完整评测报告 的 **请求类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdReq {
	datasetId: string;
	runId: string;
}

/**
 * 接口 查询完整评测报告 的 **返回类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}`
 */
export interface IGetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRes {
	id?: string;
	datasetId?: string;
	status?: string;
	topK?: number;
	totalCases?: number;
	metrics?: {
		hitAtK?: number;
		recallAtK?: number;
		mrr?: number;
		evaluatedCases?: number;
		unanswerableCases?: number;
		failedCases?: number;
		generatedCases?: number;
		generationFailedCases?: number;
		answerRelevance?: number;
		answerCorrectness?: number;
		faithfulness?: number;
	};
	config?: {
		dataset_name?: string;
		knowledge_base_id?: string;
		embedding_model?: string;
		chunk_size?: number;
		chunk_overlap?: number;
		scorer_version?: string;
		documents?: {
			document_id?: string;
			generation?: number;
			file_hash?: string;
			parser_version?: string;
			splitter_version?: string;
		}[];
	};
	createdAt?: string;
	completedAt?: string;
	results?: {
		id?: string;
		caseId?: string;
		caseSnapshot?: {
			question: string;
			category?: string;
			difficulty?: 'easy' | 'medium' | 'hard';
			answerable: boolean;
			expectedEvidence: {
				documentId: string;
				text: string;
			}[];
			expectedAnswer?: string;
			notes?: string;
		};
		status?: string;
		retrievedItems?: {
			chunkId?: string;
			documentId?: string;
			generation?: number;
			content?: string;
			fileName?: string;
			similarity?: number;
			pageFrom?: number;
			pageTo?: number;
			sectionTitle?: string;
		}[];
		hitAtK?: number;
		recallAtK?: number;
		mrr?: number;
		elapsedMs?: number;
		errorCode?: number;
		generatedAnswer?: string;
		generationModel?: string;
		promptVersion?: string;
		generationStatus?: string;
		answerRelevance?: number;
		answerCorrectness?: number;
		faithfulness?: number;
		unsupportedClaims?: string[];
		generationDetails?: {
			context?: string;
			judge?: {
				status?: string;
				model?: string;
				prompt_version?: string;
				reason?: string;
			};
		};
	}[];
}

/**
 * 接口 查询完整评测报告 的 **请求配置的类型**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}`
 */
type GetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/evaluation-datasets/{datasetId}/runs/{runId}',
		'data',
		'datasetId' | 'runId',
		string,
		false
	>
>;

/**
 * 接口 查询完整评测报告 的 **请求配置**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}`
 */
const getV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRequestConfig: GetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_12,
		devUrl: devUrl_0_0_0_12,
		prodUrl: prodUrl_0_0_0_12,
		path: '/v1/ai/evaluation-datasets/{datasetId}/runs/{runId}',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_12,
		paramNames: ['datasetId', 'runId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiEvaluationDatasetsByDatasetIdRunsByRunId',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询完整评测报告 的 **请求函数**
 *
 * @分类 RAG 评测
 * @请求头 `GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}`
 */
export const getV1AiEvaluationDatasetsByDatasetIdRunsByRunId = /*#__PURE__*/ (
	requestData: IGetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRes>(
		prepare(getV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRequestConfig, requestData),
		...args
	);
};

getV1AiEvaluationDatasetsByDatasetIdRunsByRunId.requestConfig = getV1AiEvaluationDatasetsByDatasetIdRunsByRunIdRequestConfig;

const mockUrl_0_0_0_13 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_13 = '' as any;
const prodUrl_0_0_0_13 = '' as any;
const dataKey_0_0_0_13 = 'data' as any;

/**
 * 接口 A02 履约与库存实时待办 的 **请求类型**
 *
 * @分类 经营待办
 * @请求头 `GET /v1/admin/dashboard/todos`
 */
export interface IGetV1AdminDashboardTodosReq {}

/**
 * 接口 A02 履约与库存实时待办 的 **返回类型**
 *
 * @分类 经营待办
 * @请求头 `GET /v1/admin/dashboard/todos`
 */
export interface IGetV1AdminDashboardTodosRes {
	items?: {
		/**
		 * 稳定键：preparing、delivering、soldOut、paymentProcessing、refundPendingReview、refundApproved、refundProcessing、refundFailed
		 */
		key?: string;
		/**
		 * 中文标题
		 */
		title?: string;
		/**
		 * 实时数据库条数
		 */
		count?: number;
		/**
		 * 已实现后台页面路径
		 */
		path?: string;
		/**
		 * 页面筛选字符串键值
		 */
		query?: {};
	}[];
}

/**
 * 接口 A02 履约与库存实时待办 的 **请求配置的类型**
 *
 * @分类 经营待办
 * @请求头 `GET /v1/admin/dashboard/todos`
 */
type GetV1AdminDashboardTodosRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/dashboard/todos', 'data', string, string, true>
>;

/**
 * 接口 A02 履约与库存实时待办 的 **请求配置**
 *
 * @分类 经营待办
 * @请求头 `GET /v1/admin/dashboard/todos`
 */
const getV1AdminDashboardTodosRequestConfig: GetV1AdminDashboardTodosRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_13,
	devUrl: devUrl_0_0_0_13,
	prodUrl: prodUrl_0_0_0_13,
	path: '/v1/admin/dashboard/todos',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_13,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminDashboardTodos',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 A02 履约与库存实时待办 的 **请求函数**
 *
 * @分类 经营待办
 * @请求头 `GET /v1/admin/dashboard/todos`
 */
export const getV1AdminDashboardTodos = /*#__PURE__*/ (
	requestData?: IGetV1AdminDashboardTodosReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminDashboardTodosRes>(prepare(getV1AdminDashboardTodosRequestConfig, requestData), ...args);
};

getV1AdminDashboardTodos.requestConfig = getV1AdminDashboardTodosRequestConfig;

const mockUrl_0_0_0_14 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_14 = '' as any;
const prodUrl_0_0_0_14 = '' as any;
const dataKey_0_0_0_14 = 'data' as any;

/**
 * 接口 I02 锁行补货或盘点 的 **请求类型**
 *
 * @分类 经营库存
 * @请求头 `POST /v1/admin/inventory/adjustments`
 */
export interface IPostV1AdminInventoryAdjustmentsReq {
	/**
	 * 规格ID，正整数十进制字符串
	 */
	variantId: string;
	/**
	 * 人员读取时的实存，0至2147483647
	 */
	expectedOnHandQuantity: number;
	/**
	 * 目标实存，不得小于最新占用；补货必须大于预期实存
	 */
	targetOnHandQuantity: number;
	/**
	 * restock补货、adjust盘点
	 */
	kind: 'restock' | 'adjust';
	/**
	 * 必填原因，1至240字符
	 */
	reason: string;
}

/**
 * 接口 I02 锁行补货或盘点 的 **返回类型**
 *
 * @分类 经营库存
 * @请求头 `POST /v1/admin/inventory/adjustments`
 */
export interface IPostV1AdminInventoryAdjustmentsRes {
	/**
	 * 调整结果
	 */
	status?: 'applied' | 'unchanged';
	/**
	 * 当前规格库存，含停用商品/规格
	 */
	balance?: {
		/**
		 * 规格ID字符串
		 */
		variantId?: string;
		/**
		 * 商品ID字符串
		 */
		productId?: string;
		/**
		 * 当前商品名称
		 */
		productName?: string;
		/**
		 * 当前规格名称
		 */
		variantName?: string;
		/**
		 * 商品状态
		 */
		productStatus?: 'draft' | 'active' | 'inactive';
		/**
		 * 规格是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数
		 */
		onHandQuantity?: number;
		/**
		 * 已占用，0至实存
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用
		 */
		availableQuantity?: number;
		/**
		 * 规格UTC更新时间
		 */
		updatedAt?: string;
	};
	/**
	 * 仅applied返回本次真实流水ID；unchanged为空
	 */
	movementId?: string;
}

/**
 * 接口 I02 锁行补货或盘点 的 **请求配置的类型**
 *
 * @分类 经营库存
 * @请求头 `POST /v1/admin/inventory/adjustments`
 */
type PostV1AdminInventoryAdjustmentsRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/inventory/adjustments', 'data', string, string, false>
>;

/**
 * 接口 I02 锁行补货或盘点 的 **请求配置**
 *
 * @分类 经营库存
 * @请求头 `POST /v1/admin/inventory/adjustments`
 */
const postV1AdminInventoryAdjustmentsRequestConfig: PostV1AdminInventoryAdjustmentsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_14,
	devUrl: devUrl_0_0_0_14,
	prodUrl: prodUrl_0_0_0_14,
	path: '/v1/admin/inventory/adjustments',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_14,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AdminInventoryAdjustments',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 I02 锁行补货或盘点 的 **请求函数**
 *
 * @分类 经营库存
 * @请求头 `POST /v1/admin/inventory/adjustments`
 */
export const postV1AdminInventoryAdjustments = /*#__PURE__*/ (
	requestData: IPostV1AdminInventoryAdjustmentsReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AdminInventoryAdjustmentsRes>(
		prepare(postV1AdminInventoryAdjustmentsRequestConfig, requestData),
		...args
	);
};

postV1AdminInventoryAdjustments.requestConfig = postV1AdminInventoryAdjustmentsRequestConfig;

/**
 * 接口 I03 分页查询不可变库存流水 的 **请求类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/stock-movements`
 */
export interface IGetV1AdminStockMovementsReq {
	page?: string;
	pageSize?: string;
	variantId?: string;
	orderId?: string;
	actorRef?: string;
	kind?: string;
	createdFrom?: string;
	createdTo?: string;
}

/**
 * 接口 I03 分页查询不可变库存流水 的 **返回类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/stock-movements`
 */
export interface IGetV1AdminStockMovementsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 流水ID字符串
		 */
		id?: string;
		/**
		 * 规格ID字符串
		 */
		variantId?: string;
		/**
		 * 商品ID字符串
		 */
		productId?: string;
		/**
		 * 当前商品名称
		 */
		productName?: string;
		/**
		 * 当前规格名称
		 */
		variantName?: string;
		/**
		 * 关联订单ID；人工补货/盘点为空
		 */
		orderId?: string;
		/**
		 * 变动类型
		 */
		kind?: 'restock' | 'adjust' | 'reserve' | 'release' | 'sale';
		/**
		 * 实存变化量，带符号整数
		 */
		onHandDelta?: number;
		/**
		 * 占用变化量，带符号整数
		 */
		reservedDelta?: number;
		/**
		 * 变动后实存
		 */
		onHandAfter?: number;
		/**
		 * 变动后占用
		 */
		reservedAfter?: number;
		/**
		 * 变动原因
		 */
		reason?: string;
		/**
		 * 稳定操作主体：admin:人员ID、customer:客户ID或system:任务名
		 */
		actorRef?: string;
		/**
		 * 操作账户；无账号客户显示昵称，系统处理显示业务名称
		 */
		actorName?: string;
		/**
		 * UTC发生时间
		 */
		createdAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 I03 分页查询不可变库存流水 的 **请求配置的类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/stock-movements`
 */
type GetV1AdminStockMovementsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/stock-movements',
		'data',
		string,
		'page' | 'pageSize' | 'variantId' | 'orderId' | 'actorRef' | 'kind' | 'createdFrom' | 'createdTo',
		false
	>
>;

/**
 * 接口 I03 分页查询不可变库存流水 的 **请求配置**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/stock-movements`
 */
const getV1AdminStockMovementsRequestConfig: GetV1AdminStockMovementsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_14,
	devUrl: devUrl_0_0_0_14,
	prodUrl: prodUrl_0_0_0_14,
	path: '/v1/admin/stock-movements',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_14,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'variantId', 'orderId', 'actorRef', 'kind', 'createdFrom', 'createdTo'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminStockMovements',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 I03 分页查询不可变库存流水 的 **请求函数**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/stock-movements`
 */
export const getV1AdminStockMovements = /*#__PURE__*/ (
	requestData: IGetV1AdminStockMovementsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminStockMovementsRes>(prepare(getV1AdminStockMovementsRequestConfig, requestData), ...args);
};

getV1AdminStockMovements.requestConfig = getV1AdminStockMovementsRequestConfig;

/**
 * 接口 I01 分页查询规格实存、占用与可售 的 **请求类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/inventory/variants`
 */
export interface IGetV1AdminInventoryVariantsReq {
	page?: string;
	pageSize?: string;
	variantId?: string;
	productId?: string;
	keyword?: string;
	soldOut?: string;
}

/**
 * 接口 I01 分页查询规格实存、占用与可售 的 **返回类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/inventory/variants`
 */
export interface IGetV1AdminInventoryVariantsRes {
	/**
	 * 当前页记录，不为空
	 */
	list?: {
		/**
		 * 规格ID字符串
		 */
		variantId?: string;
		/**
		 * 商品ID字符串
		 */
		productId?: string;
		/**
		 * 当前商品名称
		 */
		productName?: string;
		/**
		 * 当前规格名称
		 */
		variantName?: string;
		/**
		 * 商品状态
		 */
		productStatus?: 'draft' | 'active' | 'inactive';
		/**
		 * 规格是否启用
		 */
		enabled?: boolean;
		/**
		 * 实存，非负整数
		 */
		onHandQuantity?: number;
		/**
		 * 已占用，0至实存
		 */
		reservedQuantity?: number;
		/**
		 * 可售，实存减占用
		 */
		availableQuantity?: number;
		/**
		 * 规格UTC更新时间
		 */
		updatedAt?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 I01 分页查询规格实存、占用与可售 的 **请求配置的类型**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/inventory/variants`
 */
type GetV1AdminInventoryVariantsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/admin/inventory/variants',
		'data',
		string,
		'page' | 'pageSize' | 'variantId' | 'productId' | 'keyword' | 'soldOut',
		false
	>
>;

/**
 * 接口 I01 分页查询规格实存、占用与可售 的 **请求配置**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/inventory/variants`
 */
const getV1AdminInventoryVariantsRequestConfig: GetV1AdminInventoryVariantsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_14,
	devUrl: devUrl_0_0_0_14,
	prodUrl: prodUrl_0_0_0_14,
	path: '/v1/admin/inventory/variants',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_14,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'variantId', 'productId', 'keyword', 'soldOut'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminInventoryVariants',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 I01 分页查询规格实存、占用与可售 的 **请求函数**
 *
 * @分类 经营库存
 * @请求头 `GET /v1/admin/inventory/variants`
 */
export const getV1AdminInventoryVariants = /*#__PURE__*/ (
	requestData: IGetV1AdminInventoryVariantsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AdminInventoryVariantsRes>(prepare(getV1AdminInventoryVariantsRequestConfig, requestData), ...args);
};

getV1AdminInventoryVariants.requestConfig = getV1AdminInventoryVariantsRequestConfig;

const mockUrl_0_0_0_15 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_15 = '' as any;
const prodUrl_0_0_0_15 = '' as any;
const dataKey_0_0_0_15 = 'data' as any;

/**
 * 接口 S01 读取店铺设置及并发版本 的 **请求类型**
 *
 * @分类 经营店铺设置
 * @请求头 `GET /v1/admin/shop`
 */
export interface IGetV1AdminShopReq {}

/**
 * 接口 S01 读取店铺设置及并发版本 的 **返回类型**
 *
 * @分类 经营店铺设置
 * @请求头 `GET /v1/admin/shop`
 */
export interface IGetV1AdminShopRes {
	/**
	 * 单店ID字符串，固定1
	 */
	id?: string;
	/**
	 * 店铺名称
	 */
	name?: string;
	/**
	 * 配送费，整数分
	 */
	deliveryFeeCents?: number;
	/**
	 * 免配送门槛，整数分，null禁用
	 */
	freeDeliveryThresholdCents?: number;
	/**
	 * 最早送达分钟
	 */
	etaMinMinutes?: number;
	/**
	 * 最晚送达分钟
	 */
	etaMaxMinutes?: number;
	/**
	 * 付款时限，分钟
	 */
	paymentTimeoutMinutes?: number;
	/**
	 * 拼单最小人数
	 */
	groupMinMembers?: number;
	/**
	 * 拼单最大人数
	 */
	groupMaxMembers?: number;
	/**
	 * 拼单开放时长，分钟
	 */
	groupDurationMinutes?: number;
	/**
	 * 客服说明
	 */
	supportContact?: string;
	/**
	 * 用户协议链接
	 */
	userAgreementUrl?: string;
	/**
	 * 隐私政策链接
	 */
	privacyPolicyUrl?: string;
	/**
	 * 注销指引链接
	 */
	accountClosureUrl?: string;
	/**
	 * UTC更新时间；保存时作为expectedUpdatedAt
	 */
	updatedAt?: string;
}

/**
 * 接口 S01 读取店铺设置及并发版本 的 **请求配置的类型**
 *
 * @分类 经营店铺设置
 * @请求头 `GET /v1/admin/shop`
 */
type GetV1AdminShopRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/shop', 'data', string, string, true>
>;

/**
 * 接口 S01 读取店铺设置及并发版本 的 **请求配置**
 *
 * @分类 经营店铺设置
 * @请求头 `GET /v1/admin/shop`
 */
const getV1AdminShopRequestConfig: GetV1AdminShopRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_15,
	devUrl: devUrl_0_0_0_15,
	prodUrl: prodUrl_0_0_0_15,
	path: '/v1/admin/shop',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_15,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AdminShop',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 S01 读取店铺设置及并发版本 的 **请求函数**
 *
 * @分类 经营店铺设置
 * @请求头 `GET /v1/admin/shop`
 */
export const getV1AdminShop = /*#__PURE__*/ (requestData?: IGetV1AdminShopReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AdminShopRes>(prepare(getV1AdminShopRequestConfig, requestData), ...args);
};

getV1AdminShop.requestConfig = getV1AdminShopRequestConfig;

/**
 * 接口 S02 保存店铺白名单配置 的 **请求类型**
 *
 * @分类 经营店铺设置
 * @请求头 `PATCH /v1/admin/shop`
 */
export interface IPatchV1AdminShopReq {
	/**
	 * 读取时的UTC更新时间，冲突须重读
	 */
	expectedUpdatedAt: string;
	/**
	 * 店铺名称，1至80字符
	 */
	name: string;
	/**
	 * 基础配送费，整数分
	 */
	deliveryFeeCents: number;
	/**
	 * 免配送门槛，整数分；null禁用，0始终免费
	 */
	freeDeliveryThresholdCents?: number;
	/**
	 * 最早送达分钟
	 */
	etaMinMinutes: number;
	/**
	 * 最晚送达分钟，不得小于最早值
	 */
	etaMaxMinutes: number;
	/**
	 * 付款时限，分钟
	 */
	paymentTimeoutMinutes: number;
	/**
	 * 拼单最小人数
	 */
	groupMinMembers: number;
	/**
	 * 拼单最大人数，不得小于最小值
	 */
	groupMaxMembers: number;
	/**
	 * 拼单开放时长，分钟
	 */
	groupDurationMinutes: number;
	/**
	 * 客服说明，最多200字符
	 */
	supportContact?: string;
	/**
	 * 用户协议http/https链接
	 */
	userAgreementUrl?: string;
	/**
	 * 隐私政策http/https链接
	 */
	privacyPolicyUrl?: string;
	/**
	 * 注销指引http/https链接
	 */
	accountClosureUrl?: string;
}

/**
 * 接口 S02 保存店铺白名单配置 的 **返回类型**
 *
 * @分类 经营店铺设置
 * @请求头 `PATCH /v1/admin/shop`
 */
export interface IPatchV1AdminShopRes {
	/**
	 * 单店ID字符串，固定1
	 */
	id?: string;
	/**
	 * 店铺名称
	 */
	name?: string;
	/**
	 * 配送费，整数分
	 */
	deliveryFeeCents?: number;
	/**
	 * 免配送门槛，整数分，null禁用
	 */
	freeDeliveryThresholdCents?: number;
	/**
	 * 最早送达分钟
	 */
	etaMinMinutes?: number;
	/**
	 * 最晚送达分钟
	 */
	etaMaxMinutes?: number;
	/**
	 * 付款时限，分钟
	 */
	paymentTimeoutMinutes?: number;
	/**
	 * 拼单最小人数
	 */
	groupMinMembers?: number;
	/**
	 * 拼单最大人数
	 */
	groupMaxMembers?: number;
	/**
	 * 拼单开放时长，分钟
	 */
	groupDurationMinutes?: number;
	/**
	 * 客服说明
	 */
	supportContact?: string;
	/**
	 * 用户协议链接
	 */
	userAgreementUrl?: string;
	/**
	 * 隐私政策链接
	 */
	privacyPolicyUrl?: string;
	/**
	 * 注销指引链接
	 */
	accountClosureUrl?: string;
	/**
	 * UTC更新时间；保存时作为expectedUpdatedAt
	 */
	updatedAt?: string;
}

/**
 * 接口 S02 保存店铺白名单配置 的 **请求配置的类型**
 *
 * @分类 经营店铺设置
 * @请求头 `PATCH /v1/admin/shop`
 */
type PatchV1AdminShopRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/admin/shop', 'data', string, string, false>
>;

/**
 * 接口 S02 保存店铺白名单配置 的 **请求配置**
 *
 * @分类 经营店铺设置
 * @请求头 `PATCH /v1/admin/shop`
 */
const patchV1AdminShopRequestConfig: PatchV1AdminShopRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_15,
	devUrl: devUrl_0_0_0_15,
	prodUrl: prodUrl_0_0_0_15,
	path: '/v1/admin/shop',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_15,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1AdminShop',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 S02 保存店铺白名单配置 的 **请求函数**
 *
 * @分类 经营店铺设置
 * @请求头 `PATCH /v1/admin/shop`
 */
export const patchV1AdminShop = /*#__PURE__*/ (requestData: IPatchV1AdminShopReq, ...args: UserRequestRestArgs) => {
	return request<IPatchV1AdminShopRes>(prepare(patchV1AdminShopRequestConfig, requestData), ...args);
};

patchV1AdminShop.requestConfig = patchV1AdminShopRequestConfig;

const mockUrl_0_0_0_17 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_17 = '' as any;
const prodUrl_0_0_0_17 = '' as any;
const dataKey_0_0_0_17 = 'data' as any;

/**
 * 接口 查询用户列表 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users`
 */
export interface IGetV1UsersReq {
	/**
	 * 页码，从 1 开始
	 */
	page?: string;
	/**
	 * 每页数量，范围 1 到 100
	 */
	pageSize?: string;
	/**
	 * 按用户名或昵称模糊查询
	 */
	username?: string;
	/**
	 * 用户状态：0 禁用，1 启用
	 */
	status?: string;
}

/**
 * 接口 查询用户列表 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users`
 */
export interface IGetV1UsersRes {
	/**
	 * 用户列表
	 */
	list?: {
		/**
		 * 用户 ID
		 */
		id?: number;
		/**
		 * 用户名
		 */
		username?: string;
		/**
		 * 昵称
		 */
		nickname?: string;
		/**
		 * 邮箱
		 */
		email?: string;
		/**
		 * 手机号
		 */
		phone?: string;
		/**
		 * 头像地址
		 */
		avatar?: string;
		/**
		 * 角色编码列表
		 */
		roleCodes?: string[];
		/**
		 * 状态：0 禁用，1 启用
		 */
		status?: number;
		/**
		 * 最后登录时间，UTC
		 */
		lastLogin?: string;
	}[];
	pagination?: {
		/**
		 * 当前页码
		 */
		page?: number;
		/**
		 * 每页数量
		 */
		pageSize?: number;
		/**
		 * 记录总数
		 */
		total?: number;
		/**
		 * 总页数
		 */
		totalPages?: number;
	};
}

/**
 * 接口 查询用户列表 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users`
 */
type GetV1UsersRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/users',
		'data',
		string,
		'page' | 'pageSize' | 'username' | 'status',
		false
	>
>;

/**
 * 接口 查询用户列表 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users`
 */
const getV1UsersRequestConfig: GetV1UsersRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_17,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'username', 'status'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1Users',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 查询用户列表 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users`
 */
export const getV1Users = /*#__PURE__*/ (requestData: IGetV1UsersReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1UsersRes>(prepare(getV1UsersRequestConfig, requestData), ...args);
};

getV1Users.requestConfig = getV1UsersRequestConfig;

/**
 * 接口 创建用户 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `POST /v1/users`
 */
export interface IPostV1UsersReq {
	/**
	 * 用户名
	 */
	username: string;
	/**
	 * 密码，至少 6 位；省略时使用系统默认密码
	 */
	password?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号，6 至 20 位数字
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 分配的角色编码列表，省略时为空列表
	 */
	roleCodes?: string[];
}

/**
 * 接口 创建用户 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `POST /v1/users`
 */
export interface IPostV1UsersRes {
	/**
	 * 用户 ID
	 */
	id?: number;
	/**
	 * 用户名
	 */
	username?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 角色编码列表
	 */
	roleCodes?: string[];
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
}

/**
 * 接口 创建用户 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `POST /v1/users`
 */
type PostV1UsersRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/users', 'data', string, string, false>
>;

/**
 * 接口 创建用户 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `POST /v1/users`
 */
const postV1UsersRequestConfig: PostV1UsersRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_17,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1Users',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 创建用户 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `POST /v1/users`
 */
export const postV1Users = /*#__PURE__*/ (requestData: IPostV1UsersReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1UsersRes>(prepare(postV1UsersRequestConfig, requestData), ...args);
};

postV1Users.requestConfig = postV1UsersRequestConfig;

/**
 * 接口 获取用户详情 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/{id}`
 */
export interface IGetV1UsersByIdReq {
	/**
	 * 用户 ID，必须为正整数
	 */
	id: string;
}

/**
 * 接口 获取用户详情 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/{id}`
 */
export interface IGetV1UsersByIdRes {
	/**
	 * 用户 ID
	 */
	id?: number;
	/**
	 * 用户名
	 */
	username?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 角色编码列表
	 */
	roleCodes?: string[];
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
}

/**
 * 接口 获取用户详情 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/{id}`
 */
type GetV1UsersByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/users/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 获取用户详情 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/{id}`
 */
const getV1UsersByIdRequestConfig: GetV1UsersByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users/{id}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_17,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1UsersById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 获取用户详情 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/{id}`
 */
export const getV1UsersById = /*#__PURE__*/ (requestData: IGetV1UsersByIdReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1UsersByIdRes>(prepare(getV1UsersByIdRequestConfig, requestData), ...args);
};

getV1UsersById.requestConfig = getV1UsersByIdRequestConfig;

/**
 * 接口 删除用户 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `DELETE /v1/users/{id}`
 */
export interface IDeleteV1UsersByIdReq {
	/**
	 * 用户 ID，必须为正整数
	 */
	id: string;
}

/**
 * 接口 删除用户 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `DELETE /v1/users/{id}`
 */
export type IDeleteV1UsersByIdRes = any;

/**
 * 接口 删除用户 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `DELETE /v1/users/{id}`
 */
type DeleteV1UsersByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/users/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 删除用户 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `DELETE /v1/users/{id}`
 */
const deleteV1UsersByIdRequestConfig: DeleteV1UsersByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users/{id}',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_17,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1UsersById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 删除用户 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `DELETE /v1/users/{id}`
 */
export const deleteV1UsersById = /*#__PURE__*/ (requestData: IDeleteV1UsersByIdReq, ...args: UserRequestRestArgs) => {
	return request<IDeleteV1UsersByIdRes>(prepare(deleteV1UsersByIdRequestConfig, requestData), ...args);
};

deleteV1UsersById.requestConfig = deleteV1UsersByIdRequestConfig;

/**
 * 接口 更新用户 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `PATCH /v1/users/{id}`
 */
export interface IPatchV1UsersByIdReq {
	/**
	 * 用户名
	 */
	username?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号，6 至 20 位数字
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
	/**
	 * 角色编码列表；提供时替换现有角色
	 */
	roleCodes?: string[];
	/**
	 * 用户 ID，必须为正整数
	 */
	id: string;
}

/**
 * 接口 更新用户 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `PATCH /v1/users/{id}`
 */
export interface IPatchV1UsersByIdRes {
	/**
	 * 用户 ID
	 */
	id?: number;
	/**
	 * 用户名
	 */
	username?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 角色编码列表
	 */
	roleCodes?: string[];
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
}

/**
 * 接口 更新用户 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `PATCH /v1/users/{id}`
 */
type PatchV1UsersByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/users/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 更新用户 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `PATCH /v1/users/{id}`
 */
const patchV1UsersByIdRequestConfig: PatchV1UsersByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_17,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1UsersById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 更新用户 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `PATCH /v1/users/{id}`
 */
export const patchV1UsersById = /*#__PURE__*/ (requestData: IPatchV1UsersByIdReq, ...args: UserRequestRestArgs) => {
	return request<IPatchV1UsersByIdRes>(prepare(patchV1UsersByIdRequestConfig, requestData), ...args);
};

patchV1UsersById.requestConfig = patchV1UsersByIdRequestConfig;

/**
 * 接口 导出用户列表 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/export`
 */
export interface IGetV1UsersExportReq {
	/**
	 * 按用户名或昵称模糊查询
	 */
	username?: string;
	/**
	 * 用户状态：0 禁用，1 启用
	 */
	status?: string;
}

/**
 * 接口 导出用户列表 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/export`
 */
export type IGetV1UsersExportRes = any;

/**
 * 接口 导出用户列表 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/export`
 */
type GetV1UsersExportRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/users/export', 'data', string, 'username' | 'status', false>
>;

/**
 * 接口 导出用户列表 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/export`
 */
const getV1UsersExportRequestConfig: GetV1UsersExportRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/users/export',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_17,
	paramNames: [],
	queryNames: ['username', 'status'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1UsersExport',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 导出用户列表 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/users/export`
 */
export const getV1UsersExport = /*#__PURE__*/ (requestData: IGetV1UsersExportReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1UsersExportRes>(prepare(getV1UsersExportRequestConfig, requestData), ...args);
};

getV1UsersExport.requestConfig = getV1UsersExportRequestConfig;

/**
 * 接口 获取当前用户 的 **请求类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/me`
 */
export interface IGetV1MeReq {}

/**
 * 接口 获取当前用户 的 **返回类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/me`
 */
export interface IGetV1MeRes {
	/**
	 * 用户 ID
	 */
	id?: number;
	/**
	 * 用户名
	 */
	username?: string;
	/**
	 * 昵称
	 */
	nickname?: string;
	/**
	 * 邮箱
	 */
	email?: string;
	/**
	 * 手机号
	 */
	phone?: string;
	/**
	 * 头像地址
	 */
	avatar?: string;
	/**
	 * 角色编码列表
	 */
	roleCodes?: string[];
	/**
	 * 状态：0 禁用，1 启用
	 */
	status?: number;
}

/**
 * 接口 获取当前用户 的 **请求配置的类型**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/me`
 */
type GetV1MeRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me', 'data', string, string, true>
>;

/**
 * 接口 获取当前用户 的 **请求配置**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/me`
 */
const getV1MeRequestConfig: GetV1MeRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_17,
	devUrl: devUrl_0_0_0_17,
	prodUrl: prodUrl_0_0_0_17,
	path: '/v1/me',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_17,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1Me',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 获取当前用户 的 **请求函数**
 *
 * @分类 用户管理
 * @请求头 `GET /v1/me`
 */
export const getV1Me = /*#__PURE__*/ (requestData?: IGetV1MeReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1MeRes>(prepare(getV1MeRequestConfig, requestData), ...args);
};

getV1Me.requestConfig = getV1MeRequestConfig;

const mockUrl_0_0_0_18 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_18 = '' as any;
const prodUrl_0_0_0_18 = '' as any;
const dataKey_0_0_0_18 = 'data' as any;

/**
 * 接口 重置页面生成工作区 的 **请求类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/reset`
 */
export interface IPostV1AiPageAgentResetReq {}

/**
 * 接口 重置页面生成工作区 的 **返回类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/reset`
 */
export interface IPostV1AiPageAgentResetRes {
	messages: {
		/**
		 * 消息角色
		 */
		role: 'user' | 'assistant';
		/**
		 * 消息内容（用户最多 4000 字符，助手最多 8000 字符）
		 */
		content: string;
		/**
		 * 模型返回的独立推理内容，与回复正文分开保存
		 */
		reasoningContent: string;
	}[];
	/**
	 * 受约束的页面结构描述
	 */
	pageSpec: {
		pageKey: string;
		title: string;
		fields: {
			key: string;
			label: string;
			/**
			 * 字段组件类型
			 */
			kind: 'input' | 'number' | 'select' | 'radio';
			required: boolean;
			searchable: boolean;
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			/**
			 * 控件默认标量值
			 */
			defaultValue: string | number | null;
		}[];
		/**
		 * 页面操作
		 */
		actions: ('create' | 'edit' | 'delete' | 'detail')[];
		/**
		 * 表单列数
		 */
		formColumns: number;
		/**
		 * 受约束的表格配置
		 */
		table: {
			border: boolean;
			stripe: boolean;
			size: 'small' | 'default' | 'large';
			showHeader: boolean;
			height: number | null;
		};
		/**
		 * 预览分页配置
		 */
		pagination: {
			enabled: boolean;
			pageSize: number;
			pageSizes: number[];
			background: boolean;
		};
		/**
		 * 预览表单配置
		 */
		form: {
			labelPosition: 'left' | 'right' | 'top';
			labelWidth: number;
			size: 'small' | 'default' | 'large';
			disabled: boolean;
		};
		/**
		 * 可选合成数据，最多 100 行；字段值为字符串、数字或 null
		 */
		sampleData: {}[] | null;
	};
	/**
	 * 根据 PageSpec 编译出的安全预览数据
	 */
	preview: {
		columns: {
			key: string;
			label: string;
			/**
			 * 组件类型
			 */
			type: 'input' | 'number' | 'select' | 'radio';
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		filters: {
			key: string;
			label: string;
			/**
			 * 组件类型
			 */
			type: 'input' | 'number' | 'select' | 'radio';
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		form: {
			key: string;
			label: string;
			type: 'input' | 'number' | 'select' | 'radio';
			required: boolean;
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		/**
		 * 页面操作
		 */
		actions: ('create' | 'edit' | 'delete' | 'detail')[];
		formColumns: number;
		/**
		 * 合成行；除 id 外键为字段 key，值为标量
		 */
		rows: {}[];
		total: number;
	};
}

/**
 * 接口 重置页面生成工作区 的 **请求配置的类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/reset`
 */
type PostV1AiPageAgentResetRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/page-agent/reset', 'data', string, string, true>
>;

/**
 * 接口 重置页面生成工作区 的 **请求配置**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/reset`
 */
const postV1AiPageAgentResetRequestConfig: PostV1AiPageAgentResetRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_18,
	devUrl: devUrl_0_0_0_18,
	prodUrl: prodUrl_0_0_0_18,
	path: '/v1/ai/page-agent/reset',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_18,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AiPageAgentReset',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 重置页面生成工作区 的 **请求函数**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/reset`
 */
export const postV1AiPageAgentReset = /*#__PURE__*/ (requestData?: IPostV1AiPageAgentResetReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AiPageAgentResetRes>(prepare(postV1AiPageAgentResetRequestConfig, requestData), ...args);
};

postV1AiPageAgentReset.requestConfig = postV1AiPageAgentResetRequestConfig;

/**
 * 接口 发送页面生成消息 的 **请求类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/messages/stream`
 */
export interface IPostV1AiPageAgentMessagesStreamReq {
	/**
	 * 用户对页面的自然语言描述
	 */
	content: string;
}

/**
 * 接口 发送页面生成消息 的 **返回类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/messages/stream`
 */
export interface IPostV1AiPageAgentMessagesStreamRes {
	[k: string]: unknown;
}

/**
 * 接口 发送页面生成消息 的 **请求配置的类型**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/messages/stream`
 */
type PostV1AiPageAgentMessagesStreamRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/page-agent/messages/stream', 'data', string, string, false>
>;

/**
 * 接口 发送页面生成消息 的 **请求配置**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/messages/stream`
 */
const postV1AiPageAgentMessagesStreamRequestConfig: PostV1AiPageAgentMessagesStreamRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_18,
	devUrl: devUrl_0_0_0_18,
	prodUrl: prodUrl_0_0_0_18,
	path: '/v1/ai/page-agent/messages/stream',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_18,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AiPageAgentMessagesStream',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 发送页面生成消息 的 **请求函数**
 *
 * @分类 AI 页面生成
 * @请求头 `POST /v1/ai/page-agent/messages/stream`
 */
export const postV1AiPageAgentMessagesStream = /*#__PURE__*/ (
	requestData: IPostV1AiPageAgentMessagesStreamReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiPageAgentMessagesStreamRes>(
		prepare(postV1AiPageAgentMessagesStreamRequestConfig, requestData),
		...args
	);
};

postV1AiPageAgentMessagesStream.requestConfig = postV1AiPageAgentMessagesStreamRequestConfig;

/**
 * 接口 恢复页面生成工作区 的 **请求类型**
 *
 * @分类 AI 页面生成
 * @请求头 `GET /v1/ai/page-agent/workspace`
 */
export interface IGetV1AiPageAgentWorkspaceReq {}

/**
 * 接口 恢复页面生成工作区 的 **返回类型**
 *
 * @分类 AI 页面生成
 * @请求头 `GET /v1/ai/page-agent/workspace`
 */
export interface IGetV1AiPageAgentWorkspaceRes {
	messages: {
		/**
		 * 消息角色
		 */
		role: 'user' | 'assistant';
		/**
		 * 消息内容（用户最多 4000 字符，助手最多 8000 字符）
		 */
		content: string;
		/**
		 * 模型返回的独立推理内容，与回复正文分开保存
		 */
		reasoningContent: string;
	}[];
	/**
	 * 受约束的页面结构描述
	 */
	pageSpec: {
		pageKey: string;
		title: string;
		fields: {
			key: string;
			label: string;
			/**
			 * 字段组件类型
			 */
			kind: 'input' | 'number' | 'select' | 'radio';
			required: boolean;
			searchable: boolean;
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			/**
			 * 控件默认标量值
			 */
			defaultValue: string | number | null;
		}[];
		/**
		 * 页面操作
		 */
		actions: ('create' | 'edit' | 'delete' | 'detail')[];
		/**
		 * 表单列数
		 */
		formColumns: number;
		/**
		 * 受约束的表格配置
		 */
		table: {
			border: boolean;
			stripe: boolean;
			size: 'small' | 'default' | 'large';
			showHeader: boolean;
			height: number | null;
		};
		/**
		 * 预览分页配置
		 */
		pagination: {
			enabled: boolean;
			pageSize: number;
			pageSizes: number[];
			background: boolean;
		};
		/**
		 * 预览表单配置
		 */
		form: {
			labelPosition: 'left' | 'right' | 'top';
			labelWidth: number;
			size: 'small' | 'default' | 'large';
			disabled: boolean;
		};
		/**
		 * 可选合成数据，最多 100 行；字段值为字符串、数字或 null
		 */
		sampleData: {}[] | null;
	};
	/**
	 * 根据 PageSpec 编译出的安全预览数据
	 */
	preview: {
		columns: {
			key: string;
			label: string;
			/**
			 * 组件类型
			 */
			type: 'input' | 'number' | 'select' | 'radio';
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		filters: {
			key: string;
			label: string;
			/**
			 * 组件类型
			 */
			type: 'input' | 'number' | 'select' | 'radio';
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		form: {
			key: string;
			label: string;
			type: 'input' | 'number' | 'select' | 'radio';
			required: boolean;
			options: {
				label: string;
				value: string;
				/**
				 * 可选颜色
				 */
				color: string | null;
			}[];
			/**
			 * 预览列配置
			 */
			column: {
				width: number | null;
				minWidth: number;
				align: 'left' | 'center' | 'right';
				fixed: ('left' | 'right') | null;
				sortable: boolean;
				showOverflowTooltip: boolean;
			};
			/**
			 * 已有控件支持的声明式属性
			 */
			attrs: {
				placeholder: string | null;
				clearable: boolean;
				disabled: boolean;
				maxlength: number | null;
				min: number | null;
				max: number | null;
				step: number | null;
				precision: number | null;
			};
			defaultValue: string | number | null;
		}[];
		/**
		 * 页面操作
		 */
		actions: ('create' | 'edit' | 'delete' | 'detail')[];
		formColumns: number;
		/**
		 * 合成行；除 id 外键为字段 key，值为标量
		 */
		rows: {}[];
		total: number;
	};
}

/**
 * 接口 恢复页面生成工作区 的 **请求配置的类型**
 *
 * @分类 AI 页面生成
 * @请求头 `GET /v1/ai/page-agent/workspace`
 */
type GetV1AiPageAgentWorkspaceRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/page-agent/workspace', 'data', string, string, true>
>;

/**
 * 接口 恢复页面生成工作区 的 **请求配置**
 *
 * @分类 AI 页面生成
 * @请求头 `GET /v1/ai/page-agent/workspace`
 */
const getV1AiPageAgentWorkspaceRequestConfig: GetV1AiPageAgentWorkspaceRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_18,
	devUrl: devUrl_0_0_0_18,
	prodUrl: prodUrl_0_0_0_18,
	path: '/v1/ai/page-agent/workspace',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_18,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiPageAgentWorkspace',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 恢复页面生成工作区 的 **请求函数**
 *
 * @分类 AI 页面生成
 * @请求头 `GET /v1/ai/page-agent/workspace`
 */
export const getV1AiPageAgentWorkspace = /*#__PURE__*/ (
	requestData?: IGetV1AiPageAgentWorkspaceReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiPageAgentWorkspaceRes>(prepare(getV1AiPageAgentWorkspaceRequestConfig, requestData), ...args);
};

getV1AiPageAgentWorkspace.requestConfig = getV1AiPageAgentWorkspaceRequestConfig;

const mockUrl_0_0_0_20 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_20 = '' as any;
const prodUrl_0_0_0_20 = '' as any;
const dataKey_0_0_0_20 = 'data' as any;

/**
 * 接口 上传单个文件 的 **请求类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files`
 */
export interface IPostV1FilesReq {
	/**
	 * 公开文件根目录下的相对目录；省略时为 uploads。
	 */
	path?: string;
	[k: string]: unknown;
}

/**
 * 接口 上传单个文件 的 **返回类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files`
 */
export interface IPostV1FilesRes {
	/**
	 * 可公开访问的文件相对 URL。
	 */
	url?: string;
	/**
	 * 服务端生成的文件名。
	 */
	filename?: string;
	/**
	 * 上传时的文件名。
	 */
	originalName?: string;
	/**
	 * 文件字节数。
	 */
	size?: number;
	/**
	 * 上传文件的媒体类型。
	 */
	mimetype?: string;
}

/**
 * 接口 上传单个文件 的 **请求配置的类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files`
 */
type PostV1FilesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/files', 'data', string, 'path', false>
>;

/**
 * 接口 上传单个文件 的 **请求配置**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files`
 */
const postV1FilesRequestConfig: PostV1FilesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_20,
	devUrl: devUrl_0_0_0_20,
	prodUrl: prodUrl_0_0_0_20,
	path: '/v1/files',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_20,
	paramNames: [],
	queryNames: ['path'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1Files',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 上传单个文件 的 **请求函数**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files`
 */
export const postV1Files = /*#__PURE__*/ (requestData: IPostV1FilesReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1FilesRes>(prepare(postV1FilesRequestConfig, requestData), ...args);
};

postV1Files.requestConfig = postV1FilesRequestConfig;

/**
 * 接口 删除文件 的 **请求类型**
 *
 * @分类 文件管理
 * @请求头 `DELETE /v1/files`
 */
export interface IDeleteV1FilesReq {
	/**
	 * 上传结果中的文件 URL 路径，仅允许删除公开文件目录内的文件。
	 */
	filePath: string;
}

/**
 * 接口 删除文件 的 **返回类型**
 *
 * @分类 文件管理
 * @请求头 `DELETE /v1/files`
 */
export type IDeleteV1FilesRes = any;

/**
 * 接口 删除文件 的 **请求配置的类型**
 *
 * @分类 文件管理
 * @请求头 `DELETE /v1/files`
 */
type DeleteV1FilesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/files', 'data', string, string, false>
>;

/**
 * 接口 删除文件 的 **请求配置**
 *
 * @分类 文件管理
 * @请求头 `DELETE /v1/files`
 */
const deleteV1FilesRequestConfig: DeleteV1FilesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_20,
	devUrl: devUrl_0_0_0_20,
	prodUrl: prodUrl_0_0_0_20,
	path: '/v1/files',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_20,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1Files',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 删除文件 的 **请求函数**
 *
 * @分类 文件管理
 * @请求头 `DELETE /v1/files`
 */
export const deleteV1Files = /*#__PURE__*/ (requestData: IDeleteV1FilesReq, ...args: UserRequestRestArgs) => {
	return request<IDeleteV1FilesRes>(prepare(deleteV1FilesRequestConfig, requestData), ...args);
};

deleteV1Files.requestConfig = deleteV1FilesRequestConfig;

/**
 * 接口 批量上传文件 的 **请求类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files/batch`
 */
export interface IPostV1FilesBatchReq {
	/**
	 * 公开文件根目录下的相对目录；省略时为 uploads。
	 */
	path?: string;
	[k: string]: unknown;
}

/**
 * 接口 批量上传文件 的 **返回类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files/batch`
 */
export type IPostV1FilesBatchRes = {
	/**
	 * 可公开访问的文件相对 URL。
	 */
	url?: string;
	/**
	 * 服务端生成的文件名。
	 */
	filename?: string;
	/**
	 * 上传时的文件名。
	 */
	originalName?: string;
	/**
	 * 文件字节数。
	 */
	size?: number;
	/**
	 * 上传文件的媒体类型。
	 */
	mimetype?: string;
}[];

/**
 * 接口 批量上传文件 的 **请求配置的类型**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files/batch`
 */
type PostV1FilesBatchRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/files/batch', 'data', string, 'path', false>
>;

/**
 * 接口 批量上传文件 的 **请求配置**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files/batch`
 */
const postV1FilesBatchRequestConfig: PostV1FilesBatchRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_20,
	devUrl: devUrl_0_0_0_20,
	prodUrl: prodUrl_0_0_0_20,
	path: '/v1/files/batch',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_20,
	paramNames: [],
	queryNames: ['path'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1FilesBatch',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 批量上传文件 的 **请求函数**
 *
 * @分类 文件管理
 * @请求头 `POST /v1/files/batch`
 */
export const postV1FilesBatch = /*#__PURE__*/ (requestData: IPostV1FilesBatchReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1FilesBatchRes>(prepare(postV1FilesBatchRequestConfig, requestData), ...args);
};

postV1FilesBatch.requestConfig = postV1FilesBatchRequestConfig;

const mockUrl_0_0_0_21 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_21 = '' as any;
const prodUrl_0_0_0_21 = '' as any;
const dataKey_0_0_0_21 = 'data' as any;

/**
 * 接口 查询知识库列表 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases`
 */
export interface IGetV1AiKnowledgeBasesReq {
	page?: string;
	pageSize?: string;
}

/**
 * 接口 查询知识库列表 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases`
 */
export interface IGetV1AiKnowledgeBasesRes {
	items?: {
		id?: string;
		name?: string;
		description?: string;
		status?: 'active' | 'disabled' | 'deleted';
		embeddingModel?: string;
		embeddingDimension?: number;
		chunkSize?: number;
		chunkOverlap?: number;
		documentCount?: number;
		readyDocumentCount?: number;
		createdAt?: string;
		updatedAt?: string;
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询知识库列表 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases`
 */
type GetV1AiKnowledgeBasesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/knowledge-bases', 'data', string, 'page' | 'pageSize', false>
>;

/**
 * 接口 查询知识库列表 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases`
 */
const getV1AiKnowledgeBasesRequestConfig: GetV1AiKnowledgeBasesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/knowledge-bases',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: [],
	queryNames: ['page', 'pageSize'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiKnowledgeBases',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询知识库列表 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases`
 */
export const getV1AiKnowledgeBases = /*#__PURE__*/ (requestData: IGetV1AiKnowledgeBasesReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AiKnowledgeBasesRes>(prepare(getV1AiKnowledgeBasesRequestConfig, requestData), ...args);
};

getV1AiKnowledgeBases.requestConfig = getV1AiKnowledgeBasesRequestConfig;

/**
 * 接口 创建知识库 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases`
 */
export interface IPostV1AiKnowledgeBasesReq {
	name: string;
	description?: string;
}

/**
 * 接口 创建知识库 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases`
 */
export interface IPostV1AiKnowledgeBasesRes {
	[k: string]: unknown;
}

/**
 * 接口 创建知识库 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases`
 */
type PostV1AiKnowledgeBasesRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/knowledge-bases', 'data', string, string, false>
>;

/**
 * 接口 创建知识库 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases`
 */
const postV1AiKnowledgeBasesRequestConfig: PostV1AiKnowledgeBasesRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/knowledge-bases',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AiKnowledgeBases',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 创建知识库 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases`
 */
export const postV1AiKnowledgeBases = /*#__PURE__*/ (requestData: IPostV1AiKnowledgeBasesReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AiKnowledgeBasesRes>(prepare(postV1AiKnowledgeBasesRequestConfig, requestData), ...args);
};

postV1AiKnowledgeBases.requestConfig = postV1AiKnowledgeBasesRequestConfig;

/**
 * 接口 预览知识库检索 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewReq {
	query: string;
	topK?: number;
	knowledgeBaseId: string;
}

/**
 * 接口 预览知识库检索 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRes {
	[k: string]: unknown;
}

/**
 * 接口 预览知识库检索 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview`
 */
type PostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview',
		'data',
		'knowledgeBaseId',
		string,
		false
	>
>;

/**
 * 接口 预览知识库检索 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview`
 */
const postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRequestConfig: PostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreview',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 预览知识库检索 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview`
 */
export const postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreview = /*#__PURE__*/ (
	requestData: IPostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRes>(
		prepare(postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRequestConfig, requestData),
		...args
	);
};

postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreview.requestConfig =
	postV1AiKnowledgeBasesByKnowledgeBaseIdRetrievalPreviewRequestConfig;

/**
 * 接口 查询知识库文档列表 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsReq {
	page?: string;
	pageSize?: string;
	knowledgeBaseId: string;
}

/**
 * 接口 查询知识库文档列表 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRes {
	items?: {
		id?: string;
		knowledgeBaseId?: string;
		fileName?: string;
		mimeType?: string;
		fileSize?: number;
		status?: string;
		activeGeneration?: number;
		latestGeneration?: number;
		chunkCount?: number;
		pageCount?: number;
		createdAt?: string;
		updatedAt?: string;
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询知识库文档列表 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
type GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/documents',
		'data',
		'knowledgeBaseId',
		'page' | 'pageSize',
		false
	>
>;

/**
 * 接口 查询知识库文档列表 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
const getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig: GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/documents',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId'],
		queryNames: ['page', 'pageSize'],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiKnowledgeBasesByKnowledgeBaseIdDocuments',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询知识库文档列表 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export const getV1AiKnowledgeBasesByKnowledgeBaseIdDocuments = /*#__PURE__*/ (
	requestData: IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRes>(
		prepare(getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig, requestData),
		...args
	);
};

getV1AiKnowledgeBasesByKnowledgeBaseIdDocuments.requestConfig = getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig;

/**
 * 接口 上传知识库文档 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsReq {
	knowledgeBaseId: string;
	[k: string]: unknown;
}

/**
 * 接口 上传知识库文档 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRes {
	id?: string;
	knowledgeBaseId?: string;
	fileName?: string;
	mimeType?: string;
	fileSize?: number;
	status?: string;
	activeGeneration?: number;
	latestGeneration?: number;
	chunkCount?: number;
	pageCount?: number;
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 上传知识库文档 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
type PostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/documents',
		'data',
		'knowledgeBaseId',
		string,
		false
	>
>;

/**
 * 接口 上传知识库文档 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
const postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig: PostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/documents',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiKnowledgeBasesByKnowledgeBaseIdDocuments',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 上传知识库文档 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`
 */
export const postV1AiKnowledgeBasesByKnowledgeBaseIdDocuments = /*#__PURE__*/ (
	requestData: IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRes>(
		prepare(postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig, requestData),
		...args
	);
};

postV1AiKnowledgeBasesByKnowledgeBaseIdDocuments.requestConfig = postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsRequestConfig;

/**
 * 接口 重新建立文档索引 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexReq {
	knowledgeBaseId: string;
	documentId: string;
}

/**
 * 接口 重新建立文档索引 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`
 */
export interface IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRes {
	id?: string;
	knowledgeBaseId?: string;
	fileName?: string;
	mimeType?: string;
	fileSize?: number;
	status?: string;
	activeGeneration?: number;
	latestGeneration?: number;
	chunkCount?: number;
	pageCount?: number;
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 重新建立文档索引 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`
 */
type PostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex',
		'data',
		'knowledgeBaseId' | 'documentId',
		string,
		false
	>
>;

/**
 * 接口 重新建立文档索引 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`
 */
const postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRequestConfig: PostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.raw,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId', 'documentId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindex',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 重新建立文档索引 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`
 */
export const postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindex = /*#__PURE__*/ (
	requestData: IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRes>(
		prepare(postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRequestConfig, requestData),
		...args
	);
};

postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindex.requestConfig =
	postV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReindexRequestConfig;

/**
 * 接口 查询 AI 会话列表 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations`
 */
export interface IGetV1AiConversationsReq {
	page?: string;
	pageSize?: string;
	mode?: string;
	knowledgeBaseId?: string;
}

/**
 * 接口 查询 AI 会话列表 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations`
 */
export interface IGetV1AiConversationsRes {
	items?: {
		conversationId?: string;
		title?: string;
		knowledgeBaseId?: string;
		model?: string;
		status?: 'active' | 'archived';
		createdAt?: string;
		updatedAt?: string;
	}[];
	total?: number;
	page?: number;
	pageSize?: number;
}

/**
 * 接口 查询 AI 会话列表 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations`
 */
type GetV1AiConversationsRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations',
		'data',
		string,
		'page' | 'pageSize' | 'mode' | 'knowledgeBaseId',
		false
	>
>;

/**
 * 接口 查询 AI 会话列表 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations`
 */
const getV1AiConversationsRequestConfig: GetV1AiConversationsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/conversations',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: [],
	queryNames: ['page', 'pageSize', 'mode', 'knowledgeBaseId'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiConversations',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询 AI 会话列表 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations`
 */
export const getV1AiConversations = /*#__PURE__*/ (requestData: IGetV1AiConversationsReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1AiConversationsRes>(prepare(getV1AiConversationsRequestConfig, requestData), ...args);
};

getV1AiConversations.requestConfig = getV1AiConversationsRequestConfig;

/**
 * 接口 创建 AI 会话 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations`
 */
export interface IPostV1AiConversationsReq {
	title?: string;
	knowledgeBaseId?: string;
	model?: string;
}

/**
 * 接口 创建 AI 会话 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations`
 */
export interface IPostV1AiConversationsRes {
	conversationId?: string;
	title?: string;
	knowledgeBaseId?: string;
	model?: string;
	status?: 'active' | 'archived';
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 创建 AI 会话 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations`
 */
type PostV1AiConversationsRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/ai/conversations', 'data', string, string, false>
>;

/**
 * 接口 创建 AI 会话 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations`
 */
const postV1AiConversationsRequestConfig: PostV1AiConversationsRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/conversations',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1AiConversations',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 创建 AI 会话 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations`
 */
export const postV1AiConversations = /*#__PURE__*/ (requestData: IPostV1AiConversationsReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1AiConversationsRes>(prepare(postV1AiConversationsRequestConfig, requestData), ...args);
};

postV1AiConversations.requestConfig = postV1AiConversationsRequestConfig;

/**
 * 接口 发送 AI 会话消息 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations/{conversationId}/messages/stream`
 */
export interface IPostV1AiConversationsByConversationIdMessagesStreamReq {
	clientRequestId: string;
	content: string;
	conversationId: string;
}

/**
 * 接口 发送 AI 会话消息 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations/{conversationId}/messages/stream`
 */
export interface IPostV1AiConversationsByConversationIdMessagesStreamRes {
	[k: string]: unknown;
}

/**
 * 接口 发送 AI 会话消息 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations/{conversationId}/messages/stream`
 */
type PostV1AiConversationsByConversationIdMessagesStreamRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations/{conversationId}/messages/stream',
		'data',
		'conversationId',
		string,
		false
	>
>;

/**
 * 接口 发送 AI 会话消息 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations/{conversationId}/messages/stream`
 */
const postV1AiConversationsByConversationIdMessagesStreamRequestConfig: PostV1AiConversationsByConversationIdMessagesStreamRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/conversations/{conversationId}/messages/stream',
		method: Method.POST,
		requestHeaders: {},
		requestBodyType: RequestBodyType.json,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['conversationId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'postV1AiConversationsByConversationIdMessagesStream',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 发送 AI 会话消息 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `POST /v1/ai/conversations/{conversationId}/messages/stream`
 */
export const postV1AiConversationsByConversationIdMessagesStream = /*#__PURE__*/ (
	requestData: IPostV1AiConversationsByConversationIdMessagesStreamReq,
	...args: UserRequestRestArgs
) => {
	return request<IPostV1AiConversationsByConversationIdMessagesStreamRes>(
		prepare(postV1AiConversationsByConversationIdMessagesStreamRequestConfig, requestData),
		...args
	);
};

postV1AiConversationsByConversationIdMessagesStream.requestConfig =
	postV1AiConversationsByConversationIdMessagesStreamRequestConfig;

/**
 * 接口 查询 AI 会话详情 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}`
 */
export interface IGetV1AiConversationsByConversationIdReq {
	conversationId: string;
}

/**
 * 接口 查询 AI 会话详情 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}`
 */
export interface IGetV1AiConversationsByConversationIdRes {
	conversationId?: string;
	title?: string;
	knowledgeBaseId?: string;
	model?: string;
	status?: 'active' | 'archived';
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 查询 AI 会话详情 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}`
 */
type GetV1AiConversationsByConversationIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations/{conversationId}',
		'data',
		'conversationId',
		string,
		false
	>
>;

/**
 * 接口 查询 AI 会话详情 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}`
 */
const getV1AiConversationsByConversationIdRequestConfig: GetV1AiConversationsByConversationIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/conversations/{conversationId}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: ['conversationId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiConversationsByConversationId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询 AI 会话详情 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}`
 */
export const getV1AiConversationsByConversationId = /*#__PURE__*/ (
	requestData: IGetV1AiConversationsByConversationIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiConversationsByConversationIdRes>(
		prepare(getV1AiConversationsByConversationIdRequestConfig, requestData),
		...args
	);
};

getV1AiConversationsByConversationId.requestConfig = getV1AiConversationsByConversationIdRequestConfig;

/**
 * 接口 删除 AI 会话 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `DELETE /v1/ai/conversations/{conversationId}`
 */
export interface IDeleteV1AiConversationsByConversationIdReq {
	conversationId: string;
}

/**
 * 接口 删除 AI 会话 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `DELETE /v1/ai/conversations/{conversationId}`
 */
export type IDeleteV1AiConversationsByConversationIdRes = any;

/**
 * 接口 删除 AI 会话 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `DELETE /v1/ai/conversations/{conversationId}`
 */
type DeleteV1AiConversationsByConversationIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations/{conversationId}',
		'data',
		'conversationId',
		string,
		false
	>
>;

/**
 * 接口 删除 AI 会话 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `DELETE /v1/ai/conversations/{conversationId}`
 */
const deleteV1AiConversationsByConversationIdRequestConfig: DeleteV1AiConversationsByConversationIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/conversations/{conversationId}',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_21,
	paramNames: ['conversationId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1AiConversationsByConversationId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 删除 AI 会话 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `DELETE /v1/ai/conversations/{conversationId}`
 */
export const deleteV1AiConversationsByConversationId = /*#__PURE__*/ (
	requestData: IDeleteV1AiConversationsByConversationIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IDeleteV1AiConversationsByConversationIdRes>(
		prepare(deleteV1AiConversationsByConversationIdRequestConfig, requestData),
		...args
	);
};

deleteV1AiConversationsByConversationId.requestConfig = deleteV1AiConversationsByConversationIdRequestConfig;

/**
 * 接口 更新 AI 会话 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `PATCH /v1/ai/conversations/{conversationId}`
 */
export interface IPatchV1AiConversationsByConversationIdReq {
	title?: string;
	status?: 'active' | 'archived';
	conversationId: string;
}

/**
 * 接口 更新 AI 会话 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `PATCH /v1/ai/conversations/{conversationId}`
 */
export interface IPatchV1AiConversationsByConversationIdRes {
	conversationId?: string;
	title?: string;
	knowledgeBaseId?: string;
	model?: string;
	status?: 'active' | 'archived';
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 更新 AI 会话 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `PATCH /v1/ai/conversations/{conversationId}`
 */
type PatchV1AiConversationsByConversationIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations/{conversationId}',
		'data',
		'conversationId',
		string,
		false
	>
>;

/**
 * 接口 更新 AI 会话 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `PATCH /v1/ai/conversations/{conversationId}`
 */
const patchV1AiConversationsByConversationIdRequestConfig: PatchV1AiConversationsByConversationIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/conversations/{conversationId}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: ['conversationId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1AiConversationsByConversationId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 更新 AI 会话 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `PATCH /v1/ai/conversations/{conversationId}`
 */
export const patchV1AiConversationsByConversationId = /*#__PURE__*/ (
	requestData: IPatchV1AiConversationsByConversationIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IPatchV1AiConversationsByConversationIdRes>(
		prepare(patchV1AiConversationsByConversationIdRequestConfig, requestData),
		...args
	);
};

patchV1AiConversationsByConversationId.requestConfig = patchV1AiConversationsByConversationIdRequestConfig;

/**
 * 接口 查询知识库详情 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdReq {
	knowledgeBaseId: string;
}

/**
 * 接口 查询知识库详情 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdRes {
	id?: string;
	name?: string;
	description?: string;
	status?: 'active' | 'disabled' | 'deleted';
	embeddingModel?: string;
	embeddingDimension?: number;
	chunkSize?: number;
	chunkOverlap?: number;
	documentCount?: number;
	readyDocumentCount?: number;
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 查询知识库详情 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}`
 */
type GetV1AiKnowledgeBasesByKnowledgeBaseIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}',
		'data',
		'knowledgeBaseId',
		string,
		false
	>
>;

/**
 * 接口 查询知识库详情 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}`
 */
const getV1AiKnowledgeBasesByKnowledgeBaseIdRequestConfig: GetV1AiKnowledgeBasesByKnowledgeBaseIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_21,
	devUrl: devUrl_0_0_0_21,
	prodUrl: prodUrl_0_0_0_21,
	path: '/v1/ai/knowledge-bases/{knowledgeBaseId}',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_21,
	paramNames: ['knowledgeBaseId'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1AiKnowledgeBasesByKnowledgeBaseId',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询知识库详情 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}`
 */
export const getV1AiKnowledgeBasesByKnowledgeBaseId = /*#__PURE__*/ (
	requestData: IGetV1AiKnowledgeBasesByKnowledgeBaseIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiKnowledgeBasesByKnowledgeBaseIdRes>(
		prepare(getV1AiKnowledgeBasesByKnowledgeBaseIdRequestConfig, requestData),
		...args
	);
};

getV1AiKnowledgeBasesByKnowledgeBaseId.requestConfig = getV1AiKnowledgeBasesByKnowledgeBaseIdRequestConfig;

/**
 * 接口 查询文档详情 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReq {
	knowledgeBaseId: string;
	documentId: string;
}

/**
 * 接口 查询文档详情 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRes {
	id?: string;
	knowledgeBaseId?: string;
	fileName?: string;
	mimeType?: string;
	fileSize?: number;
	status?: string;
	activeGeneration?: number;
	latestGeneration?: number;
	chunkCount?: number;
	pageCount?: number;
	createdAt?: string;
	updatedAt?: string;
}

/**
 * 接口 查询文档详情 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`
 */
type GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}',
		'data',
		'knowledgeBaseId' | 'documentId',
		string,
		false
	>
>;

/**
 * 接口 查询文档详情 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`
 */
const getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRequestConfig: GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId', 'documentId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentId',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询文档详情 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`
 */
export const getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentId = /*#__PURE__*/ (
	requestData: IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRes>(
		prepare(getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRequestConfig, requestData),
		...args
	);
};

getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentId.requestConfig =
	getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdRequestConfig;

/**
 * 接口 下载文档原文 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`
 */
export interface IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentReq {
	knowledgeBaseId: string;
	documentId: string;
}

/**
 * 接口 下载文档原文 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`
 */
export type IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRes = string;

/**
 * 接口 下载文档原文 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`
 */
type GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content',
		'data',
		'knowledgeBaseId' | 'documentId',
		string,
		false
	>
>;

/**
 * 接口 下载文档原文 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`
 */
const getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRequestConfig: GetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['knowledgeBaseId', 'documentId'],
		queryNames: [],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContent',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 下载文档原文 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`
 */
export const getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContent = /*#__PURE__*/ (
	requestData: IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRes>(
		prepare(getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRequestConfig, requestData),
		...args
	);
};

getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContent.requestConfig =
	getV1AiKnowledgeBasesByKnowledgeBaseIdDocumentsByDocumentIdContentRequestConfig;

/**
 * 接口 查询 AI 会话消息历史 的 **请求类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}/messages`
 */
export interface IGetV1AiConversationsByConversationIdMessagesReq {
	beforeSeq?: string;
	limit?: string;
	conversationId: string;
}

/**
 * 接口 查询 AI 会话消息历史 的 **返回类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}/messages`
 */
export interface IGetV1AiConversationsByConversationIdMessagesRes {
	items?: {
		id?: string;
		seq?: number;
		role?: 'user' | 'assistant';
		content?: string;
		status?: string;
		sources?: {
			citationIndex?: number;
			documentId?: string;
			documentName?: string;
			pageFrom?: number;
			pageTo?: number;
			sectionTitle?: string;
			excerpt?: string;
			available?: boolean;
		}[];
		createdAt?: string;
	}[];
	nextCursor?: string;
}

/**
 * 接口 查询 AI 会话消息历史 的 **请求配置的类型**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}/messages`
 */
type GetV1AiConversationsByConversationIdMessagesRequestConfig = Readonly<
	RequestConfig<
		'http://127.0.0.1:56755/mock/0',
		'',
		'',
		'/v1/ai/conversations/{conversationId}/messages',
		'data',
		'conversationId',
		'beforeSeq' | 'limit',
		false
	>
>;

/**
 * 接口 查询 AI 会话消息历史 的 **请求配置**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}/messages`
 */
const getV1AiConversationsByConversationIdMessagesRequestConfig: GetV1AiConversationsByConversationIdMessagesRequestConfig =
	/*#__PURE__*/ {
		mockUrl: mockUrl_0_0_0_21,
		devUrl: devUrl_0_0_0_21,
		prodUrl: prodUrl_0_0_0_21,
		path: '/v1/ai/conversations/{conversationId}/messages',
		method: Method.GET,
		requestHeaders: {},
		requestBodyType: RequestBodyType.query,
		responseBodyType: ResponseBodyType.json,
		dataKey: dataKey_0_0_0_21,
		paramNames: ['conversationId'],
		queryNames: ['beforeSeq', 'limit'],
		requestDataOptional: false,
		requestDataJsonSchema: {},
		responseDataJsonSchema: {},
		requestFunctionName: 'getV1AiConversationsByConversationIdMessages',
		queryStringArrayFormat: QueryStringArrayFormat.brackets,
		extraInfo: {}
	};

/**
 * 接口 查询 AI 会话消息历史 的 **请求函数**
 *
 * @分类 AI 知识库
 * @请求头 `GET /v1/ai/conversations/{conversationId}/messages`
 */
export const getV1AiConversationsByConversationIdMessages = /*#__PURE__*/ (
	requestData: IGetV1AiConversationsByConversationIdMessagesReq,
	...args: UserRequestRestArgs
) => {
	return request<IGetV1AiConversationsByConversationIdMessagesRes>(
		prepare(getV1AiConversationsByConversationIdMessagesRequestConfig, requestData),
		...args
	);
};

getV1AiConversationsByConversationIdMessages.requestConfig = getV1AiConversationsByConversationIdMessagesRequestConfig;

const mockUrl_0_0_0_23 = 'http://127.0.0.1:56755/mock/0' as any;
const devUrl_0_0_0_23 = '' as any;
const prodUrl_0_0_0_23 = '' as any;
const dataKey_0_0_0_23 = 'data' as any;

/**
 * 接口 查询菜单列表 的 **请求类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/menus`
 */
export interface IGetV1MenusReq {
	/**
	 * 菜单名称，模糊匹配
	 */
	menuName?: string;
	/**
	 * 菜单类型：M 目录，C 页面，B 按钮；兼容小写
	 */
	menuType?: string;
}

/**
 * 接口 查询菜单列表 的 **返回类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/menus`
 */
export interface IGetV1MenusRes {
	/**
	 * 菜单列表
	 */
	list?: {
		/**
		 * 菜单数据库 ID，当前用户菜单接口不返回该字段
		 */
		id?: number;
		/**
		 * 菜单业务 ID
		 */
		menuId?: string;
		/**
		 * 父菜单业务 ID
		 */
		parentId?: string;
		/**
		 * 菜单名称
		 */
		name?: string;
		/**
		 * 前端路由路径
		 */
		path?: string;
		/**
		 * 前端页面组件路径
		 */
		component?: string;
		/**
		 * 菜单图标
		 */
		icon?: string;
		/**
		 * 排序值
		 */
		sort?: number;
		/**
		 * 是否隐藏：0 显示，1 隐藏
		 */
		hidden?: number;
		/**
		 * 是否全屏：0 否，1 是
		 */
		isFull?: number;
		/**
		 * 类型：M 目录，C 页面，B 按钮
		 */
		type?: 'M' | 'C' | 'B';
		/**
		 * 按钮权限标识
		 */
		buttonPermission?: string;
	}[];
}

/**
 * 接口 查询菜单列表 的 **请求配置的类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/menus`
 */
type GetV1MenusRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/menus', 'data', string, 'menuName' | 'menuType', false>
>;

/**
 * 接口 查询菜单列表 的 **请求配置**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/menus`
 */
const getV1MenusRequestConfig: GetV1MenusRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_23,
	devUrl: devUrl_0_0_0_23,
	prodUrl: prodUrl_0_0_0_23,
	path: '/v1/menus',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_23,
	paramNames: [],
	queryNames: ['menuName', 'menuType'],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1Menus',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 查询菜单列表 的 **请求函数**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/menus`
 */
export const getV1Menus = /*#__PURE__*/ (requestData: IGetV1MenusReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1MenusRes>(prepare(getV1MenusRequestConfig, requestData), ...args);
};

getV1Menus.requestConfig = getV1MenusRequestConfig;

/**
 * 接口 创建菜单 的 **请求类型**
 *
 * @分类 菜单管理
 * @请求头 `POST /v1/menus`
 */
export interface IPostV1MenusReq {
	/**
	 * 菜单名称，最多 50 字符
	 */
	name: string;
	/**
	 * 类型：M 目录，C 页面，B 按钮；兼容小写
	 */
	type: 'M' | 'C' | 'B' | 'm' | 'c' | 'b';
	/**
	 * 父菜单业务 ID；不传表示根菜单
	 */
	parentId?: string;
	/**
	 * 前端路由路径，最多 100 字符，默认空字符串
	 */
	path?: string;
	/**
	 * 前端页面组件路径，最多 100 字符
	 */
	component?: string;
	/**
	 * 菜单图标，最多 50 字符
	 */
	icon?: string;
	/**
	 * 排序值，非负整数，默认 0
	 */
	sort?: number;
	/**
	 * 是否隐藏：0 显示，1 隐藏
	 */
	hidden?: number;
	/**
	 * 是否全屏：0 否，1 是
	 */
	isFull?: number;
	/**
	 * 按钮权限标识，最多 100 字符
	 */
	buttonPermission?: string;
}

/**
 * 接口 创建菜单 的 **返回类型**
 *
 * @分类 菜单管理
 * @请求头 `POST /v1/menus`
 */
export interface IPostV1MenusRes {
	/**
	 * 菜单数据库 ID，当前用户菜单接口不返回该字段
	 */
	id?: number;
	/**
	 * 菜单业务 ID
	 */
	menuId?: string;
	/**
	 * 父菜单业务 ID
	 */
	parentId?: string;
	/**
	 * 菜单名称
	 */
	name?: string;
	/**
	 * 前端路由路径
	 */
	path?: string;
	/**
	 * 前端页面组件路径
	 */
	component?: string;
	/**
	 * 菜单图标
	 */
	icon?: string;
	/**
	 * 排序值
	 */
	sort?: number;
	/**
	 * 是否隐藏：0 显示，1 隐藏
	 */
	hidden?: number;
	/**
	 * 是否全屏：0 否，1 是
	 */
	isFull?: number;
	/**
	 * 类型：M 目录，C 页面，B 按钮
	 */
	type?: 'M' | 'C' | 'B';
	/**
	 * 按钮权限标识
	 */
	buttonPermission?: string;
}

/**
 * 接口 创建菜单 的 **请求配置的类型**
 *
 * @分类 菜单管理
 * @请求头 `POST /v1/menus`
 */
type PostV1MenusRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/menus', 'data', string, string, false>
>;

/**
 * 接口 创建菜单 的 **请求配置**
 *
 * @分类 菜单管理
 * @请求头 `POST /v1/menus`
 */
const postV1MenusRequestConfig: PostV1MenusRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_23,
	devUrl: devUrl_0_0_0_23,
	prodUrl: prodUrl_0_0_0_23,
	path: '/v1/menus',
	method: Method.POST,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_23,
	paramNames: [],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'postV1Menus',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 创建菜单 的 **请求函数**
 *
 * @分类 菜单管理
 * @请求头 `POST /v1/menus`
 */
export const postV1Menus = /*#__PURE__*/ (requestData: IPostV1MenusReq, ...args: UserRequestRestArgs) => {
	return request<IPostV1MenusRes>(prepare(postV1MenusRequestConfig, requestData), ...args);
};

postV1Menus.requestConfig = postV1MenusRequestConfig;

/**
 * 接口 删除菜单 的 **请求类型**
 *
 * @分类 菜单管理
 * @请求头 `DELETE /v1/menus/{id}`
 */
export interface IDeleteV1MenusByIdReq {
	/**
	 * 菜单数据库 ID，正整数
	 */
	id: string;
}

/**
 * 接口 删除菜单 的 **返回类型**
 *
 * @分类 菜单管理
 * @请求头 `DELETE /v1/menus/{id}`
 */
export type IDeleteV1MenusByIdRes = any;

/**
 * 接口 删除菜单 的 **请求配置的类型**
 *
 * @分类 菜单管理
 * @请求头 `DELETE /v1/menus/{id}`
 */
type DeleteV1MenusByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/menus/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 删除菜单 的 **请求配置**
 *
 * @分类 菜单管理
 * @请求头 `DELETE /v1/menus/{id}`
 */
const deleteV1MenusByIdRequestConfig: DeleteV1MenusByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_23,
	devUrl: devUrl_0_0_0_23,
	prodUrl: prodUrl_0_0_0_23,
	path: '/v1/menus/{id}',
	method: Method.DELETE,
	requestHeaders: {},
	requestBodyType: RequestBodyType.raw,
	responseBodyType: ResponseBodyType.raw,
	dataKey: dataKey_0_0_0_23,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'deleteV1MenusById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 删除菜单 的 **请求函数**
 *
 * @分类 菜单管理
 * @请求头 `DELETE /v1/menus/{id}`
 */
export const deleteV1MenusById = /*#__PURE__*/ (requestData: IDeleteV1MenusByIdReq, ...args: UserRequestRestArgs) => {
	return request<IDeleteV1MenusByIdRes>(prepare(deleteV1MenusByIdRequestConfig, requestData), ...args);
};

deleteV1MenusById.requestConfig = deleteV1MenusByIdRequestConfig;

/**
 * 接口 修改菜单 的 **请求类型**
 *
 * @分类 菜单管理
 * @请求头 `PATCH /v1/menus/{id}`
 */
export interface IPatchV1MenusByIdReq {
	/**
	 * 菜单业务 ID，1～50 字符
	 */
	menuId?: string;
	/**
	 * 父菜单业务 ID；传 null 表示根菜单
	 */
	parentId?: string;
	/**
	 * 菜单名称，1～50 字符
	 */
	name?: string;
	/**
	 * 前端路由路径，最多 100 字符，可传 null
	 */
	path?: string;
	/**
	 * 前端页面组件路径，最多 100 字符，可传 null
	 */
	component?: string;
	/**
	 * 菜单图标，最多 50 字符，可传 null
	 */
	icon?: string;
	/**
	 * 排序值，非负整数
	 */
	sort?: number;
	/**
	 * 是否隐藏：0 显示，1 隐藏
	 */
	hidden?: number;
	/**
	 * 是否全屏：0 否，1 是
	 */
	isFull?: number;
	/**
	 * 类型：M 目录，C 页面，B 按钮；兼容小写
	 */
	type?: 'M' | 'C' | 'B' | 'm' | 'c' | 'b';
	/**
	 * 按钮权限标识，最多 100 字符，可传 null
	 */
	buttonPermission?: string;
	/**
	 * 菜单数据库 ID，正整数
	 */
	id: string;
}

/**
 * 接口 修改菜单 的 **返回类型**
 *
 * @分类 菜单管理
 * @请求头 `PATCH /v1/menus/{id}`
 */
export interface IPatchV1MenusByIdRes {
	/**
	 * 菜单数据库 ID，当前用户菜单接口不返回该字段
	 */
	id?: number;
	/**
	 * 菜单业务 ID
	 */
	menuId?: string;
	/**
	 * 父菜单业务 ID
	 */
	parentId?: string;
	/**
	 * 菜单名称
	 */
	name?: string;
	/**
	 * 前端路由路径
	 */
	path?: string;
	/**
	 * 前端页面组件路径
	 */
	component?: string;
	/**
	 * 菜单图标
	 */
	icon?: string;
	/**
	 * 排序值
	 */
	sort?: number;
	/**
	 * 是否隐藏：0 显示，1 隐藏
	 */
	hidden?: number;
	/**
	 * 是否全屏：0 否，1 是
	 */
	isFull?: number;
	/**
	 * 类型：M 目录，C 页面，B 按钮
	 */
	type?: 'M' | 'C' | 'B';
	/**
	 * 按钮权限标识
	 */
	buttonPermission?: string;
}

/**
 * 接口 修改菜单 的 **请求配置的类型**
 *
 * @分类 菜单管理
 * @请求头 `PATCH /v1/menus/{id}`
 */
type PatchV1MenusByIdRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/menus/{id}', 'data', 'id', string, false>
>;

/**
 * 接口 修改菜单 的 **请求配置**
 *
 * @分类 菜单管理
 * @请求头 `PATCH /v1/menus/{id}`
 */
const patchV1MenusByIdRequestConfig: PatchV1MenusByIdRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_23,
	devUrl: devUrl_0_0_0_23,
	prodUrl: prodUrl_0_0_0_23,
	path: '/v1/menus/{id}',
	method: Method.PATCH,
	requestHeaders: {},
	requestBodyType: RequestBodyType.json,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_23,
	paramNames: ['id'],
	queryNames: [],
	requestDataOptional: false,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'patchV1MenusById',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: { recoverAuthorization: true }
};

/**
 * 接口 修改菜单 的 **请求函数**
 *
 * @分类 菜单管理
 * @请求头 `PATCH /v1/menus/{id}`
 */
export const patchV1MenusById = /*#__PURE__*/ (requestData: IPatchV1MenusByIdReq, ...args: UserRequestRestArgs) => {
	return request<IPatchV1MenusByIdRes>(prepare(patchV1MenusByIdRequestConfig, requestData), ...args);
};

patchV1MenusById.requestConfig = patchV1MenusByIdRequestConfig;

/**
 * 接口 查询当前用户菜单 的 **请求类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/me/menus`
 */
export interface IGetV1MeMenusReq {}

/**
 * 接口 查询当前用户菜单 的 **返回类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/me/menus`
 */
export interface IGetV1MeMenusRes {
	/**
	 * 菜单列表
	 */
	list?: {
		/**
		 * 菜单数据库 ID，当前用户菜单接口不返回该字段
		 */
		id?: number;
		/**
		 * 菜单业务 ID
		 */
		menuId?: string;
		/**
		 * 父菜单业务 ID
		 */
		parentId?: string;
		/**
		 * 菜单名称
		 */
		name?: string;
		/**
		 * 前端路由路径
		 */
		path?: string;
		/**
		 * 前端页面组件路径
		 */
		component?: string;
		/**
		 * 菜单图标
		 */
		icon?: string;
		/**
		 * 排序值
		 */
		sort?: number;
		/**
		 * 是否隐藏：0 显示，1 隐藏
		 */
		hidden?: number;
		/**
		 * 是否全屏：0 否，1 是
		 */
		isFull?: number;
		/**
		 * 类型：M 目录，C 页面，B 按钮
		 */
		type?: 'M' | 'C' | 'B';
		/**
		 * 按钮权限标识
		 */
		buttonPermission?: string;
	}[];
}

/**
 * 接口 查询当前用户菜单 的 **请求配置的类型**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/me/menus`
 */
type GetV1MeMenusRequestConfig = Readonly<
	RequestConfig<'http://127.0.0.1:56755/mock/0', '', '', '/v1/me/menus', 'data', string, string, true>
>;

/**
 * 接口 查询当前用户菜单 的 **请求配置**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/me/menus`
 */
const getV1MeMenusRequestConfig: GetV1MeMenusRequestConfig = /*#__PURE__*/ {
	mockUrl: mockUrl_0_0_0_23,
	devUrl: devUrl_0_0_0_23,
	prodUrl: prodUrl_0_0_0_23,
	path: '/v1/me/menus',
	method: Method.GET,
	requestHeaders: {},
	requestBodyType: RequestBodyType.query,
	responseBodyType: ResponseBodyType.json,
	dataKey: dataKey_0_0_0_23,
	paramNames: [],
	queryNames: [],
	requestDataOptional: true,
	requestDataJsonSchema: {},
	responseDataJsonSchema: {},
	requestFunctionName: 'getV1MeMenus',
	queryStringArrayFormat: QueryStringArrayFormat.brackets,
	extraInfo: {}
};

/**
 * 接口 查询当前用户菜单 的 **请求函数**
 *
 * @分类 菜单管理
 * @请求头 `GET /v1/me/menus`
 */
export const getV1MeMenus = /*#__PURE__*/ (requestData?: IGetV1MeMenusReq, ...args: UserRequestRestArgs) => {
	return request<IGetV1MeMenusRes>(prepare(getV1MeMenusRequestConfig, requestData), ...args);
};

getV1MeMenus.requestConfig = getV1MeMenusRequestConfig;

/* prettier-ignore-end */
