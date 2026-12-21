import { defineComponent, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import { BaseTable, TableEditor } from '@/components/base';
import type { BaseTableInstance, TableEditorInstance } from '@/components/base/BaseTable';
import {
	getV1AdminOrdersById as getOrder,
	getV1AdminPaymentsById as getPayment,
	getV1AdminRefundRequestsById as getRefund,
	postV1AdminPaymentsByIdReconcile as reconcilePayment
} from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { detailSchema as refundDetailSchema } from '@/views/refunds/detail-schema';
import { detailSchema as orderDetailSchema } from '@/views/fulfilment/orders/detail-schema';
import { detailSchema } from './detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import { createLatestRequest } from '@/utils/request';

import { isUncertainWrite } from '@/utils/axios';

export default defineComponent({
	name: 'ManagementPayments',
	setup() {
		const route = useRoute();
		const allowed = usePermission('finance:payment:read');
		const canReconcile = usePermission('finance:payment:reconcile');
		const canRefund = usePermission('finance:refund:read');
		const canOrder = usePermission('orders:read');
		const tableRef = ref<BaseTableInstance>();
		const id = ref('');
		const recordData = shallowRef<Awaited<ReturnType<typeof getPayment>> | null>(null);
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
				const result = await getPayment({ id: target });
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
		const reconcileId = ref('');
		const reconcileData = shallowRef<Awaited<ReturnType<typeof getPayment>> | null>(null);
		const reconcileLoading = ref(false);
		const reconcileBusy = ref(false);
		const reconcileUncertain = ref(false);
		const reconcileLatest = createLatestRequest();
		async function loadReconcile() {
			const revision = reconcileLatest.begin();
			const target = reconcileId.value;
			if (!target || !allowed.value) {
				reconcileData.value = null;
				reconcileLoading.value = false;
				return false;
			}
			reconcileLoading.value = true;
			try {
				const result = await getPayment({ id: target });
				if (!reconcileLatest.isCurrent(revision)) return false;
				reconcileData.value = result;
				reconcileUncertain.value = false;
				return true;
			} catch {
				if (reconcileLatest.isCurrent(revision)) reconcileData.value = null;
				return false;
			} finally {
				if (reconcileLatest.isCurrent(revision)) reconcileLoading.value = false;
			}
		}
		watch(
			reconcileId,
			() => {
				reconcileLatest.invalidate();
				reconcileData.value = null;
				reconcileUncertain.value = false;
				reconcileLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(allowed, loadReconcile);
		onBeforeUnmount(() => reconcileLatest.invalidate());
		const refundRef = ref<TableEditorInstance>();
		const refundId = ref('');
		const refundData = shallowRef<Awaited<ReturnType<typeof getRefund>> | null>(null);
		const refundLoading = ref(false);
		const refundLatest = createLatestRequest();
		async function loadRefund() {
			const revision = refundLatest.begin();
			const target = refundId.value;
			if (!target || !canRefund.value) {
				refundData.value = null;
				refundLoading.value = false;
				return false;
			}
			refundLoading.value = true;
			try {
				const result = await getRefund({ id: target });
				if (!refundLatest.isCurrent(revision)) return false;
				refundData.value = result;
				return true;
			} catch {
				if (refundLatest.isCurrent(revision)) refundData.value = null;
				return false;
			} finally {
				if (refundLatest.isCurrent(revision)) refundLoading.value = false;
			}
		}
		watch(
			refundId,
			() => {
				refundLatest.invalidate();
				refundData.value = null;
				refundLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(canRefund, loadRefund);
		onBeforeUnmount(() => refundLatest.invalidate());
		const orderRef = ref<TableEditorInstance>();
		const orderId = ref('');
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
		const search = searchSchema({
			orderId: String(route.query.orderId || ''),
			status: String(route.query.status || '')
		});
		async function reconcile(id: string) {
			if (!allowed.value || !canReconcile.value || reconcileLoading.value || reconcileBusy.value) return;
			reconcileId.value = id;
			if (!(await loadReconcile()) || !allowed.value || !canReconcile.value) return;
			if (!reconcileData.value?.allowedActions.includes('reconcile')) {
				ElMessage.warning('支付状态已变化，请查看最新记录');
				tableRef.value?.refresh();
				return;
			}
			if (reconcileBusy.value || reconcileUncertain.value || !allowed.value) return;
			const target = reconcileId.value;
			reconcileBusy.value = true;
			try {
				await reconcilePayment({ id });
				if (target === reconcileId.value && allowed.value) {
					tableRef.value?.refresh();
					ElMessage.success('已完成本次核验查询');
					await loadReconcile();
				}
			} catch (cause) {
				if (target === reconcileId.value && allowed.value) reconcileUncertain.value = isUncertainWrite(cause);
			} finally {
				reconcileBusy.value = false;
			}
		}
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
					drawerWidth="min(900px, 94vw)"
					drawerProps={{ title: '支付明细', ...{ class: 'record-drawer' } }}
					detailSchema={detailSchema({
						allowed: allowed.value,
						loading: recordLoading.value,
						canRefund: canRefund.value,
						openRefund: (value) => refundRef.value?.openView({ id: value })
					})}
					editModel={recordData.value ?? {}}
					beforeOpen={async ({ row }) => {
						id.value = row.id;
						return await loadRecord();
					}}
					onClosed={() => {
						id.value = '';
					}}
					rowKey="id"
					showSearch={allowed.value}
					showPagination={allowed.value}
					searchText="查询"
					tableTitle="支付记录"
					tableActions={[]}
					tableConfig={() =>
						tableConfig(open, allowed.value, {
							canReconcile: () => canReconcile.value,
							busy: () => reconcileLoading.value || reconcileBusy.value,
							onReconcile: reconcile
						})
					}
					searchSchema={search}
				/>
				<TableEditor
					ref={refundRef}
					drawerWidth="min(1040px, 94vw)"
					drawerProps={{ title: '退款详情' }}
					detailSchema={refundDetailSchema({
						allowed: canRefund.value,
						canOrder: canOrder.value,
						loading: refundLoading.value,
						onOrder: (value) => orderRef.value?.openView({ id: value })
					})}
					editModel={refundData.value ?? {}}
					beforeOpen={async ({ row }) => {
						refundId.value = row.id;
						return await loadRefund();
					}}
					onClosed={() => {
						refundId.value = '';
					}}
				/>
				<TableEditor
					ref={orderRef}
					drawerWidth="min(1120px, 94vw)"
					drawerProps={{ title: '订单详情' }}
					detailSchema={orderDetailSchema({
						canRead: canOrder.value,
						canPayments: allowed.value,
						canRefunds: canRefund.value,
						loading: orderLoading.value
					})}
					editModel={orderData.value ?? {}}
					beforeOpen={async ({ row }) => {
						orderId.value = row.id;
						return await loadOrder();
					}}
					onClosed={() => {
						orderId.value = '';
					}}
				/>
			</section>
		);
	}
});
