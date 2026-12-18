import type { VNodeChild } from 'vue';
import { ElButton, ElDivider, ElEmpty, ElTag, ElDescriptions, ElDescriptionsItem, ElSkeleton } from 'element-plus';
import { BaseTable } from '@/components/base';
import type { TBaseTableConfig, TSearchSchema } from '@/components/base/BaseTable';

import type { IGetV1AdminCustomersByIdRes as CustomerDetail } from '@/api';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminCustomersRes } from '@/api';

type CustomerSummary = IGetV1AdminCustomersRes['list'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const customerStates: Record<string, string> = { active: '已启用', disabled: '已禁用' };
const orderStates: Record<string, string> = {
	pending_payment: '待付款',
	processing: '处理中',
	completed: '已完成',
	closed: '已关闭'
};
const groupStates: Record<string, string> = {
	open: '选购中',
	locked: '已生成订单',
	completed: '已付款',
	expired: '已过期',
	cancelled: '已取消'
};
const formatMoney = (value: number | null | undefined) => (value == null ? '—' : `¥${centsToYuan(value)}`);
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

export const customerFacts = (customer: CustomerSummary): [string, VNodeChild][] => [
	['客户编号', customer.id],
	['昵称', customer.nickname],
	['账号', customer.username || '未设置'],
	['已绑定手机号', customer.phone || '未绑定'],
	[
		'客户状态',
		<ElTag type={customer.status === 'active' ? 'success' : customer.status === 'disabled' ? 'danger' : 'warning'}>
			{customerStates[customer.status || ''] || customer.status || '—'}
		</ElTag>
	],
	['注册时间', formatTime(customer.createdAt)],
	['更新时间', formatTime(customer.updatedAt)]
];

export const recentOrdersConfig = (open: (id: string) => void): TBaseTableConfig => ({
	attrs: { emptyText: '暂无订单' },
	columns: [
		{ attrs: { prop: 'id', label: '订单编号', minWidth: 160 } },
		{
			attrs: {
				label: '订单状态',
				width: 120,
				render: ({ row }) => (
					<ElTag type={row.lifecycleStatus === 'completed' ? 'success' : row.lifecycleStatus === 'closed' ? 'info' : 'warning'}>
						{orderStates[row.lifecycleStatus || ''] || row.lifecycleStatus || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { label: '订单金额', width: 130, render: ({ row }) => formatMoney(row.totalCents) } },
		{ attrs: { label: '创建时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '详情',
				width: 90,
				render: ({ row }) => (
					<ElButton link type="primary" onClick={() => open(row.id)}>
						查看
					</ElButton>
				)
			}
		}
	]
});

export const recentGroupsConfig = (open: (id: string) => void): TBaseTableConfig => ({
	attrs: { emptyText: '暂无拼单' },
	columns: [
		{ attrs: { prop: 'id', label: '拼单编号', minWidth: 160 } },
		{
			attrs: {
				label: '拼单状态',
				width: 140,
				render: ({ row }) => (
					<ElTag
						type={
							row.status === 'completed'
								? 'success'
								: row.status === 'cancelled'
									? 'info'
									: row.status === 'expired'
										? 'info'
										: 'warning'
						}
					>
						{groupStates[row.status || ''] || row.status || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { label: '创建时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '详情',
				width: 90,
				render: ({ row }) => (
					<ElButton link type="primary" onClick={() => open(row.id)}>
						查看
					</ElButton>
				)
			}
		}
	]
});

interface DetailOptions {
	allowed: boolean;
	loading: boolean;
	canOrder: boolean;
	canGroup: boolean;
	openOrder: (id: string) => void;
	openGroup: (id: string) => void;
}

export function detailSchema(options: DetailOptions): TSearchSchema<CustomerDetail> {
	const visible = (data: CustomerDetail) => options.allowed && !options.loading && !!data.customer;
	return {
		formItems: [
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'header',
						type: 'custom',
						detailRender: (data) =>
							!options.allowed ? (
								<section>
									<ElEmpty description="暂无查看权限" />
								</section>
							) : options.loading ? (
								<section>
									<ElSkeleton animated rows={6} />
								</section>
							) : !data.customer ? (
								<section>
									<ElEmpty description="暂无数据" />
								</section>
							) : null
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'customer',
						type: 'custom',
						detailRender: (data) =>
							visible(data) && (
								<section class="mb-20">
									<ElDivider>客户信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{customerFacts(data.customer).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'recentOrders',
						type: 'custom',
						detailRender: (data) =>
							visible(data) && (
								<section class="mb-20">
									<ElDivider>最近订单</ElDivider>
									{!options.canOrder || data.recentOrders === null ? (
										<ElEmpty description="无订单查看权限" />
									) : (
										<BaseTable
											embedded
											rowKey="id"
											tableActions={[]}
											data={data.recentOrders}
											tableConfig={() => recentOrdersConfig(options.openOrder)}
										/>
									)}
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'recentGroups',
						type: 'custom',
						detailRender: (data) =>
							visible(data) && (
								<section class="mb-20">
									<ElDivider>最近拼单</ElDivider>
									{!options.canGroup || data.recentGroups === null ? (
										<ElEmpty description="无拼单查看权限" />
									) : (
										<BaseTable
											embedded
											rowKey="id"
											tableActions={[]}
											data={data.recentGroups}
											tableConfig={() => recentGroupsConfig(options.openGroup)}
										/>
									)}
								</section>
							)
					}
				]
			}
		]
	};
}
