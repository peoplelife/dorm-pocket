import type { VNodeChild } from 'vue';
import type { TSearchSchema } from '@/components/base/BaseTable';

import { ElDivider, ElTag, ElDescriptions, ElDescriptionsItem, ElEmpty, ElSkeleton } from 'element-plus';
import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminOperationLogsByIdRes as OperationLog } from '@/api';

const operationStates: Record<string, string> = { success: '成功', failed: '处理失败' };
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

const actionLabels: Record<string, string> = {
	'shop.update': '修改店铺配置',
	'catalog.category.create': '新增商品分类',
	'catalog.category.update': '修改商品分类',
	'catalog.product.create': '新增商品',
	'catalog.product.update': '修改商品资料',
	'catalog.product.status': '修改商品上下架状态',
	'catalog.variant.create': '新增商品规格',
	'catalog.variant.update': '修改商品规格',
	'catalog.variant.enabled': '修改规格启用状态',
	'inventory.adjust': '调整库存',
	'orders.close': '关闭订单',
	'delivery.start': '开始配送',
	'delivery.complete': '确认送达',
	'finance.payment.reconcile': '核验支付结果',
	'finance.refund.review': '审核退款申请',
	'finance.refund.execute': '执行或核验退款',
	'customer.status': '修改客户账号状态',
	'system.user.create': '新增后台账号',
	'system.user.update': '修改后台账号',
	'system.user.delete': '删除后台账号',
	'system.role.create': '新增角色',
	'system.role.update': '修改角色',
	'system.role.delete': '删除角色',
	'system.menu.create': '新增菜单',
	'system.menu.update': '修改菜单',
	'system.menu.delete': '删除菜单'
};

const objectLabels: Record<string, string> = {
	shop: '店铺',
	category: '商品分类',
	product: '商品',
	variant: '商品规格',
	order: '订单',
	payment: '支付记录',
	refund_request: '退款申请',
	customer: '客户',
	admin_user: '后台账号',
	admin_role: '角色',
	admin_menu: '菜单'
};

const failureLabels: Record<string, string> = {
	'result.100001': '填写信息有误',
	'result.100002': '操作过于频繁',
	'result.110001': '账号或密码错误',
	'result.110004': '没有操作权限',
	'result.110005': '登录状态无效',
	'result.180001': '记录不存在',
	'result.180002': '当前状态不允许操作',
	'result.180003': '数据已发生变化或存在冲突',
	'result.180004': '支付结果尚未确认',
	'result.180005': '库存不足',
	'result.180006': '当前无法退款',
	'result.180007': '功能暂不可用',
	'result.180101': '依赖服务暂不可用',
	'result.500000': '服务处理异常'
};

export const operationActionLabel = (value: string) => actionLabels[value] || value;
export const operationActionOptions = Object.entries(actionLabels).map(([value, label]) => ({ value, label }));
export const operationObjectOptions = Object.entries(objectLabels).map(([value, label]) => ({ value, label }));

export const logSections = (log: OperationLog): { title: string; items: [string, VNodeChild][] }[] => [
	{
		title: '操作信息',
		items: [
			['日志编号', log.id],
			['操作人', log.actorName],
			['操作类型', operationActionLabel(log.action)],
			['操作对象', objectLabels[log.objectType] || log.objectType],
			['对象编号', log.objectId],
			['操作时间', formatTime(log.createdAt)]
		]
	},
	{
		title: '处理结果',
		items: [
			[
				'操作结果',
				<ElTag type={log.result === 'success' ? 'success' : log.result === 'failed' ? 'danger' : 'warning'}>
					{operationStates[log.result || ''] || log.result || '—'}
				</ElTag>
			],
			['变更摘要', log.summary],
			['失败类型', failureLabels[log.failureCategory || ''] || log.failureCategory]
		]
	},
	{
		title: '追溯信息',
		items: [
			['操作人标识', log.actorRef],
			['请求追踪编号', log.traceId]
		]
	}
];

export const detailSchema = (options: { allowed: boolean; loading: boolean }): TSearchSchema<OperationLog> => ({
	formItems: [
		{
			col: { span: 24 },
			fields: [
				{
					prop: 'id',
					type: 'custom',
					detailRender: (data) =>
						!options.allowed ? (
							<section>
								<ElEmpty description="暂无查看权限" />
							</section>
						) : options.loading ? (
							<section>
								<ElSkeleton animated rows={6} />
							</section>
						) : !data.id ? (
							<section>
								<ElEmpty description="暂无数据" />
							</section>
						) : (
							data.id &&
							logSections(data).map((section) => (
								<section key={section.title}>
									<ElDivider contentPosition="center">{section.title}</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{section.items.map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</section>
							))
						)
				}
			]
		}
	]
});
