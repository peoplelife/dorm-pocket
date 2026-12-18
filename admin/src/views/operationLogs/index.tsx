import { defineComponent, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';
import { BaseTable } from '@/components/base';
import type { BaseTableInstance } from '@/components/base/BaseTable';
import { getV1AdminOperationLogsById as getOperationLog } from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { detailSchema } from './detail-schema';
import { searchSchema } from './search-schema';
import { tableConfig } from './table-schema';
import { createLatestRequest } from '@/utils/request';

export default defineComponent({
	name: 'ManagementOperationLogs',
	setup() {
		const route = useRoute();
		const allowed = usePermission('system:operation-log:read');
		const tableRef = ref<BaseTableInstance>();
		const id = ref('');
		const recordData = shallowRef<Awaited<ReturnType<typeof getOperationLog>> | null>(null);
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
				const result = await getOperationLog({ id: target });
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
		function openFromRoute() {
			if (route.query.id) tableRef.value?.openView({ id: String(route.query.id) });
		}
		watch(() => route.query.id, openFromRoute);
		onMounted(openFromRoute);
		return () => (
			<section class="management-page">
				<BaseTable
					ref={tableRef}
					canAdd={false}
					canEdit={false}
					drawerWidth="min(760px, 90vw)"
					drawerProps={{ title: '操作详情' }}
					detailSchema={detailSchema({ allowed: allowed.value, loading: recordLoading.value })}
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
					tableTitle="操作日志"
					tableActions={[]}
					tableConfig={() => tableConfig((id) => tableRef.value?.openView({ id }), allowed.value)}
					searchSchema={searchSchema}
				/>
			</section>
		);
	}
});
