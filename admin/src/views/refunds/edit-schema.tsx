import type { TActionOption, TSearchSchema } from '@/components/base/BaseTable';
import type { IGetV1AdminRefundRequestsByIdRes as RefundDetail } from '@/api';

export interface ReviewModel {
	note: string;
	stop: boolean;
}

export type RefundCommand = 'approve' | 'reject' | 'execute';

export const commandTitle = (command: RefundCommand | '') =>
	command === 'approve' ? '同意退款' : command === 'reject' ? '拒绝退款' : '处理原退款';

export const commandDescription = (command: RefundCommand | '') =>
	command === 'execute'
		? '发起退款或查询本申请的退款进度，请核对处理结果。'
		: command === 'approve'
			? '批准后继续渠道退款，批准本身不代表到账；商品库存不会自动补回。'
			: '拒绝原因会向用户展示，请填写明确原因。';

export const commandActions = (options: {
	command: RefundCommand | '';
	model: ReviewModel;
	busy: boolean;
	uncertain: boolean;
	onSubmit: () => void;
}): TActionOption[] => [
	{ text: '取消', buttonProps: { disabled: options.busy }, handle: (editor) => editor.onClose() },
	{
		text: `确认${options.command === 'approve' ? '同意' : options.command === 'reject' ? '拒绝' : '处理'}`,
		buttonProps: {
			type: options.command === 'reject' ? 'danger' : 'primary',
			loading: options.busy,
			disabled: options.uncertain || (options.command === 'reject' && !options.model.note.trim())
		},
		handle: options.onSubmit
	}
];

export const commandSchema = (command: RefundCommand | '', delivery: RefundDetail['delivery'] | undefined, busy: boolean) =>
	command === 'execute'
		? {}
		: reviewSchema(
				command === 'reject',
				command === 'approve' && !!delivery && ['preparing', 'delivering'].includes(delivery.status),
				busy
			);

export const reviewSchema = (reject: boolean, confirmStop: boolean, disabled: boolean): TSearchSchema<ReviewModel> => ({
	attrs: { labelPosition: 'top', disabled },
	formItems: [
		{
			col: { span: 24 },
			attrs: { label: '审核意见' },
			fields: [
				{
					prop: 'note',
					type: 'input',
					attrs: {
						'aria-label': '审核意见',
						type: 'textarea',
						maxlength: 500,
						showWordLimit: true,
						placeholder: reject ? '拒绝原因（必填）' : '审核说明（选填）'
					}
				}
			]
		},
		...(confirmStop
			? [
					{
						col: { span: 24 },
						fields: [{ prop: 'stop', type: 'checkbox' as const, attrs: { label: '确认停止本订单配送', disabled } }]
					}
				]
			: [])
	]
});
