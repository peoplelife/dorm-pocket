import { computed, defineComponent, onBeforeUnmount, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElAlert, ElMessage } from 'element-plus';
import {
	BaseTable,
	TableEditor,
	type BaseTableInstance,
	type TableEditorInstance,
	type TActionOption
} from '@/components/base/BaseTable';
import {
	getV1AdminDeliveries as listDeliveries,
	getV1AdminOrdersById as getOrder,
	postV1AdminOrdersByOrderIdDeliveryComplete as completeDelivery,
	postV1AdminOrdersByOrderIdDeliveryStart as startDelivery
} from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import { detailSchema as orderDetailSchema } from '../orders/detail-schema';
import { actionNames, confirmNames, editSchema, type DeliveryAction } from './edit-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import type { IGetV1AdminDeliveriesRes, IGetV1AdminOrdersRes, IGetV1AdminOrdersByIdRes as OrderDetail } from '@/api';

type DeliveryRow = IGetV1AdminDeliveriesRes['list'][number];

type FulfilmentAction = IGetV1AdminOrdersRes['list'][number]['allowedActions'][number];

function positivePage(value: unknown, fallback: number, max = Number.MAX_SAFE_INTEGER) {
	const number = Number(value);
	return Number.isSafeInteger(number) && number >= 1 && number <= max ? number : fallback;
}

function queryText(value: unknown) {
	return typeof value === 'string' ? value : '';
}

