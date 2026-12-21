import { computed, defineComponent, onBeforeUnmount, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
	BaseTable,
	TableEditor,
	type BaseTableInstance,
	type TableEditorInstance,
	type TActionOption
} from '@/components/base/BaseTable';

import { usePermission } from '@/hooks/usePermission';
import {
	getV1AdminOrdersById as getOrder,
	postV1AdminOrdersByIdClose as closeOrder,
	postV1AdminOrdersByOrderIdDeliveryComplete as completeDelivery,
	postV1AdminOrdersByOrderIdDeliveryStart as startDelivery
} from '@/api';
import { ElAlert, ElMessage } from 'element-plus';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import { detailSchema } from './detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';

import { actionNames as closeActionNames, confirmNames as closeConfirmNames, editSchema as closeSchema } from './edit-schema';
import {
	actionNames as deliveryActionNames,
	confirmNames as deliveryConfirmNames,
	editSchema as deliverySchema,
	type DeliveryAction
} from '../delivery/edit-schema';
import type { IGetV1AdminOrdersRes, IGetV1AdminOrdersByIdRes as OrderDetail } from '@/api';

type FulfilmentAction = IGetV1AdminOrdersRes['list'][number]['allowedActions'][number];

type OrderRow = IGetV1AdminOrdersRes['list'][number];

function positivePage(value: unknown, fallback: number, max = Number.MAX_SAFE_INTEGER) {
	const number = Number(value);
	return Number.isSafeInteger(number) && number >= 1 && number <= max ? number : fallback;
}

function queryText(value: unknown) {
	return typeof value === 'string' ? value : '';
}

