import { computed, defineComponent, ref, watch } from 'vue';
import { BaseTable } from '@/components/base';
import { tableConfig } from './table-schema';
import { searchSchema } from './search-schema';
import { editSchema } from './edit-schema';
import { getV1Roles, getV1UsersExport, patchV1UsersById, postV1Users, type IGetV1RolesRes } from '@/api';
import { ElMessage } from 'element-plus';
import { usePermission } from '@/hooks/usePermission';

export default defineComponent({
	setup() {
		const canCreate = usePermission('system:user:create');
		const canUpdate = usePermission('system:user:update');
		const canExport = usePermission('system:user:export');
		const canReadRoles = usePermission('system:role:list');
		const canLoadRoles = computed(() => canReadRoles.value && (canCreate.value || canUpdate.value));
		type RoleItem = IGetV1RolesRes['list'][number];
		const roleList = ref<RoleItem[]>([]);

		const onAdd = async (exposes, setSubmitLoading) => {
			if (!canCreate.value) return;
			const model = exposes.editViewRef.value.getModel();
			setSubmitLoading(true);
			try {
				await postV1Users(model);
				ElMessage.success('新增成功');
				exposes.drawerVisible.value = false;
				exposes.onReset();
			} catch {
				// The API already reports the failure; keep the draft and never replay the write.
			} finally {
				setSubmitLoading(false);
			}
		};

		const onEdit = async (exposes, setSubmitLoading) => {
			if (!canUpdate.value) return;
			const model = exposes.editViewRef.value.getModel();
			setSubmitLoading(true);
			try {
				await patchV1UsersById({ ...model, id: String(model.id) });
				ElMessage.success('编辑成功');
				exposes.drawerVisible.value = false;
				exposes.onReset();
			} catch {
				// Preserve the open draft while authorization recovery updates the controls.
			} finally {
				setSubmitLoading(false);
			}
		};

		const getRoleList = async () => {
			roleList.value = [];
			if (!canLoadRoles.value) return;
			try {
				const { list } = await getV1Roles({ page: '1', pageSize: '100' });
				if (canLoadRoles.value) roleList.value = list;
			} catch {
				// Missing role-list access must not remove the current user's stored role codes.
			}
		};

		const normalizer = () => {
			return roleList.value.map((item) => {
				return {
					label: item.name,
					value: item.code
				};
			});
		};

		const roleOptions = computed(() => normalizer());

		watch(canLoadRoles, getRoleList, { immediate: true });

		return () => (
			<>
				<div class="user-mannagement">
					<BaseTable
						tableConfig={(exposes) => tableConfig(exposes, () => canUpdate.value)}
						searchSchema={searchSchema()}
						editViewSchema={editSchema(roleOptions.value)}
						tableActions={['add', 'export']}
						canAdd={canCreate.value}
						canEdit={canUpdate.value}
						canExport={canExport.value}
						rowKey="id"
						onAdd={onAdd}
						onEdit={onEdit}
						exportConfig={{
							api: getV1UsersExport
						}}
					/>
				</div>
			</>
		);
	}
});
