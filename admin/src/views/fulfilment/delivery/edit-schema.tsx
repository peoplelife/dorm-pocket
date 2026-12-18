import type { TSearchSchema } from '@/components/base/BaseTable';
import type { IGetV1AdminOrdersRes } from '@/api';

type FulfilmentAction = IGetV1AdminOrdersRes['list'][number]['allowedActions'][number];

export type DeliveryAction = Exclude<FulfilmentAction, 'close'>;

export interface DeliveryModel {
	courierName: string;
	courierPhone: string;
}

export const actionNames = { start_delivery: '开始配送', complete_delivery: '确认送达' };
export const confirmNames = { start_delivery: '确认开始配送', complete_delivery: '确认订单已送达' };

export const editSchema = (action: DeliveryAction | null, disabled: boolean): TSearchSchema<DeliveryModel> => ({
	attrs: { labelPosition: 'top', disabled },
	formItems:
		action === 'start_delivery'
			? [
					{
						col: { xs: 24, sm: 12 },
						attrs: { label: '配送联系人', required: true },
						fields: [{ prop: 'courierName', type: 'input', attrs: { maxlength: 80, 'aria-label': '配送联系人' } }]
					},
					{
						col: { xs: 24, sm: 12 },
						attrs: { label: '配送联系电话', required: true },
						fields: [{ prop: 'courierPhone', type: 'input', attrs: { maxlength: 32, 'aria-label': '配送联系电话' } }]
					}
				]
			: []
});