export default defineComponent({
	name: 'ManagementOrders',
	setup() {
		const router = useRouter();
		const route = useRoute();
		const canRead = usePermission('orders:read');
		const canPayments = usePermission('finance:payment:read');
		const canRefunds = usePermission('finance:refund:read');
		const table = ref<BaseTableInstance>();
		const filters = searchSchema(route.query);
		const pagination = {
			currentPage: positivePage(route.query.page, 1),
			pageSize: positivePage(route.query.pageSize, 20, 50)
		};
		const id = ref('');
		const order = shallowRef<OrderDetail | null>(null);
		const orderLoading = ref(false);
		let orderRevision = 0;
		async function loadOrder() {
			const revision = ++orderRevision;
			const target = id.value;
			if (!target || !canRead.value) {
				order.value = null;
				orderLoading.value = false;
				return false;
			}
			orderLoading.value = true;
			try {
				const result = await getOrder({ id: target });
				if (revision !== orderRevision) return false;
				order.value = result;
				return true;
			} catch {
				if (revision === orderRevision) order.value = null;
				return false;
			} finally {
				if (revision === orderRevision) orderLoading.value = false;
			}
		}
		watch(
			id,
			() => {
				orderRevision++;
				order.value = null;
				orderLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(canRead, loadOrder);
		onBeforeUnmount(() => {
			orderRevision++;
		});
		const selected = ref<OrderRow | null>(null);
		const target = () =>
			selected.value && canRead.value
				? {
						orderId: selected.value.id,
						orderNo: selected.value.orderNo,
						allowedActions: selected.value.allowedActions
					}
				: null;
		const reload = async () => {
			try {
				if (!selected.value || !canRead.value) return false;
				selected.value = await getOrder({ id: selected.value.id });
				return (await table.value?.refresh()) ?? false;
			} catch {
				return false;
			}
		};
		const canClose = usePermission('orders:close');
		const closeAllowed = (closeAction: 'close', actions: FulfilmentAction[]) => actions.includes(closeAction) && canClose.value;
		const closeAction = ref<'close' | null>(null);
		const closeEditorRef = ref<TableEditorInstance>();
		const closeTarget = ref<ReturnType<typeof target>>(null);
		const closeSaving = ref(false);
		const closeReading = ref(false);
		const closeFailed = ref(false);
		const closeBlocked = new Set<string>();
		const closeForm = reactive({ reason: '' });
		const { markSaved: closeMarkSaved } = useDirtyForm(() => (closeAction.value ? closeForm : null), closeSaving);
		const closeWritable = computed(
			() => !!closeAction.value && !!target() && closeAllowed(closeAction.value, target()!.allowedActions)
		);
		function closeOpen(next: 'close', object = target()) {
			if (closeSaving.value || !object || !closeAllowed(next, object.allowedActions)) return;
			closeTarget.value = { ...object };
			closeAction.value = next;
			closeFailed.value = closeBlocked.has(object.orderId);
			closeMarkSaved();
			closeEditorRef.value?.openEdit(object);
		}
		function closeDismiss(done?: () => void) {
			if (closeSaving.value || closeReading.value) return;
			closeAction.value = null;
			closeMarkSaved();
			done?.();
		}
		async function closeSubmit() {
			if (closeSaving.value || closeFailed.value || !closeAction.value || !closeTarget.value || !closeWritable.value) return;
			const object = closeTarget.value;
			const reason = closeForm.reason.trim();
			if (!reason || reason.length > 240) {
				ElMessage.error('请填写1～240字的关闭原因');
				return;
			}
			closeSaving.value = true;
			try {
				await closeOrder({ id: object.orderId, reason });
			} catch (cause) {
				closeBlocked.add(object.orderId);
				closeFailed.value = true;
				closeSaving.value = false;
				return;
			}
			// 成功后立即结束原操作，后续读取失败不能恢复写入。
			closeEditorRef.value?.close();
			closeAction.value = null;
			closeMarkSaved();
			ElMessage.success('订单已关闭');
			try {
				if ((await reload()) === false) closeBlocked.add(object.orderId);
				else closeBlocked.delete(object.orderId);
			} catch (cause) {
				closeBlocked.add(object.orderId);
			} finally {
				closeSaving.value = false;
			}
		}
		async function closeRead() {
			if (closeReading.value || closeSaving.value) return;
			closeReading.value = true;
			try {
				const closeRead = await reload();
				if (closeRead !== false && closeTarget.value) closeBlocked.delete(closeTarget.value.orderId);

				if (closeRead !== false) ElMessage.success('已刷新当前记录');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				closeReading.value = false;
			}
		}
		const closeActions = computed<TActionOption[]>(() => [
			{
				text: '关闭操作',
				buttonProps: { disabled: closeSaving.value || closeReading.value },
				handle: (editor) => editor.onClose()
			},
			...(closeFailed.value
				? [{ text: '读取当前订单', buttonProps: { type: 'primary' as const, loading: closeReading.value }, handle: closeRead }]
				: closeAction.value && closeWritable.value
					? [
							{
								text: closeConfirmNames[closeAction.value],
								buttonProps: { type: 'danger' as const, loading: closeSaving.value },
								handle: closeSubmit
							}
						]
					: [])
		]);
		const canStart = usePermission('delivery:start');
		const canComplete = usePermission('delivery:complete');
		const deliveryAllowed = (deliveryAction: DeliveryAction, actions: FulfilmentAction[]) =>
			actions.includes(deliveryAction) && (deliveryAction === 'start_delivery' ? canStart.value : canComplete.value);
		const deliveryAction = ref<DeliveryAction | null>(null);
		const deliveryEditorRef = ref<TableEditorInstance>();
		const deliveryTarget = ref<ReturnType<typeof target>>(null);
		const deliverySaving = ref(false);
		const deliveryReading = ref(false);
		const deliveryFailed = ref(false);
		const deliveryBlocked = new Set<string>();
		const deliveryForm = reactive({ courierName: '', courierPhone: '' });
		const { markSaved: deliveryMarkSaved } = useDirtyForm(() => (deliveryAction.value ? deliveryForm : null), deliverySaving);
		const deliveryWritable = computed(
			() => !!deliveryAction.value && !!target() && deliveryAllowed(deliveryAction.value, target()!.allowedActions)
		);
		function deliveryOpen(next: DeliveryAction, object = target()) {
			if (deliverySaving.value || !object || !deliveryAllowed(next, object.allowedActions)) return;
			deliveryTarget.value = { ...object };
			deliveryAction.value = next;
			deliveryFailed.value = deliveryBlocked.has(object.orderId);
			deliveryMarkSaved();
			deliveryEditorRef.value?.openEdit(object);
		}
		function deliveryDismiss(done?: () => void) {
			if (deliverySaving.value || deliveryReading.value) return;
			deliveryAction.value = null;
			deliveryMarkSaved();
			done?.();
		}
		async function deliverySubmit() {
			if (
				deliverySaving.value ||
				deliveryFailed.value ||
				!deliveryAction.value ||
				!deliveryTarget.value ||
				!deliveryWritable.value
			)
				return;
			const currentAction = deliveryAction.value;
			const object = deliveryTarget.value;
			const courierName = deliveryForm.courierName.trim();
			const courierPhone = deliveryForm.courierPhone.trim();
			if (
				currentAction === 'start_delivery' &&
				(!courierName ||
					courierName.length > 80 ||
					courierPhone.length < 7 ||
					courierPhone.length > 32 ||
					!/^[\d +()\-]+$/.test(courierPhone) ||
					(courierPhone.match(/\d/g) || []).length < 7)
			) {
				ElMessage.error('请填写配送联系人及有效联系电话（至少7位数字）');
				return;
			}
			deliverySaving.value = true;
			try {
				if (currentAction === 'start_delivery') await startDelivery({ orderId: object.orderId, courierName, courierPhone });
				else await completeDelivery({ orderId: object.orderId });
			} catch (cause) {
				deliveryBlocked.add(object.orderId);
				deliveryFailed.value = true;
				deliverySaving.value = false;
				return;
			}
			// 成功后立即结束原操作，后续读取失败不能恢复写入。
			deliveryEditorRef.value?.close();
			deliveryAction.value = null;
			deliveryMarkSaved();
			ElMessage.success(currentAction === 'start_delivery' ? '配送已开始' : '订单已确认送达');
			try {
				if ((await reload()) === false) deliveryBlocked.add(object.orderId);
				else deliveryBlocked.delete(object.orderId);
			} catch (cause) {
				deliveryBlocked.add(object.orderId);
			} finally {
				deliverySaving.value = false;
			}
		}
		async function deliveryRead() {
			if (deliveryReading.value || deliverySaving.value) return;
			deliveryReading.value = true;
			try {
				const deliveryRead = await reload();
				if (deliveryRead !== false && deliveryTarget.value) deliveryBlocked.delete(deliveryTarget.value.orderId);

				if (deliveryRead !== false) ElMessage.success('已刷新当前记录');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				deliveryReading.value = false;
			}
		}
		const deliveryActions = computed<TActionOption[]>(() => [
			{
				text: '关闭操作',
				buttonProps: { disabled: deliverySaving.value || deliveryReading.value },
				handle: (editor) => editor.onClose()
			},
			...(deliveryFailed.value
				? [
						{
							text: '读取当前订单',
							buttonProps: { type: 'primary' as const, loading: deliveryReading.value },
							handle: deliveryRead
						}
					]
				: deliveryAction.value && deliveryWritable.value
					? [
							{
								text: deliveryConfirmNames[deliveryAction.value],
								buttonProps: { type: 'primary' as const, loading: deliverySaving.value },
								handle: deliverySubmit
							}
						]
					: [])
		]);
		const allowed = (action: FulfilmentAction, actions: FulfilmentAction[]) =>
			action === 'close' ? closeAllowed(action, actions) : deliveryAllowed(action, actions);
		function act(row: OrderRow, action: FulfilmentAction) {
			selected.value = row;
			if (action === 'close') closeOpen(action);
			else deliveryOpen(action);
		}
		function openFromRoute() {
			const id = queryText(route.query.id);
			if (id) table.value?.openView({ id });
		}
		watch(() => route.query.id, openFromRoute);
		onMounted(openFromRoute);
		const details = (row: OrderRow) => {
			table.value?.openView(row);
		};
		return () => (
			<section class="management-page">
				<BaseTable
					ref={table}
					detailSchema={detailSchema({
						canRead: canRead.value,
						canPayments: canPayments.value,
						canRefunds: canRefunds.value,
						loading: orderLoading.value
					})}
					editModel={order.value ?? {}}
					drawerWidth="min(1120px, 94vw)"
					drawerProps={{ title: '订单详情' }}
					beforeOpen={({ row }) => {
						if (!/^[1-9]\d*$/.test(row.id)) {
							ElMessage.error('订单ID无效，请从订单或配送列表进入');
							return false;
						}
						id.value = row.id;
						return loadOrder();
					}}
					onClosed={() => {
						id.value = '';
					}}
					detailActions={[
						{
							text: '关闭详情',
							handle: (editor) => editor.onClose()
						}
					]}
					rowKey="id"
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={() =>
						tableConfig(details, canRead.value, {
							route,
							router,
							...pagination,
							saving: () => closeSaving.value || closeReading.value || deliverySaving.value || deliveryReading.value,
							allowed,
							act
						})
					}
					tableTitle="订单列表"
					tableActions={[]}
					searchSchema={filters}
				/>
				<TableEditor
					ref={closeEditorRef}
					drawerWidth="min(560px, 94vw)"
					drawerProps={{
						title: closeAction.value ? closeActionNames[closeAction.value] : '',
						closeDisabled: closeSaving.value || closeReading.value
					}}
					editSchema={closeSchema(closeSaving.value || closeFailed.value || !closeWritable.value)}
					editModel={closeForm}
					onUpdate:editModel={(value) => Object.assign(closeForm, value)}
					editActions={closeActions.value}
					onClose={() => closeDismiss()}
					v-slots={{
						editorBefore: () => (
							<>
								<p>
									订单：<strong>{closeTarget.value?.orderNo}</strong>
								</p>
								<ElAlert
									title="仅关闭未付款订单；渠道结果未决时不会释放库存。关单成功后释放原占用并结束关联拼单。"
									type="warning"
									closable={false}
								/>
							</>
						),
						editAfter: () =>
							closeFailed.value && <p class="management-muted">输入已保留。请先重新查看订单并核对结果，再进行操作。</p>
					}}
				/>
				<TableEditor
					ref={deliveryEditorRef}
					drawerWidth="min(560px, 94vw)"
					drawerProps={{
						title: deliveryAction.value ? deliveryActionNames[deliveryAction.value] : '',
						closeDisabled: deliverySaving.value || deliveryReading.value
					}}
					editSchema={deliverySchema(
						deliveryAction.value,
						deliverySaving.value || deliveryFailed.value || !deliveryWritable.value
					)}
					editModel={deliveryForm}
					onUpdate:editModel={(value) => Object.assign(deliveryForm, value)}
					editActions={deliveryActions.value}
					onClose={() => deliveryDismiss()}
					v-slots={{
						editorBefore: () => (
							<>
								<p>
									订单：<strong>{deliveryTarget.value?.orderNo}</strong>
								</p>
								{deliveryAction.value === 'complete_delivery' && (
									<ElAlert title="请核实本订单商品已全部送达。确认后订单完成。" type="warning" closable={false} />
								)}
							</>
						),
						editAfter: () =>
							deliveryFailed.value && <p class="management-muted">输入已保留。请先重新查看订单并核对结果，再进行操作。</p>
					}}
				/>
			</section>
		);
	}
});