export default defineComponent({
	name: 'ManagementDeliveryTasks',
	setup() {
		const router = useRouter();
		const route = useRoute();
		const canRead = usePermission('delivery:read');
		const canOrderRead = usePermission('orders:read');
		const canPayments = usePermission('finance:payment:read');
		const canRefunds = usePermission('finance:refund:read');
		const canStart = usePermission('delivery:start');
		const canComplete = usePermission('delivery:complete');
		const table = ref<BaseTableInstance>();
		const filters = searchSchema(route.query);
		const pagination = {
			currentPage: positivePage(route.query.page, 1),
			pageSize: positivePage(route.query.pageSize, 20, 50)
		};
		const orderRef = ref<TableEditorInstance>();
		const orderId = ref('');
		const order = shallowRef<OrderDetail | null>(null);
		const orderLoading = ref(false);
		let orderRevision = 0;
		async function loadOrder() {
			const revision = ++orderRevision;
			const target = orderId.value;
			if (!target || !canOrderRead.value) {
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
			orderId,
			() => {
				orderRevision++;
				order.value = null;
				orderLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(canOrderRead, loadOrder);
		onBeforeUnmount(() => {
			orderRevision++;
		});
		function openFromRoute() {
			const id = queryText(route.query.id);
			if (id) orderRef.value?.openView({ id });
		}
		watch(() => route.query.id, openFromRoute);
		onMounted(openFromRoute);
		const selected = ref<DeliveryRow | null>(null);
		const allowed = (action: DeliveryAction, actions: FulfilmentAction[]) =>
			actions.includes(action) && (action === 'start_delivery' ? canStart.value : canComplete.value);
		const action = ref<DeliveryAction | null>(null);
		const editorRef = ref<TableEditorInstance>();
		const commandTarget = ref<Pick<DeliveryRow, 'orderId' | 'orderNo' | 'allowedActions'> | null>(null);
		const saving = ref(false);
		const reading = ref(false);
		const failed = ref(false);
		const blocked = new Set<string>();
		const form = reactive({ courierName: '', courierPhone: '' });
		const { markSaved } = useDirtyForm(() => (action.value ? form : null), saving);
		const writable = computed(
			() => !!action.value && canRead.value && !!selected.value && allowed(action.value, selected.value.allowedActions)
		);
		async function reload() {
			try {
				if (!selected.value || !canRead.value) return false;
				const result = await listDeliveries({ orderNo: selected.value.orderNo, page: '1', pageSize: '50' });
				selected.value = result.list.find((row) => row.orderId === selected.value?.orderId) || null;
				const refreshed = (await table.value?.refresh()) ?? false;
				return !!selected.value && refreshed;
			} catch {
				selected.value = null;
				return false;
			}
		}
		function act(row: DeliveryRow, next: DeliveryAction) {
			selected.value = row;
			if (saving.value || !canRead.value || !allowed(next, row.allowedActions)) return;
			commandTarget.value = { orderId: row.orderId, orderNo: row.orderNo, allowedActions: row.allowedActions };
			action.value = next;
			failed.value = blocked.has(row.orderId);
			markSaved();
			editorRef.value?.openEdit(commandTarget.value);
		}
		function dismiss() {
			if (saving.value || reading.value) return;
			action.value = null;
			markSaved();
		}
		async function submit() {
			if (saving.value || failed.value || !action.value || !commandTarget.value || !writable.value) return;
			const currentAction = action.value;
			const object = commandTarget.value;
			const courierName = form.courierName.trim();
			const courierPhone = form.courierPhone.trim();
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
			saving.value = true;
			try {
				if (currentAction === 'start_delivery') await startDelivery({ orderId: object.orderId, courierName, courierPhone });
				else await completeDelivery({ orderId: object.orderId });
			} catch (cause) {
				blocked.add(object.orderId);
				failed.value = true;
				saving.value = false;
				return;
			}
			// Acknowledged commands end before the independent read; a failed GET cannot restore the write.
			editorRef.value?.close();
			action.value = null;
			markSaved();
			ElMessage.success(currentAction === 'start_delivery' ? '配送已开始' : '订单已确认送达');
			try {
				if (!(await table.value?.refresh())) blocked.add(object.orderId);
				else blocked.delete(object.orderId);
			} catch (cause) {
				blocked.add(object.orderId);
			} finally {
				saving.value = false;
			}
		}
		async function read() {
			if (reading.value || saving.value) return;
			reading.value = true;
			try {
				const read = await reload();
				if (read !== false && commandTarget.value) blocked.delete(commandTarget.value.orderId);

				if (read !== false) ElMessage.success('已刷新当前记录');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				reading.value = false;
			}
		}
		const editActions = computed<TActionOption[]>(() => [
			{
				text: '关闭操作',
				buttonProps: { disabled: saving.value || reading.value },
				handle: (editor) => editor.onClose()
			},
			...(failed.value
				? [{ text: '读取当前配送任务', buttonProps: { type: 'primary' as const, loading: reading.value }, handle: read }]
				: action.value && writable.value
					? [
							{
								text: confirmNames[action.value],
								buttonProps: { type: 'primary' as const, loading: saving.value },
								handle: submit
							}
						]
					: [])
		]);
		return () => (
			<section class="management-page">
				<BaseTable
					ref={table}
					rowKey="id"
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={() =>
						tableConfig({
							canRead: canRead.value,
							route,
							router,
							...pagination,
							canOrderRead: canOrderRead.value,
							saving: saving.value,
							allowed,
							act,
							openOrder: (row) => {
								orderRef.value?.openView({ id: row.orderId });
							}
						})
					}
					tableTitle="配送任务列表"
					tableActions={[]}
					searchSchema={filters}
				/>
				<TableEditor
					ref={editorRef}
					drawerWidth="min(560px, 94vw)"
					drawerProps={{
						title: action.value ? actionNames[action.value] : '',
						closeDisabled: saving.value || reading.value
					}}
					editSchema={editSchema(action.value, saving.value || failed.value || !writable.value)}
					editModel={form}
					onUpdate:editModel={(value) => Object.assign(form, value)}
					editActions={editActions.value}
					onClose={() => dismiss()}
					v-slots={{
						editorBefore: () => (
							<>
								<p>
									订单：<strong>{commandTarget.value?.orderNo}</strong>
								</p>
								{action.value === 'complete_delivery' && (
									<ElAlert title="请核实本订单商品已全部送达。确认后订单完成。" type="warning" closable={false} />
								)}
							</>
						),
						editAfter: () => failed.value && <p class="management-muted">输入已保留。请先重新查看订单并核对结果，再进行操作。</p>
					}}
				/>
				<TableEditor
					ref={orderRef}
					detailSchema={orderDetailSchema({
						canRead: canOrderRead.value,
						canPayments: canPayments.value,
						canRefunds: canRefunds.value,
						loading: orderLoading.value
					})}
					editModel={order.value ?? {}}
					drawerWidth="min(1120px, 94vw)"
					drawerProps={{ title: '订单详情' }}
					beforeOpen={({ row }) => {
						orderId.value = row.id;
						return loadOrder();
					}}
					onClosed={() => {
						orderId.value = '';
					}}
					detailActions={[
						{
							text: '关闭详情',
							handle: (editor) => editor.onClose()
						}
					]}
				/>
			</section>
		);
	}
});
