import type { TSearchSchema } from '@/components/base/BaseTable';

import { publicImageUrl } from '@/utils/image';
import { formatDateTime } from '@/utils/time';
import { ElDivider, ElTag } from 'element-plus';
import type { IGetV1AdminProductsByIdRes as ProductDetail } from '@/api';

const productStatusLabels: Record<string, string> = { draft: '草稿', active: '上架', inactive: '下架' };

export const detailSchema: TSearchSchema = {
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { span: 24 },
			fields: [
				{
					prop: 'productInformationTitle',
					type: 'custom',
					detailRender: () => <ElDivider contentPosition="center">商品信息</ElDivider>
				}
			]
		},
		{ col: { span: 24 }, attrs: { label: '商品编号' }, fields: [{ prop: 'id', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '商品名称' }, fields: [{ prop: 'name', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '所属分类' }, fields: [{ prop: 'categoryName', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '商品状态' }, fields: [{ prop: 'status', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '排序' }, fields: [{ prop: 'sortOrder', type: 'input' }] },
		{
			col: { span: 24 },
			fields: [
				{
					prop: 'productDescriptionTitle',
					type: 'custom',
					detailRender: () => <ElDivider contentPosition="center">商品介绍</ElDivider>
				}
			]
		},
		{ col: { span: 24 }, attrs: { label: '商品主图' }, fields: [{ prop: 'coverImageUrl', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '商品描述' }, fields: [{ prop: 'description', type: 'input' }] },
		{
			col: { span: 24 },
			fields: [
				{
					prop: 'recordTimeTitle',
					type: 'custom',
					detailRender: () => <ElDivider contentPosition="center">记录时间</ElDivider>
				}
			]
		},
		{ col: { span: 24 }, attrs: { label: '创建时间' }, fields: [{ prop: 'createdAt', type: 'input' }] },
		{ col: { span: 24 }, attrs: { label: '更新时间' }, fields: [{ prop: 'updatedAt', type: 'input' }] }
	]
};

export const detailModel = (product: ProductDetail) => ({
	...product,
	status: (
		<ElTag type={product.status === 'active' ? 'success' : product.status === 'draft' ? 'info' : 'warning'}>
			{productStatusLabels[product.status] || product.status}
		</ElTag>
	),
	coverImageUrl: product.coverImageUrl ? (
		<img class="management-image" src={publicImageUrl(product.coverImageUrl)} alt={product.name} />
	) : (
		'—'
	),
	description: product.description || '—',
	createdAt: formatDateTime(product.createdAt),
	updatedAt: formatDateTime(product.updatedAt)
});
