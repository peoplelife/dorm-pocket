import type { TSearchSchema } from '@/components/base/BaseTable';
import { operationActionOptions, operationObjectOptions } from './detail-schema';

export const searchSchema: TSearchSchema = {
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '操作人标识' },
			fields: [
				{
					prop: 'actorRef',
					type: 'input',
					attrs: { 'aria-label': '操作人标识', placeholder: '操作人，例如 admin:1', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '操作类型' },
			fields: [
				{
					prop: 'action',
					type: 'select',
					attrs: { 'aria-label': '操作类型', placeholder: '全部操作类型', options: operationActionOptions, clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '对象类型' },
			fields: [
				{
					prop: 'objectType',
					type: 'select',
					attrs: { 'aria-label': '对象类型', placeholder: '全部对象类型', options: operationObjectOptions, clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '对象编号' },
			fields: [{ prop: 'objectId', type: 'input', attrs: { 'aria-label': '对象编号', placeholder: '对象编号', clearable: true } }]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '请求追踪编号' },
			fields: [
				{ prop: 'traceId', type: 'input', attrs: { 'aria-label': '请求追踪编号', placeholder: '请求追踪编号', clearable: true } }
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '操作结果' },
			fields: [
				{
					prop: 'result',
					type: 'select',
					attrs: {
						'aria-label': '操作结果',
						placeholder: '全部结果',
						clearable: true,
						options: [
							{ value: '', label: '全部结果' },
							{ value: 'success', label: '成功' },
							{ value: 'failed', label: '失败' }
						]
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '操作时间' },
			fields: [
				{
					prop: 'dates',
					type: 'date',
					transform: (value: Date[]) => ({ createdFrom: value[0].toISOString(), createdTo: value[1].toISOString() }),
					attrs: {
						'aria-label': '操作时间',
						type: 'datetimerange',
						startPlaceholder: '操作开始时间',
						endPlaceholder: '操作结束时间',
						clearable: true
					}
				}
			]
		}
	]
};
