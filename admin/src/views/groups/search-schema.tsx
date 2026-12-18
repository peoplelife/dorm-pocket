import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema: TSearchSchema = {
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '拼单编号' },
			fields: [{ prop: 'id', type: 'input', attrs: { 'aria-label': '拼单编号', placeholder: '拼单编号', clearable: true } }]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '发起人客户编号' },
			fields: [
				{
					prop: 'ownerCustomerId',
					type: 'input',
					attrs: { 'aria-label': '发起人客户编号', placeholder: '发起人客户编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '拼单状态' },
			fields: [
				{
					prop: 'status',
					type: 'select',
					attrs: {
						'aria-label': '拼单状态',
						placeholder: '全部状态',
						clearable: true,
						options: [
							{ value: '', label: '全部状态' },
							{ value: 'open', label: '选购中' },
							{ value: 'locked', label: '已生成订单' },
							{ value: 'completed', label: '已付款' },
							{ value: 'expired', label: '已过期' },
							{ value: 'cancelled', label: '已取消' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '创建时间' },
			fields: [
				{
					prop: 'dates',
					type: 'date',
					transform: (value: Date[]) => ({ createdFrom: value[0].toISOString(), createdTo: value[1].toISOString() }),
					attrs: {
						'aria-label': '创建时间',
						type: 'datetimerange',
						startPlaceholder: '创建开始时间',
						endPlaceholder: '创建结束时间',
						clearable: true
					}
				}
			]
		}
	]
};
