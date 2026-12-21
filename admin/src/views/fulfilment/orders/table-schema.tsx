import { ElButton, ElMessage, ElTag } from 'element-plus';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';
import type { TBaseTableConfig } from '@/components/base/BaseTable';
import { getV1AdminOrders as listOrders } from '@/api';

import { formatDateTime } from '@/utils/time';

import { orderPhases } from './search-schema';
import { deliveryPhases } from '../delivery/search-schema';
import type { IGetV1AdminOrdersRes } from '@/api';

import { utcRange } from '@/utils/time';

type FulfilmentAction = IGetV1AdminOrdersRes['list'][number]['allowedActions'][number];

type OrderRow = IGetV1AdminOrdersRes['list'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

interface TableOptions {
	route: RouteLocationNormalizedLoaded;
	router: Router;
	currentPage: number;
	pageSize: number;
	saving: () => boolean;
	allowed: (action: FulfilmentAction, actions: FulfilmentAction[]) => boolean;
	act: (row: OrderRow, action: FulfilmentAction) => void;
}
export const tableConfig = (open: (row: OrderRow) => void, canRead: boolean, options: TableOptions): TBaseTableConfig => ({
	attrs: { emptyText: canRead ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: canRead,
		api: listOrders,
		beforeFetch: async (query) => {
			if (query.payerCustomerId && !/^[1-9]\d*$/.test(query.payerCustomerId)) {
				ElMessage.error('客户编号须为正整数');
				return false;
			}
			let range: ReturnType<typeof utcRange>;
			try {
				range = utcRange(query.createdFrom ?? '', query.createdTo ?? '');
			} catch (cause) {
				ElMessage.error((cause as Error).message);
				return false;
			}
			await options.router.replace({
				path: '/orders',
				query: {
					...(options.route.query.id ? { id: options.route.query.id } : {}),
					...query
				}
			});
			return { ...query, ...range };
		}
	},
	columns: [
		{ attrs: { prop: 'orderNo', label: '订单号', minWidth: 210 } },
		{
			attrs: {
				label: '订单类型',
				width: 110,
				render: ({ row }: { row: OrderRow }) => (row.type === 'group' ? '拼单订单' : '普通订单')
			}
		},
		{
			attrs: {
				label: '订单状态',
				minWidth: 130,
				render: ({ row }: { row: OrderRow }) => (
					<ElTag type={row.lifecycleStatus === 'closed' ? 'info' : row.lifecycleStatus === 'completed' ? 'success' : 'warning'}>
						{row.lifecycleStatus
							? orderPhases.find(([value]) => value === row.lifecycleStatus)?.[1] || row.lifecycleStatus
							: '无配送任务'}
					</ElTag>
				)
			}
		},
		{
			attrs: {
				label: '配送状态',
				minWidth: 130,
				render: ({ row }: { row: OrderRow }) => (
					<ElTag type={row.deliveryStatus === 'stopped' ? 'info' : row.deliveryStatus === 'delivered' ? 'success' : 'warning'}>
						{row.deliveryStatus
							? deliveryPhases.find(([value]) => value === row.deliveryStatus)?.[1] || row.deliveryStatus
							: '无配送任务'}
					</ElTag>
				)
			}
		},
		{
			attrs: {
				label: '订单金额',
				minWidth: 130,
				render: ({ row }: { row: OrderRow }) => `¥${centsToYuan(row.totalCents)}`
			}
		},
		{ attrs: { label: '下单时间', minWidth: 170, render: ({ row }: { row: OrderRow }) => formatDateTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				width: 240,
				fixed: 'right',
				render: ({ row }: { row: OrderRow }) => (
					<div class="management-actions">
						<ElButton link type="primary" onClick={() => open(row)}>
							查看详情
						</ElButton>
						{options.allowed('close', row.allowedActions) && (
							<ElButton link type="danger" disabled={options.saving()} onClick={() => options.act(row, 'close')}>
								关闭未付款订单
							</ElButton>
						)}
						{options.allowed('start_delivery', row.allowedActions) && (
							<ElButton link type="primary" disabled={options.saving()} onClick={() => options.act(row, 'start_delivery')}>
								开始配送
							</ElButton>
						)}
						{options.allowed('complete_delivery', row.allowedActions) && (
							<ElButton link type="primary" disabled={options.saving()} onClick={() => options.act(row, 'complete_delivery')}>
								确认送达
							</ElButton>
						)}
					</div>
				)
			}
		}
	],
	pagination: {
		currentPage: options.currentPage,
		pageSize: options.pageSize,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		size: 'small',
		pagerCount: 5,
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	}
});
