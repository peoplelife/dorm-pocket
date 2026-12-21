import { ElButton, ElTag } from 'element-plus';
import { getV1AdminCustomers } from '@/api';
import type { TBaseTableConfig } from '@/components/base/BaseTable';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminCustomersRes } from '@/api';

type CustomerSummary = IGetV1AdminCustomersRes['list'][number];

const customerStates: Record<string, string> = { active: '已启用', disabled: '已禁用' };
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

interface TableOptions {
	open: (id: string) => void;
	allowed: boolean;
	canChange: () => boolean;
	busy: () => boolean;
	changeStatus: (customer: CustomerSummary) => void;
}

export const tableConfig = (options: TableOptions): TBaseTableConfig => ({
	attrs: { emptyText: options.allowed ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: options.allowed,
		api: getV1AdminCustomers
	},
	columns: [
		{ attrs: { prop: 'nickname', label: '昵称', minWidth: 130 } },
		{ attrs: { label: '账号', minWidth: 130, render: ({ row }) => row.username || '未设置' } },
		{ attrs: { label: '已绑定手机号', minWidth: 150, render: ({ row }) => row.phone || '未绑定' } },
		{
			attrs: {
				label: '客户状态',
				width: 110,
				render: ({ row }) => (
					<ElTag type={row.status === 'active' ? 'success' : row.status === 'disabled' ? 'danger' : 'warning'}>
						{customerStates[row.status || ''] || row.status || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { label: '注册时间', minWidth: 180, render: ({ row }) => formatTime(row.createdAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 180,
				render: ({ row }) => (
					<div class="flex items-center gap-2">
						<ElButton link type="primary" onClick={() => options.open(row.id)}>
							查看详情
						</ElButton>
						{options.canChange() && (
							<ElButton
								link
								type={row.status === 'active' ? 'danger' : 'primary'}
								disabled={options.busy()}
								onClick={() => options.changeStatus(row)}
							>
								{row.status === 'active' ? '禁用' : '启用'}
							</ElButton>
						)}
					</div>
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
