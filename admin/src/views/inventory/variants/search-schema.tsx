import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema = (initialValues: { productId: string; soldOut: string }): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '商品或规格' },
			fields: [
				{
					prop: 'keyword',
					type: 'input',
					attrs: { 'aria-label': '商品或规格', placeholder: '商品或规格名称', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '商品编号' },
			fields: [
				{
					prop: 'productId',
					type: 'input',
					defaultValue: initialValues.productId,
					attrs: { 'aria-label': '商品编号', placeholder: '商品编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '售罄状态' },
			fields: [
				{
					prop: 'soldOut',
					defaultValue: initialValues.soldOut,
					type: 'select',
					attrs: {
						'aria-label': '售罄状态',
						placeholder: '全部库存',
						options: [
							{ value: '', label: '全部库存' },
							{ value: 'true', label: '已售罄' },
							{ value: 'false', label: '有可售库存' }
						]
					}
				}
			]
		}
	]
});
