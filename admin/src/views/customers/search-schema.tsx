import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema: TSearchSchema = {
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '客户编号' },
			fields: [{ prop: 'id', type: 'input', attrs: { 'aria-label': '客户编号', placeholder: '客户编号', clearable: true } }]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '客户关键词' },
			fields: [
				{
					prop: 'keyword',
					type: 'input',
					attrs: { 'aria-label': '客户关键词', placeholder: '昵称、账号或已绑定号码', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '客户状态' },
			fields: [
				{
					prop: 'status',
					type: 'select',
					attrs: {
						'aria-label': '客户状态',
						placeholder: '全部状态',
						clearable: true,
						options: [
							{ value: '', label: '全部状态' },
							{ value: 'active', label: '已启用' },
							{ value: 'disabled', label: '已禁用' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '注册时间' },
			fields: [
				{
					prop: 'dates',
					type: 'date',
					transform: (value: Date[]) => ({ createdFrom: value[0].toISOString(), createdTo: value[1].toISOString() }),
					attrs: {
						'aria-label': '注册时间',
						type: 'datetimerange',
						startPlaceholder: '注册开始时间',
						endPlaceholder: '注册结束时间',
						clearable: true
					}
				}
			]
		}
	]
};
