import type { VNodeChild } from 'vue';
import { ElAlert, ElButton, ElDivider, ElEmpty, ElTag, ElDescriptions, ElDescriptionsItem, ElSkeleton } from 'element-plus';
import { BaseTable, type TBaseTableConfig, type TSearchSchema } from '@/components/base/BaseTable';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminGroupsByIdRes as GroupDetail } from '@/api';

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const groupStates: Record<string, string> = {
	open: '选购中',
	locked: '已生成订单',
	completed: '已付款',
	expired: '已过期',
	cancelled: '已取消'
};
const formatMoney = (value: number | null | undefined) => (value == null ? '—' : `¥${centsToYuan(value)}`);
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

export const groupFacts = (detail: GroupDetail, canInvite: boolean): [string, VNodeChild][] => [
	['拼单编号', detail.group.id],
	['发起人客户编号', detail.group.ownerCustomerId],
	[
		'拼单状态',
		<ElTag
			type={
				detail.group.status === 'completed'
					? 'success'
					: detail.group.status === 'cancelled'
						? 'info'
						: detail.group.status === 'expired'
							? 'info'
							: 'warning'
			}
		>
			{groupStates[detail.group.status || ''] || detail.group.status || '—'}
		</ElTag>
	],
	['当前人数', detail.group.memberCount],
	['最低成团人数', detail.group.minMembers],
	['人数上限', detail.group.maxMembers],
	['关联订单编号', detail.group.orderId],
	['选购截止时间', formatTime(detail.group.expiresAt)],
	['创建时间', formatTime(detail.group.createdAt)],
	...(canInvite && detail.invitationCode ? [['邀请码', detail.invitationCode] as [string, VNodeChild]] : [])
];

export const shippingFacts = (shipping: NonNullable<GroupDetail['shipping']>): [string, VNodeChild][] => [
	['收货人', shipping.recipientName],
	['联系电话', shipping.recipientPhone],
	['楼栋', shipping.buildingName],
	['房间', shipping.room]
];

export const membersConfig: TBaseTableConfig = {
	attrs: { emptyText: '暂无成员记录' },
	columns: [
		{ attrs: { prop: 'customerId', label: '客户编号', minWidth: 160 } },
		{ attrs: { prop: 'nickname', label: '昵称', minWidth: 140 } },
		{ attrs: { prop: 'phone', label: '绑定手机号', minWidth: 140 } },
		{ attrs: { label: '加入时间', minWidth: 180, render: ({ row }) => formatTime(row.joinedAt) } },
		{ attrs: { label: '成员状态', width: 100, render: ({ row }) => (row.leftAt ? '已退出' : '团内成员') } }
	]
};

export const itemsConfig: TBaseTableConfig = {
	attrs: { emptyText: '暂无选购记录' },
	columns: [
		{ attrs: { prop: 'customerId', label: '选购客户编号', minWidth: 160 } },
		{ attrs: { prop: 'productName', label: '当前商品名称', minWidth: 160 } },
		{ attrs: { prop: 'variantName', label: '当前规格', minWidth: 130 } },
		{ attrs: { prop: 'quantity', label: '数量', width: 80 } },
		{
			attrs: {
				label: '当前单买价',
				minWidth: 130,
				render: ({ row }) => formatMoney(row.priceCents)
			}
		},
		{
			attrs: {
				label: '当前拼单价',
				minWidth: 130,
				render: ({ row }) => formatMoney(row.groupPriceCents)
			}
		}
	]
};

export interface GroupDetailOptions {
	allowed: boolean;
	canInvite: boolean;
	canPrivacy: boolean;
	canOrder: boolean;
	loading: boolean;
	onOrder: (id: string) => void | Promise<void>;
}

export function detailSchema(options: GroupDetailOptions): TSearchSchema<GroupDetail> {
	const visible = (detail: GroupDetail) => options.allowed && !options.loading && !!detail.group;
	return {
		formItems: [
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'group',
						type: 'custom',
						detailRender: (detail) =>
							!options.allowed ? (
								<section>
									<ElEmpty description="暂无查看权限" />
								</section>
							) : options.loading ? (
								<section>
									<ElSkeleton animated rows={6} />
								</section>
							) : !detail.group ? (
								<section>
									<ElEmpty description="暂无数据" />
								</section>
							) : (
								detail.group && (
									<section class="mb-20">
										<ElDivider>拼单信息</ElDivider>
										<div class="management-actions">
											{options.canOrder && detail.group.orderId && (
												<ElButton type="primary" onClick={() => options.onOrder(detail.group.orderId!)}>
													关联订单
												</ElButton>
											)}
										</div>
										<ElDescriptions border column={1} class="record-facts">
											{groupFacts(detail, options.canInvite).map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
									</section>
								)
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'shipping',
						type: 'custom',
						detailRender: (detail) =>
							visible(detail) && (
								<section class="mb-20">
									<ElDivider>收货信息</ElDivider>
									{options.canPrivacy && detail.shipping ? (
										<ElDescriptions border column={1} class="record-facts">
											{shippingFacts(detail.shipping).map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
									) : (
										<ElEmpty description="无完整收货信息查看权限" />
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
						prop: 'members',
						type: 'custom',
						detailRender: (detail) =>
							visible(detail) && (
								<section class="mb-20">
									<ElDivider>拼单成员</ElDivider>
									{detail.membersTruncated && (
										<ElAlert type="warning" title="成员记录较多，当前仅显示部分成员" closable={false} />
									)}
									<BaseTable embedded rowKey="id" tableActions={[]} data={detail.members} tableConfig={() => membersConfig} />
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'items',
						type: 'custom',
						detailRender: (detail) =>
							visible(detail) && (
								<section class="mb-20">
									<ElDivider>选购商品</ElDivider>
									{detail.itemsTruncated && <ElAlert type="warning" title="选购记录较多，当前仅显示部分记录" closable={false} />}
									<BaseTable embedded rowKey="id" tableActions={[]} data={detail.items} tableConfig={() => itemsConfig} />
								</section>
							)
					}
				]
			}
		]
	};
}
