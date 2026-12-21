import { ElButton, ElTag } from 'element-plus';
import { getV1AdminGroups } from '@/api';
import type { TBaseTableConfig } from '@/components/base/BaseTable';
import { formatDateTime } from '@/utils/time';

const groupStates: Record<string, string> = {
	open: '选购中',
	locked: '已生成订单',
	completed: '已付款',
	expired: '已过期',
	cancelled: '已取消'
};
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

export const tableConfig = (open: (id: string) => void, allowed: boolean): TBaseTableConfig => ({
	attrs: { emptyText: allowed ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: allowed,
		api: getV1AdminGroups
	},
	columns: [
		{ attrs: { prop: 'id', label: '拼单编号', minWidth: 160 } },
		{
			attrs: {
				label: '拼单状态',
				minWidth: 150,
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
		{
			attrs: {
				label: '当前人数',
				minWidth: 140,
				render: ({ row }) => `${row.memberCount} 人`
			}
		},
		{ attrs: { label: '选购截止时间', minWidth: 180, render: ({ row }) => formatTime(row.expiresAt) } },
		{ attrs: { label: '创建时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 100,
				render: ({ row }) => (
					<ElButton link type="primary" onClick={() => open(row.id)}>
						查看详情
					</ElButton>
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
