import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema = (initial: { orderId?: string; status?: string } = {}): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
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
			attrs: { label: '支付单号' },
			fields: [
				{
					prop: 'merchantPaymentNo',
					type: 'input',
					attrs: { 'aria-label': '支付单号', placeholder: '支付单号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '支付渠道' },
			fields: [
				{
					prop: 'provider',
					type: 'select',
					attrs: {
						'aria-label': '支付渠道',
						placeholder: '全部渠道',
						clearable: true,
						options: [
							{ value: '', label: '全部渠道' },
							{ value: 'wechat', label: '微信' },
							{ value: 'alipay', label: '支付宝' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '支付状态' },
			fields: [
				{
					prop: 'status',
					type: 'select',
					defaultValue: initial.status || '',
					attrs: {
						'aria-label': '支付状态',
						placeholder: '全部支付状态',
						clearable: true,
						options: [
							{ value: '', label: '全部支付状态' },
							{ value: 'created', label: '待授权' },
							{ value: 'processing', label: '结果未决' },
							{ value: 'succeeded', label: '核验收款成功' },
							{ value: 'closed', label: '已关闭' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '资金来源' },
			fields: [
				{
					prop: 'fundingSource',
					type: 'select',
					attrs: {
						'aria-label': '资金来源',
						placeholder: '全部资金来源',
						clearable: true,
						options: [
							{ value: '', label: '全部资金来源' },
							{ value: 'real', label: '真实渠道' },
							{ value: 'simulated', label: '模拟资金' },
							{ value: 'unverified', label: '来源待核实' }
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
