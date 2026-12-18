import type { TBaseTableConfig } from '@/components/base/BaseTable';

import { ElButton, ElTag } from 'element-plus';
import { publicImageUrl } from '@/utils/image';
import { formatDateTime } from '@/utils/time';
import { getV1AdminCategories } from '@/api';
import type { IGetV1AdminCategoriesRes } from '@/api';

type Category = IGetV1AdminCategoriesRes['list'][number];

export const tableConfig = (options: {
	readable: boolean;
	writable: boolean;
	onEdit: (row: Category) => void;
}): TBaseTableConfig => ({
	attrs: { emptyText: options.readable ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: options.readable,
		api: getV1AdminCategories
	},
	pagination: {
		pageSize: 20,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	},
	columns: [
		{ attrs: { prop: 'id', label: '分类 ID', minWidth: 100 } },
		{ attrs: { prop: 'name', label: '分类名称', minWidth: 180 } },
		{
			attrs: {
				label: '图标',
				width: 90,
				render: ({ row }) =>
					row.iconUrl ? <img class="management-image" src={publicImageUrl(row.iconUrl)} alt={row.name} /> : '—'
			}
		},
		{
			attrs: {
				label: '状态',
				width: 100,
				render: ({ row }) => <ElTag type={row.enabled ? 'success' : 'info'}>{row.enabled ? '启用' : '停用'}</ElTag>
			}
		},
		{ attrs: { prop: 'sortOrder', label: '排序', width: 90 } },
		{ attrs: { label: '更新时间', minWidth: 170, render: ({ row }) => formatDateTime(row.updatedAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 100,
				render: ({ row }) =>
					options.writable && (
						<ElButton type="primary" link onClick={() => options.onEdit(row)}>
							编辑
						</ElButton>
					)
			}
		}
	]
});
