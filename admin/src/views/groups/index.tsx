import { defineComponent, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';
import { BaseTable, TableEditor } from '@/components/base';
import type { BaseTableInstance, TableEditorInstance } from '@/components/base/BaseTable';
import { usePermission } from '@/hooks/usePermission';

import { getV1AdminGroupsById as getGroup, getV1AdminOrdersById as getOrder } from '@/api';
import { detailSchema } from './detail-schema';
import { detailSchema as orderDetailSchema } from '../fulfilment/orders/detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import { createLatestRequest } from '@/utils/request';

export default defineComponent({
	name: 'ManagementGroups',
	setup() {
		const route = useRoute();
		const allowed = usePermission('group:read');
		const canInvite = usePermission('group:invite:read');
		const canPrivacy = usePermission('orders:privacy:read');
		const canOrder = usePermission('orders:read');
		const canPayments = usePermission('finance:payment:read');
		const canRefunds = usePermission('finance:refund:read');
		const tableRef = ref<BaseTableInstance>();
		const id = ref('');
		const recordData = shallowRef<Awaited<ReturnType<typeof getGroup>> | null>(null);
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
				const result = await getGroup({ id: target });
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
		function openFromRoute() {
			if (route.query.id) tableRef.value?.openView({ id: String(route.query.id) });
		}
		watch(() => route.query.id, openFromRoute);
		onMounted(openFromRoute);
		return () => (
			<section class="management-page">
				<BaseTable
					ref={tableRef}
					detailSchema={detailSchema({
						allowed: allowed.value,
						canInvite: canInvite.value,
						canPrivacy: canPrivacy.value,
						canOrder: canOrder.value,
						loading: recordLoading.value,
						onOrder: (id) => orderRef.value?.openView({ id })
					})}
					editModel={recordData.value ?? {}}
					canAdd={false}
					canEdit={false}
					drawerWidth="min(1040px, 94vw)"
					drawerProps={{ title: '拼单详情' }}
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
					tableTitle="拼单列表"
					tableActions={[]}
					tableConfig={() => tableConfig((id) => tableRef.value?.openView({ id }), allowed.value)}
					searchSchema={searchSchema}
				/>
				<TableEditor
					ref={orderRef}
					detailSchema={orderDetailSchema({
						canRead: canOrder.value,
						canPayments: canPayments.value,
						canRefunds: canRefunds.value,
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
