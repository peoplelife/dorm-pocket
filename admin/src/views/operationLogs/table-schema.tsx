import { ElButton, ElTag } from 'element-plus';
import { getV1AdminOperationLogs } from '@/api';
import type { TBaseTableConfig } from '@/components/base/BaseTable';

import { operationActionLabel } from './detail-schema';
import { formatDateTime } from '@/utils/time';

const operationStates: Record<string, string> = { success: '成功', failed: '处理失败' };
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

export const tableConfig = (open: (id: string) => void, allowed: boolean): TBaseTableConfig => ({
	attrs: { emptyText: allowed ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: allowed,
		api: getV1AdminOperationLogs
	},
	columns: [
		{ attrs: { prop: 'actorName', label: '操作人', minWidth: 130 } },
		{ attrs: { label: '操作类型', minWidth: 200, render: ({ row }) => operationActionLabel(row.action) } },
		{
			attrs: {
				label: '结果',
				width: 100,
				render: ({ row }) => (
					<ElTag type={row.result === 'success' ? 'success' : row.result === 'failed' ? 'danger' : 'warning'}>
						{operationStates[row.result || ''] || row.result || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { prop: 'summary', label: '变更摘要', minWidth: 220, showOverflowTooltip: true } },
		{ attrs: { label: '操作时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '详情',
				fixed: 'right',
				width: 100,
				render: ({ row }) => (
					<ElButton link type="primary" onClick={() => open(row.id)}>
						查看记录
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
