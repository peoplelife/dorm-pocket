import type { VNodeChild } from 'vue';
import { ElButton, ElMessage, ElTag } from 'element-plus';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';
import type { TBaseTableConfig } from '@/components/base/BaseTable';
import { getV1AdminDeliveries as listDeliveries } from '@/api';

import { formatDateTime } from '@/utils/time';

import { deliveryPhases } from './search-schema';
import './index.scss';
import type { IGetV1AdminOrdersByIdRes, IGetV1AdminDeliveriesRes, IGetV1AdminOrdersRes } from '@/api';

import { utcRange } from '@/utils/time';

type DeliveryAddress = IGetV1AdminOrdersByIdRes['deliveryAddress'];

type DeliveryRow = IGetV1AdminDeliveriesRes['list'][number];

type FulfilmentAction = IGetV1AdminOrdersRes['list'][number]['allowedActions'][number];

type OrderItem = IGetV1AdminOrdersByIdRes['items'][number];

const ContactSnapshot = ({ address, visible, note }: { address: DeliveryAddress; visible: boolean; note: string | null }) => (
	<dl class="delivery-contact">
		{(
			[
				['收货人', address.recipientName],
				['联系电话', address.recipientPhone],
				['楼栋', address.buildingName],
				['房间', address.room || (visible ? '未填写' : '已隐藏')],
				['订单备注', visible ? note || '未填写' : '已隐藏']
			] as [string, VNodeChild][]
		).map(([label, value]) => (
			<div key={label}>
				<dt>{label}</dt>
				<dd>{value}</dd>
			</div>
		))}
		{!visible && <ElTag type="info">部分联系信息已隐藏</ElTag>}
	</dl>
);

function groupItems(items: OrderItem[]) {
	const groups = new Map<string, { id: string; nickname: string; items: OrderItem[] }>();
	for (const item of items) {
		if (!groups.has(item.selectedByCustomerId))
			groups.set(item.selectedByCustomerId, { id: item.selectedByCustomerId, nickname: item.selectedByNickname, items: [] });
		groups.get(item.selectedByCustomerId)!.items.push(item);
	}
	return [...groups.values()];
}

const SnapshotItems = ({ items }: { items: OrderItem[] }) => (
	<div class="delivery-pick-list">
		{groupItems(items).map((member) => (
			<div key={member.id}>
				<p class="management-muted">{member.nickname}</p>
				{member.items.map((item) => (
					<p key={item.id}>
						<strong>{item.productName}</strong> / {item.variantName}
						<b> × {item.quantity}</b>
					</p>
				))}
			</div>
		))}
	</div>
);

interface TableContext {
	canRead: boolean;
	route: RouteLocationNormalizedLoaded;
	router: Router;
	currentPage: number;
	pageSize: number;
	canOrderRead: boolean;
	saving: boolean;
	allowed: (action: FulfilmentAction, actions: FulfilmentAction[]) => boolean;
	act: (row: DeliveryRow, action: 'start_delivery' | 'complete_delivery') => void;
	openOrder: (row: DeliveryRow) => void;
}
export const tableConfig = (context: TableContext): TBaseTableConfig => ({
	attrs: { emptyText: context.canRead ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: context.canRead,
		api: listDeliveries,
		beforeFetch: async (query) => {
			let range: ReturnType<typeof utcRange>;
			try {
				range = utcRange(query.createdFrom ?? '', query.createdTo ?? '');
			} catch (cause) {
				ElMessage.error((cause as Error).message);
				return false;
			}
			await context.router.replace({
				path: '/delivery/tasks',
				query: {
					...(context.route.query.id ? { id: context.route.query.id } : {}),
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
				label: '配送状态',
				minWidth: 120,
				render: ({ row }: { row: DeliveryRow }) => (
					<ElTag type={row.status === 'stopped' ? 'info' : row.status === 'delivered' ? 'success' : 'warning'}>
						{row.status ? deliveryPhases.find(([value]) => value === row.status)?.[1] || row.status : '无配送任务'}
					</ElTag>
				)
			}
		},
		{
			attrs: {
				label: '备货商品',
				minWidth: 290,
				render: ({ row, $index }: { row: DeliveryRow; $index: number }) =>
					$index >= 0 ? <SnapshotItems items={row.items} /> : null
			}
		},
		{
			attrs: {
				label: '收货信息',
				minWidth: 270,
				render: ({ row, $index }: { row: DeliveryRow; $index: number }) =>
					$index >= 0 ? (
						<ContactSnapshot address={row.deliveryAddress} visible={row.contactVisible} note={row.customerNote} />
					) : null
			}
		},
		{ attrs: { label: '下单时间', minWidth: 170, render: ({ row }: { row: DeliveryRow }) => formatDateTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				width: 130,
				fixed: 'right',
				render: ({ row }: { row: DeliveryRow }) => (
					<div class="management-actions">
						{context.allowed('start_delivery', row.allowedActions) && (
							<ElButton type="primary" link disabled={context.saving} onClick={() => context.act(row, 'start_delivery')}>
								开始配送
							</ElButton>
						)}
						{context.allowed('complete_delivery', row.allowedActions) && (
							<ElButton type="primary" link disabled={context.saving} onClick={() => context.act(row, 'complete_delivery')}>
								确认送达
							</ElButton>
						)}
						{context.canOrderRead && (
							<ElButton link onClick={() => context.openOrder(row)}>
								查看订单
							</ElButton>
						)}
					</div>
				)
			}
		}
	],
	pagination: {
		currentPage: context.currentPage,
		pageSize: context.pageSize,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		size: 'small',
		pagerCount: 5,
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	}
});
