import { defineComponent, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BaseTable, TableEditor } from '@/components/base';
import type { BaseTableInstance, TableEditorInstance } from '@/components/base/BaseTable';
import {
	getV1AdminCustomersById as getCustomer,
	getV1AdminGroupsById as getGroup,
	getV1AdminOrdersById as getOrder,
	putV1AdminCustomersByIdStatus as setCustomerStatus
} from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { detailSchema as orderDetailSchema } from '@/views/fulfilment/orders/detail-schema';
import { detailSchema as groupDetailSchema } from '@/views/groups/detail-schema';
import { detailSchema } from './detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import type { IGetV1AdminCustomersRes } from '@/api';

import { createLatestRequest } from '@/utils/request';

type CustomerSummary = IGetV1AdminCustomersRes['list'][number];

export default defineComponent({
	name: 'ManagementCustomers',
	setup() {
		const route = useRoute();
		const allowed = usePermission('customer:read');
		const canChange = usePermission('customer:status');
		const canOrder = usePermission('orders:read');
		const canGroup = usePermission('group:read');
		const canInvite = usePermission('group:invite:read');
		const canPrivacy = usePermission('orders:privacy:read');
		const canPayments = usePermission('finance:payment:read');
		const canRefunds = usePermission('finance:refund:read');
		const tableRef = ref<BaseTableInstance>();
		const id = ref('');
		const recordData = shallowRef<Awaited<ReturnType<typeof getCustomer>> | null>(null);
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
				const result = await getCustomer({ id: target });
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
		const saving = ref(false);
		const orderRef = ref<TableEditorInstance>();
		const groupRef = ref<TableEditorInstance>();
		const orderId = ref('');
		const groupId = ref('');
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
		const groupData = shallowRef<Awaited<ReturnType<typeof getGroup>> | null>(null);
		const groupLoading = ref(false);
		const groupLatest = createLatestRequest();
		async function loadGroup() {
			const revision = groupLatest.begin();
			const target = groupId.value;
			if (!target || !canGroup.value) {
				groupData.value = null;
				groupLoading.value = false;
				return false;
			}
			groupLoading.value = true;
			try {
				const result = await getGroup({ id: target });
				if (!groupLatest.isCurrent(revision)) return false;
				groupData.value = result;
				return true;
			} catch {
				if (groupLatest.isCurrent(revision)) groupData.value = null;
				return false;
			} finally {
				if (groupLatest.isCurrent(revision)) groupLoading.value = false;
			}
		}
		watch(
			groupId,
			() => {
				groupLatest.invalidate();
				groupData.value = null;
				groupLoading.value = false;
			},
			{ flush: 'sync' }
		);
		watch(canGroup, loadGroup);
		onBeforeUnmount(() => groupLatest.invalidate());
		async function changeStatus(customer: CustomerSummary) {
			const status = customer.status === 'active' ? 'disabled' : 'active';
			const title = status === 'disabled' ? '禁用客户' : '启用客户';
			try {
				await ElMessageBox.prompt(
					`${customer.nickname}（ID：${customer.id}）。${status === 'disabled' ? '禁用后该客户的 App 登录将失效，且无法重新登录。' : '启用后该客户需重新登录 App。'}`,
					title,
					{
						confirmButtonText: status === 'disabled' ? '确认禁用' : '确认启用',
						cancelButtonText: '取消',
						inputType: 'textarea',
						inputValue: '',
						inputPlaceholder: '填写处理原因（必填）',
						inputValidator: (value) =>
							!value.trim() ? '请填写处理原因' : value.trim().length > 240 ? '处理原因最多240字' : true,
						closeOnClickModal: false,
						closeOnPressEscape: false,
						beforeClose: async (action, instance, done) => {
							if (saving.value) return;
							if (action !== 'confirm') {
								done();
								return;
							}
							if (!allowed.value || !canChange.value) return;
							saving.value = true;
							instance.confirmButtonLoading = true;
							try {
								await setCustomerStatus({
									id: customer.id,
									status,
									reason: instance.inputValue.trim(),
									expectedUpdatedAt: customer.updatedAt
								});
								done();
								ElMessage.success('客户状态已保存');
								await tableRef.value?.refresh();
							} catch {
								// 请求层统一提示错误，保留弹窗中的处理原因。
							} finally {
								saving.value = false;
								instance.confirmButtonLoading = false;
							}
						}
					}
				);
			} catch {
				// 取消或关闭确认框不提交状态变更。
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
					drawerWidth="min(1040px, 94vw)"
					drawerProps={{ title: '客户详情' }}
					detailSchema={detailSchema({
						allowed: allowed.value,
						loading: recordLoading.value,
						canOrder: canOrder.value,
						canGroup: canGroup.value,
						openOrder: (value) => orderRef.value?.openView({ id: value }),
						openGroup: (value) => groupRef.value?.openView({ id: value })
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
					tableTitle="客户列表"
					tableActions={[]}
					tableConfig={() =>
						tableConfig({
							open,
							allowed: allowed.value,
							canChange: () => canChange.value && allowed.value,
							busy: () => saving.value,
							changeStatus
						})
					}
					searchSchema={searchSchema}
				/>
				<TableEditor
					ref={orderRef}
					drawerWidth="min(1120px, 94vw)"
					drawerProps={{ title: '订单详情' }}
					detailSchema={orderDetailSchema({
						canRead: canOrder.value,
						canPayments: canPayments.value,
						canRefunds: canRefunds.value,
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
					detailActions={[
						{
							text: '关闭详情',
							handle: (editor) => editor.onClose()
						}
					]}
				/>
				<TableEditor
					ref={groupRef}
					canAdd={false}
					canEdit={false}
					drawerWidth="min(1040px, 94vw)"
					drawerProps={{ title: '拼单详情' }}
					detailSchema={groupDetailSchema({
						allowed: canGroup.value,
						canInvite: canInvite.value,
						canPrivacy: canPrivacy.value,
						canOrder: canOrder.value,
						loading: groupLoading.value,
						onOrder: (value) => orderRef.value?.openView({ id: value })
					})}
					editModel={groupData.value ?? {}}
					beforeOpen={async ({ row }) => {
						groupId.value = row.id;
						return await loadGroup();
					}}
					onClosed={() => {
						groupId.value = '';
					}}
				/>
			</section>
		);
	}
});
