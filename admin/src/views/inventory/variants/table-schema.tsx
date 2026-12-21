import type { TBaseTableConfig } from '@/components/base/BaseTable';

import { ElButton, ElTag } from 'element-plus';
import { formatDateTime } from '@/utils/time';
import { getV1AdminInventoryVariants } from '@/api';
import type { IGetV1AdminInventoryVariantsRes } from '@/api';

type InventoryBalance = IGetV1AdminInventoryVariantsRes['list'][number];

const productStatusLabels: Record<string, string> = { draft: '草稿', active: '上架', inactive: '下架' };

interface InventoryTableOptions {
	readable: boolean;
	canAdjust: boolean;
	onAdjust: (row: InventoryBalance) => void;
}

export const tableConfig = (options: InventoryTableOptions): TBaseTableConfig => ({
	attrs: { emptyText: options.readable ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: options.readable,
		api: getV1AdminInventoryVariants
	},
	pagination: {
		pageSize: 20,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	},
	columns: [
		{ attrs: { prop: 'productName', label: '商品名称', minWidth: 180 } },
		{ attrs: { prop: 'variantName', label: '规格', minWidth: 150 } },
		{
			attrs: {
				label: '状态',
				width: 110,
				render: ({ row }) => (
					<ElTag
						type={!row.enabled || row.productStatus === 'draft' ? 'info' : row.productStatus === 'active' ? 'success' : 'warning'}
					>
						{row.enabled ? productStatusLabels[row.productStatus] || row.productStatus : '停用'}
					</ElTag>
				)
			}
		},
		{ attrs: { prop: 'onHandQuantity', label: '实存', width: 100 } },
		{ attrs: { prop: 'reservedQuantity', label: '占用', width: 100 } },
		{
			attrs: {
				label: '可售',
				width: 110,
				render: ({ row }) => <span>{row.availableQuantity === 0 ? '0 · 售罄' : row.availableQuantity}</span>
			}
		},
		{ attrs: { label: '更新时间', minWidth: 170, render: ({ row }) => formatDateTime(row.updatedAt) } },
		{
			attrs: {
				label: '操作',
				minWidth: 180,
				fixed: 'right',
				render: ({ row }) => (
					<>
						{options.canAdjust && (
							<ElButton type="primary" link onClick={() => options.onAdjust(row)}>
								补货 / 盘点
							</ElButton>
						)}
					</>
				)
			}
		}
	]
});

export const verificationTableConfig = (): TBaseTableConfig => ({
	attrs: { maxHeight: 220 },
	columns: [
		{ attrs: { prop: 'id', label: '流水编号' } },
		{ attrs: { prop: 'onHandDelta', label: '实存增减', width: 100 } },
		{ attrs: { prop: 'onHandAfter', label: '变更后实存', width: 110 } },
		{ attrs: { prop: 'reason', label: '原因' } },
		{ attrs: { prop: 'actorName', label: '操作人' } }
	]
});
