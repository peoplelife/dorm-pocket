import type { VNodeChild } from 'vue';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminShopRes as ShopSettings } from '@/api';

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

export const detailSections = (shop: ShopSettings): { title: string; items: [string, VNodeChild][] }[] => [
	{
		title: '店铺信息',
		items: [
			['店铺名称', shop.name],
			['客服说明', shop.supportContact || '—'],
			['最后更新', formatDateTime(shop.updatedAt)]
		]
	},
	{
		title: '配送与付款',
		items: [
			['基础配送费（元）', centsToYuan(shop.deliveryFeeCents)],
			['免配送门槛（元）', shop.freeDeliveryThresholdCents == null ? '未启用' : centsToYuan(shop.freeDeliveryThresholdCents)],
			['预计送达时间（分钟）', `${shop.etaMinMinutes} ～ ${shop.etaMaxMinutes}`],
			['付款时限（分钟）', shop.paymentTimeoutMinutes]
		]
	},
	{
		title: '拼单规则',
		items: [
			['最少成员人数', shop.groupMinMembers],
			['最多成员人数', shop.groupMaxMembers],
			['开放时长（分钟）', shop.groupDurationMinutes]
		]
	},
	{
		title: '政策入口',
		items: [
			['用户协议链接', shop.userAgreementUrl || '—'],
			['隐私政策链接', shop.privacyPolicyUrl || '—'],
			['账号注销指引链接', shop.accountClosureUrl || '—']
		]
	}
];
