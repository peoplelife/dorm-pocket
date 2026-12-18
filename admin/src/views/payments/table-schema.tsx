import { ElButton, ElTag } from 'element-plus';
import { getV1AdminPayments } from '@/api';
import type { TBaseTableConfig } from '@/components/base/BaseTable';

import { formatDateTime } from '@/utils/time';
function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const paymentStates: Record<string, string> = {
	created: '待付款',
	processing: '处理中',
	succeeded: '支付成功',
	closed: '已关闭'
};
const fundingSources: Record<string, string> = { real: '真实渠道', simulated: '模拟资金', unverified: '来源待核实' };
const formatMoney = (value: number | null | undefined) => (value == null ? '—' : `¥${centsToYuan(value)}`);
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

interface PaymentActions {
	canReconcile: () => boolean;
	busy: () => boolean;
	onReconcile: (id: string) => void;
}

export const tableConfig = (open: (id: string) => void, allowed: boolean, actions: PaymentActions): TBaseTableConfig => ({
	attrs: { emptyText: allowed ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: allowed,
		api: getV1AdminPayments
	},
	columns: [
		{ attrs: { prop: 'merchantPaymentNo', label: '支付单号', minWidth: 220 } },
		{
			attrs: {
				label: '支付状态',
				minWidth: 140,
				render: ({ row }) => (
					<ElTag type={row.status === 'succeeded' ? 'success' : row.status === 'closed' ? 'info' : 'warning'}>
						{paymentStates[row.status || ''] || row.status || '—'}
					</ElTag>
				)
			}
		},
		{
			attrs: {
				label: '资金来源',
				minWidth: 140,
				render: ({ row }) => (
					<ElTag type={row.fundingSource === 'real' ? 'success' : 'info'}>
						{fundingSources[row.fundingSource] || '来源待核实'}
					</ElTag>
				)
			}
		},
		{
			attrs: {
				label: '支付渠道',
				minWidth: 95,
				render: ({ row }) => (row.provider === 'wechat' ? '微信' : row.provider === 'alipay' ? '支付宝' : row.provider)
			}
		},
		{ attrs: { label: '应付金额', width: 120, render: ({ row }) => formatMoney(row.requestedAmountCents) } },
		{ attrs: { label: '确认收款金额', width: 120, render: ({ row }) => formatMoney(row.receivedAmountCents) } },
		{ attrs: { label: '创建时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 210,
				render: ({ row }) => (
					<>
						<ElButton link type="primary" onClick={() => open(row.id)}>
							查看记录
						</ElButton>
						{allowed && actions.canReconcile() && ['created', 'processing'].includes(row.status) && (
							<ElButton link type="primary" disabled={actions.busy()} onClick={() => actions.onReconcile(row.id)}>
								核验原支付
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
