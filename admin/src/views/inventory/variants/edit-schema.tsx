import type { TSearchSchema } from '@/components/base/BaseTable';

export const editSchema = (kind: 'restock' | 'adjust'): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '调整类型' },
			fields: [
				{
					prop: 'kind',
					type: 'select',
					attrs: {
						options: [
							{ label: '补货（增加）', value: 'restock' },
							{ label: '盘点（目标实存）', value: 'adjust' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: kind === 'restock' ? '增加数量' : '目标实存', required: true },
			fields: [
				{
					prop: 'quantity',
					type: 'inputNumber',
					attrs: { min: kind === 'restock' ? 1 : 0, max: 2147483647, precision: 0 }
				}
			]
		},
		{
			col: { span: 24 },
			attrs: { label: '调整原因', required: true },
			fields: [{ prop: 'reason', type: 'input', attrs: { type: 'textarea', rows: 3, maxlength: 240 } }]
		}
	]
});
