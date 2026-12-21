import type { TSearchSchema } from '@/components/base/BaseTable';
function queryText(value: unknown) {
	return typeof value === 'string' ? value : '';
}

export const deliveryPhases = [
	['preparing', '备货中'],
	['delivering', '配送中'],
	['delivered', '已送达'],
	['stopped', '已停配']
];

export const searchSchema = (values: Record<string, unknown> = {}): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '配送状态' },
			fields: [
				{
					prop: 'status',
					type: 'select',
					defaultValue: queryText(values.status),
					attrs: {
						'aria-label': '配送状态',
						placeholder: '配送状态',
						clearable: true,
						options: [{ value: '', label: '全部配送状态' }, ...deliveryPhases.map(([value, label]) => ({ value, label }))]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '订单号' },
			fields: [
				{
					prop: 'orderNo',
					type: 'input',
					defaultValue: queryText(values.orderNo),
					attrs: { 'aria-label': '订单号', placeholder: '订单号', maxlength: 40, clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '楼栋' },
			fields: [
				{
					prop: 'buildingName',
					type: 'input',
					defaultValue: queryText(values.buildingName),
					attrs: { 'aria-label': '楼栋', placeholder: '输入楼栋名称', maxlength: 80, clearable: true }
				}
			]
		},
		...(
			[
				['createdFrom', '创建起始时间'],
				['createdTo', '创建结束时间']
			] as const
		).map(([prop, label]) => ({
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label },
			fields: [
				{
					prop,
					type: 'date' as const,
					defaultValue: queryText(values[prop]),
					attrs: { 'aria-label': label, type: 'datetime', valueFormat: 'YYYY-MM-DDTHH:mm' }
				}
			]
		}))
	]
});
