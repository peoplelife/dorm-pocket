import type { TSearchSchema } from '@/components/base/BaseTable';

export interface ShopForm {
	name: string;
	deliveryFee: string;
	freeDeliveryThreshold: string;
	etaMinMinutes: number;
	etaMaxMinutes: number;
	paymentTimeoutMinutes: number;
	groupMinMembers: number;
	groupMaxMembers: number;
	groupDurationMinutes: number;
	supportContact: string;
	userAgreementUrl: string;
	privacyPolicyUrl: string;
	accountClosureUrl: string;
}

const integerField = (
	label: string,
	key:
		| 'etaMinMinutes'
		| 'etaMaxMinutes'
		| 'paymentTimeoutMinutes'
		| 'groupMinMembers'
		| 'groupMaxMembers'
		| 'groupDurationMinutes',
	min: number,
	max = 32767
): NonNullable<TSearchSchema<ShopForm>['formItems']>[number] => ({
	col: { xs: 24, sm: 12 },
	attrs: { label, required: true },
	fields: [{ prop: key, type: 'number', attrs: { 'aria-label': label, min, max, precision: 0, controlsPosition: 'right' } }]
});

export const editSchema = (options: { saving: boolean; writable: boolean }): TSearchSchema<ShopForm> => ({
	attrs: { labelPosition: 'top', disabled: options.saving || !options.writable },
	formItems: [
		{
			col: { span: 24 },
			attrs: { labelWidth: '0px' },
			fields: [{ prop: 'shopInformationTitle', type: 'custom', render: () => <h2 class="management-section-title">店铺信息</h2> }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '店铺名称', required: true },
			fields: [{ prop: 'name', type: 'input', attrs: { 'aria-label': '店铺名称', maxlength: 80 } }]
		},
		{
			col: { span: 24 },
			attrs: { label: '客服说明' },
			fields: [
				{ prop: 'supportContact', type: 'input', attrs: { 'aria-label': '客服说明', type: 'textarea', maxlength: 200, rows: 3 } }
			]
		},
		{
			col: { span: 24 },
			attrs: { labelWidth: '0px' },
			fields: [
				{ prop: 'deliveryPaymentTitle', type: 'custom', render: () => <h2 class="management-section-title">配送与付款</h2> }
			]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '基础配送费（元）', required: true },
			fields: [{ prop: 'deliveryFee', type: 'input', attrs: { 'aria-label': '基础配送费（元）' } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '免配送门槛（元）' },
			fields: [
				{
					prop: 'freeDeliveryThreshold',
					type: 'input',
					attrs: { 'aria-label': '免配送门槛（元）', placeholder: '留空不启用，填 0 始终免配送' }
				}
			]
		},
		integerField('预计送达最小分钟', 'etaMinMinutes', 0),
		integerField('预计送达最大分钟', 'etaMaxMinutes', 0),
		integerField('付款时限（分钟）', 'paymentTimeoutMinutes', 1),
		{
			col: { span: 24 },
			attrs: { labelWidth: '0px' },
			fields: [{ prop: 'groupRulesTitle', type: 'custom', render: () => <h2 class="management-section-title">拼单规则</h2> }]
		},
		integerField('最少成员', 'groupMinMembers', 2, 20),
		integerField('最多成员', 'groupMaxMembers', 2, 20),
		integerField('开放时长（分钟）', 'groupDurationMinutes', 1),
		{
			col: { span: 24 },
			attrs: { labelWidth: '0px' },
			fields: [{ prop: 'policyLinksTitle', type: 'custom', render: () => <h2 class="management-section-title">政策入口</h2> }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '用户协议链接' },
			fields: [{ prop: 'userAgreementUrl', type: 'input', attrs: { 'aria-label': '用户协议链接' } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '隐私政策链接' },
			fields: [{ prop: 'privacyPolicyUrl', type: 'input', attrs: { 'aria-label': '隐私政策链接' } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '账号注销指引链接' },
			fields: [{ prop: 'accountClosureUrl', type: 'input', attrs: { 'aria-label': '账号注销指引链接' } }]
		}
	]
});
