import type { TBaseTableConfig } from '@/components/base/BaseTable';
import { ElTag } from 'element-plus';
import { formatDateTime } from '@/utils/time';
import { getV1AdminStockMovements } from '@/api';

const movementKindLabels: Record<string, string> = {
	restock: '补货',
	adjust: '盘点',
	reserve: '占用',
	release: '释放',
	commit: '付款实扣',
	sale: '付款实扣'
};

export const tableConfig = (readable: boolean): TBaseTableConfig => ({
	attrs: { emptyText: readable ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: readable,
		api: getV1AdminStockMovements
	},
	pagination: {
		pageSize: 20,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	},
	columns: [
		{ attrs: { prop: 'id', label: '流水编号', minWidth: 110 } },
		{ attrs: { prop: 'productName', label: '商品名称', minWidth: 180 } },
		{ attrs: { prop: 'variantName', label: '规格', minWidth: 150 } },
		{
			attrs: {
				label: '类型',
				minWidth: 110,
				render: ({ row }) => <ElTag type="warning">{movementKindLabels[row.kind] || row.kind}</ElTag>
			}
		},
		{ attrs: { prop: 'onHandDelta', label: '实存增减', width: 100 } },
		{ attrs: { prop: 'reservedDelta', label: '占用增减', width: 100 } },
		{ attrs: { prop: 'onHandAfter', label: '变更后实存', width: 110 } },
		{ attrs: { prop: 'reservedAfter', label: '变更后占用', width: 110 } },
		{ attrs: { prop: 'reason', label: '原因', minWidth: 180 } },
		{ attrs: { prop: 'actorName', label: '操作人', minWidth: 140 } },
		{ attrs: { prop: 'orderId', label: '关联订单编号', minWidth: 120 } },
		{ attrs: { label: '时间', minWidth: 180, render: ({ row }) => formatDateTime(row.createdAt) } }
	]
});
