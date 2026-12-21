import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema = (initialVariantId: string): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '规格编号' },
			fields: [
				{
					prop: 'variantId',
					type: 'input',
					defaultValue: initialVariantId,
					attrs: { 'aria-label': '规格编号', placeholder: '规格编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '订单编号' },
			fields: [{ prop: 'orderId', type: 'input', attrs: { 'aria-label': '订单编号', placeholder: '订单编号', clearable: true } }]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '操作人' },
			fields: [
				{
					prop: 'actorRef',
					type: 'input',
					attrs: { 'aria-label': '操作人', placeholder: '请输入账号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '流水类型' },
			fields: [
				{
					prop: 'kind',
					type: 'select',
					attrs: {
						'aria-label': '流水类型',
						placeholder: '全部类型',
						options: [
							{ label: '全部类型', value: '' },
							{ label: '补货', value: 'restock' },
							{ label: '盘点', value: 'adjust' },
							{ label: '占用', value: 'reserve' },
							{ label: '释放', value: 'release' },
							{ label: '付款实扣', value: 'sale' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '流水时间范围' },
			fields: [
				{
					prop: 'dates',
					type: 'date',
					transform: (value: Date[]) => ({ createdFrom: value[0].toISOString(), createdTo: value[1].toISOString() }),
					attrs: {
						'aria-label': '流水时间范围',
						type: 'datetimerange',
						rangeSeparator: '至',
						startPlaceholder: '开始时间',
						endPlaceholder: '结束时间'
					}
				}
			]
		}
	]
});
