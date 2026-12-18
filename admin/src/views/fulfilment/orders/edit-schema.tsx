import type { TSearchSchema } from '@/components/base/BaseTable';

export interface CloseOrderModel {
	reason: string;
}

export const actionNames = { close: '关闭未付款订单' };
export const confirmNames = { close: '确认关闭订单' };

export const editSchema = (disabled: boolean): TSearchSchema<CloseOrderModel> => ({
	attrs: { labelPosition: 'top', disabled },
	formItems: [
		{
			col: { span: 24 },
			attrs: { label: '关闭原因', required: true },
			fields: [
				{
					prop: 'reason',
					type: 'input',
					attrs: { type: 'textarea', maxlength: 240, showWordLimit: true, 'aria-label': '关闭原因' }
				}
			]
		}
	]
});
