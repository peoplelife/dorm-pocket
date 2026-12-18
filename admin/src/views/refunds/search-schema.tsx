import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema = (initial: { orderId?: string; status?: string } = {}): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '退款申请编号' },
			fields: [
				{ prop: 'id', type: 'input', attrs: { 'aria-label': '退款申请编号', placeholder: '退款申请编号', clearable: true } }
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '订单编号' },
			fields: [
				{
					prop: 'orderId',
					type: 'input',
					defaultValue: initial.orderId || '',
					attrs: { 'aria-label': '订单编号', placeholder: '订单编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '付款客户编号' },
			fields: [
				{
					prop: 'customerId',
					type: 'input',
					attrs: { 'aria-label': '付款客户编号', placeholder: '付款客户编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '申请来源' },
			fields: [
				{
					prop: 'source',
					type: 'select',
					attrs: {
						'aria-label': '申请来源',
						placeholder: '全部来源',
						clearable: true,
						options: [
							{ value: '', label: '全部来源' },
							{ value: 'customer', label: '客户申请' },
							{ value: 'system', label: '系统退款' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '退款状态' },
			fields: [
				{
					prop: 'status',
					type: 'select',
					defaultValue: initial.status || '',
					attrs: {
						'aria-label': '退款状态',
						placeholder: '全部状态',
						clearable: true,
						options: [
							{ value: '', label: '全部状态' },
							{ value: 'pending_review', label: '待审核' },
							{ value: 'approved', label: '已批准，待处理' },
							{ value: 'processing', label: '处理中' },
							{ value: 'succeeded', label: '退款已到账' },
							{ value: 'rejected', label: '已拒绝' },
							{ value: 'failed', label: '处理失败' }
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
});
