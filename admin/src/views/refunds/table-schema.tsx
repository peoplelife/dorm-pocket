import { ElButton, ElTag } from 'element-plus';
import { getV1AdminRefundRequests } from '@/api';
import type { TBaseTableConfig } from '@/components/base/BaseTable';

import type { RefundCommand } from './edit-schema';

import { formatDateTime } from '@/utils/time';
function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const refundStates: Record<string, string> = {
	pending_review: '待审核',
	approved: '已批准，待处理',
	processing: '处理中',
	succeeded: '退款已到账',
	rejected: '已拒绝',
	failed: '处理失败',
	created: '已创建'
};
const formatMoney = (value: number | null | undefined) => (value == null ? '—' : `¥${centsToYuan(value)}`);
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

interface RefundActions {
	canReview: () => boolean;
	canExecute: () => boolean;
	busy: () => boolean;
	onCommand: (id: string, action: RefundCommand) => void;
}

export const tableConfig = (open: (id: string) => void, allowed: boolean, actions: RefundActions): TBaseTableConfig => ({
	attrs: { emptyText: allowed ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: allowed,
		api: getV1AdminRefundRequests
	},
	columns: [
		{ attrs: { prop: 'id', label: '退款申请编号', minWidth: 160 } },
		{
			attrs: {
				label: '退款状态',
				minWidth: 150,
				render: ({ row }) => (
					<ElTag
						type={
							row.status === 'succeeded'
								? 'success'
								: row.status === 'failed'
									? 'danger'
									: row.status === 'rejected'
										? 'info'
										: 'warning'
						}
					>
						{refundStates[row.status || ''] || row.status || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { label: '申请退款金额', width: 120, render: ({ row }) => formatMoney(row.amountCents) } },
		{ attrs: { prop: 'reason', label: '申请原因', minWidth: 180, showOverflowTooltip: true } },
		{ attrs: { label: '申请时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 360,
				render: ({ row }) => (
					<>
						<ElButton link type="primary" onClick={() => open(row.id)}>
							查看详情
						</ElButton>
						{allowed && actions.canReview() && ['pending_review', 'failed'].includes(row.status) && (
							<>
								<ElButton link type="primary" disabled={actions.busy()} onClick={() => actions.onCommand(row.id, 'approve')}>
									同意退款
								</ElButton>
								<ElButton link type="danger" disabled={actions.busy()} onClick={() => actions.onCommand(row.id, 'reject')}>
									拒绝退款
								</ElButton>
							</>
						)}
						{allowed && actions.canExecute() && ['approved', 'processing'].includes(row.status) && (
							<ElButton link type="primary" disabled={actions.busy()} onClick={() => actions.onCommand(row.id, 'execute')}>
								处理或查询原退款
							</ElButton>
						)}
					</>
				)
			}
		}
	],
	pagination: {
		pageSize: 20,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		size: 'small',
		pagerCount: 5,
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	}
});
