import { defineComponent, onBeforeUnmount, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import { BaseTable, TableEditor } from '@/components/base';
import type { BaseTableInstance, TableEditorInstance } from '@/components/base/BaseTable';
import { usePermission } from '@/hooks/usePermission';

import {
	getV1AdminOrdersById as getOrder,
	getV1AdminRefundRequestsById as getRefund,
	postV1AdminRefundRequestsByIdReview as reviewRefund,
	postV1AdminRefundRequestsByIdExecute as executeRefund
} from '@/api';
import { detailSchema } from './detail-schema';
import { commandActions, commandDescription, commandSchema, commandTitle, type RefundCommand } from './edit-schema';
import { detailSchema as orderDetailSchema } from '../fulfilment/orders/detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import { createLatestRequest } from '@/utils/request';

import { isUncertainWrite } from '@/utils/axios';

export default defineComponent({
	name: 'ManagementRefunds',
	setup() {
		const route = useRoute();
		const allowed = usePermission('finance:refund:read');
		const canReview = usePermission('finance:refund:review');
		const canExecute = usePermission('finance:refund:execute');
		const canOrder = usePermission('orders:read');
		const canPayments = usePermission('finance:payment:read');
		const tableRef = ref<BaseTableInstance>();
		const search = searchSchema({
			orderId: String(route.query.orderId || ''),
			status: String(route.query.status || '')
		});
		const id = ref('');
		const recordData = shallowRef<Awaited<ReturnType<typeof getRefund>> | null>(null);
		const recordLoading = ref(false);
		const recordLatest = createLatestRequest();
		async function loadRecord() {
			const revision = recordLatest.begin();
			const target = id.value;
			if (!target || !allowed.value) {
				recordData.value = null;
				recordLoading.value = false;
				return false;
			}
			recordLoading.value = true;
			try {
				const result = await getRefund({ id: target });
				if (!recordLatest.isCurrent(revision)) return false;
				recordData.value = result;
				return true;
			} catch {
				if (recordLatest.isCurrent(revision)) recordData.value = null;
				return false;
			} finally {
				if (recordLatest.isCurrent(revision)) recordLoading.value = false;
			}
		}
		watch(
			id,
			() => {
				recordLatest.invalidate();
				recordData.value = null;
				recordLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(allowed, loadRecord);
		onBeforeUnmount(() => recordLatest.invalidate());
		const commandId = ref('');
		const commandData = shallowRef<Awaited<ReturnType<typeof getRefund>> | null>(null);
		const commandLoading = ref(false);
		const commandBusy = ref(false);
		const commandUncertain = ref(false);
		const commandLatest = createLatestRequest();
		async function loadCommand() {
			const revision = commandLatest.begin();
			const target = commandId.value;
			if (!target || !allowed.value) {
				commandData.value = null;
				commandLoading.value = false;
				return false;
			}
			commandLoading.value = true;
			try {
				const result = await getRefund({ id: target });
				if (!commandLatest.isCurrent(revision)) return false;
				commandData.value = result;
				commandUncertain.value = false;
				return true;
			} catch {
				if (commandLatest.isCurrent(revision)) commandData.value = null;
				return false;
			} finally {
				if (commandLatest.isCurrent(revision)) commandLoading.value = false;
			}
		}
		watch(
			commandId,
			() => {
				commandLatest.invalidate();
				commandData.value = null;
				commandUncertain.value = false;
				commandLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(allowed, loadCommand);
		onBeforeUnmount(() => commandLatest.invalidate());
		const commandRef = ref<TableEditorInstance>();
		const command = ref<RefundCommand | ''>('');
		const model = reactive({ note: '', stop: false });
		watch([canReview, canExecute], () => commandRef.value?.close());
		async function submit() {
			const action = command.value;
			if (!action || (action === 'execute' ? !canExecute.value : !canReview.value)) return;
			if (!commandData.value?.allowedActions.includes(action)) return;
			if (action === 'reject' && !model.note.trim()) return;
			if (commandBusy.value || commandUncertain.value || !allowed.value) return;
			const target = commandId.value;
			commandBusy.value = true;
			try {
				if (action === 'execute') {
					await executeRefund({ id: commandId.value });
				} else {
					await reviewRefund({
						id: commandId.value,
						decision: action,
						note: model.note.trim() || null,
						stopFulfilment: action === 'approve' && model.stop
					});
				}
				if (target === commandId.value && allowed.value) {
					commandRef.value?.close();
					tableRef.value?.refresh();
					ElMessage.success(action === 'execute' ? '已查询原退款处理结果' : '审核结果已保存');
					await loadCommand();
				}
			} catch (cause) {
				if (target === commandId.value && allowed.value) commandUncertain.value = isUncertainWrite(cause);
			} finally {
				commandBusy.value = false;
			}
		}
		const orderId = ref('');
		const orderRef = ref<TableEditorInstance>();
		const orderData = shallowRef<Awaited<ReturnType<typeof getOrder>> | null>(null);
		const orderLoading = ref(false);
		const orderLatest = createLatestRequest();
		async function loadOrder() {
			const revision = orderLatest.begin();
			const target = orderId.value;
			if (!target || !canOrder.value) {
				orderData.value = null;
				orderLoading.value = false;
				return false;
			}
			orderLoading.value = true;
			try {
				const result = await getOrder({ id: target });
				if (!orderLatest.isCurrent(revision)) return false;
				orderData.value = result;
				return true;
			} catch {
				if (orderLatest.isCurrent(revision)) orderData.value = null;
				return false;
			} finally {
				if (orderLatest.isCurrent(revision)) orderLoading.value = false;
			}
		}
		watch(
			orderId,
			() => {
				orderLatest.invalidate();
				orderData.value = null;
				orderLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(canOrder, loadOrder);
		onBeforeUnmount(() => orderLatest.invalidate());
		const open = (id: string) => tableRef.value?.openView({ id });
		onMounted(() => {
			if (route.query.id) open(String(route.query.id));
		});
		watch(
			() => route.query.id,
			(value) => {
				if (value) open(String(value));
			}
		);
		return () => (
			<section class="management-page">
				<BaseTable
					ref={tableRef}
					detailSchema={detailSchema({
						allowed: allowed.value,
						canOrder: canOrder.value,
						loading: recordLoading.value,
						onOrder: (id) => orderRef.value?.openView({ id })
					})}
					editModel={recordData.value ?? {}}
					drawerWidth="min(1040px, 94vw)"
					drawerProps={{ title: '退款详情' }}
					beforeOpen={({ row }) => {
						id.value = row.id;
						return loadRecord();
					}}
					onClosed={() => {
						id.value = '';
					}}
					rowKey="id"
					showSearch={allowed.value}
					showPagination={allowed.value}
					searchText="查询"
					tableTitle="退款申请"
					tableActions={[]}
					tableConfig={() =>
						tableConfig(open, allowed.value, {
							canReview: () => canReview.value,
							canExecute: () => canExecute.value,
							busy: () => commandLoading.value || commandBusy.value,
							onCommand: (id, action) => commandRef.value?.openEdit({ id, action })
						})
					}
					searchSchema={search}
				/>
				<TableEditor
					ref={commandRef}
					drawerWidth="min(520px, 92vw)"
					drawerProps={{ title: commandTitle(command.value), closeOnClickModal: false, closeDisabled: commandBusy.value }}
					beforeOpen={async ({ row }) => {
						if (commandBusy.value || !allowed.value || (row.action === 'execute' ? !canExecute.value : !canReview.value))
							return false;
						commandId.value = row.id;
						if (!(await loadCommand())) return false;
						if (!commandData.value?.allowedActions.includes(row.action)) {
							ElMessage.warning('退款状态已变化，请查看最新记录');
							tableRef.value?.refresh();
							return false;
						}
						if (!allowed.value || (row.action === 'execute' ? !canExecute.value : !canReview.value)) return false;
						command.value = row.action;
						model.note = '';
						model.stop = false;
					}}
					editSchema={commandSchema(command.value, commandData.value?.delivery, commandBusy.value)}
					editModel={model}
					onUpdate:editModel={(value) => Object.assign(model, value)}
					editActions={commandActions({
						command: command.value,
						model,
						busy: commandBusy.value,
						uncertain: commandUncertain.value,
						onSubmit: submit
					})}
					onClosed={() => {
						command.value = '';
						commandId.value = '';
					}}
					v-slots={{ editAfter: () => <p>{commandDescription(command.value)}</p> }}
				/>
				<TableEditor
					ref={orderRef}
					detailSchema={orderDetailSchema({
						canRead: canOrder.value,
						canPayments: canPayments.value,
						canRefunds: allowed.value,
						loading: orderLoading.value
					})}
					editModel={orderData.value ?? {}}
					drawerWidth="min(1120px, 94vw)"
					drawerProps={{ title: '订单详情' }}
					beforeOpen={({ row }) => {
						orderId.value = row.id;
						return loadOrder();
					}}
					onClosed={() => {
						orderId.value = '';
					}}
				/>
			</section>
		);
	}
});
