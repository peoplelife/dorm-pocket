import type { TSearchSchema } from '@/components/base/BaseTable';

export const searchSchema: TSearchSchema = {
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '分类名称' },
			fields: [{ prop: 'name', type: 'input', attrs: { 'aria-label': '分类名称', placeholder: '分类名称', clearable: true } }]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '分类状态' },
			fields: [
				{
					prop: 'enabled',
					type: 'select',
					attrs: {
						'aria-label': '分类状态',
						placeholder: '全部状态',
						options: [
							{ label: '全部状态', value: '' },
							{ label: '启用', value: 'true' },
							{ label: '停用', value: 'false' }
						]
					}
				}
			]
		}
	]
};
