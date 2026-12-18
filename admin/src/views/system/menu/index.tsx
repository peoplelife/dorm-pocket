import { BaseTable } from '@/components/base';
import { tableSchema } from './table-schema';
import { searchSchema } from './search-schema';
import { editschema } from './edit-schema';
import { patchV1MenusById, postV1Menus } from '@/api';
import { ElMessage } from 'element-plus';
import { useAuthStore } from '@/stores/modules/auth';
import { buildRouteMenuTree } from '@/utils/menu';
import { usePermission } from '@/hooks/usePermission';
export default defineComponent({
	setup() {
		const canCreate = usePermission('system:menu:create');
		const canUpdate = usePermission('system:menu:update');
		const authStore = useAuthStore();

		const onEdit = async (exposes, setSubmitLoading) => {
			if (!canUpdate.value) return;
			try {
				const model = exposes.editViewRef.value.getModel();
				setSubmitLoading(true);
				await patchV1MenusById({ ...model, id: String(model.id) });
				setSubmitLoading(false);
				ElMessage.success('编辑成功');
				exposes.drawerVisible.value = false;
				exposes.onReset();
			} catch (error) {
				setSubmitLoading(false);
			}
		};

		const onAdd = async (exposes, setSubmitLoading) => {
			if (!canCreate.value) return;
			try {
				const model = exposes.editViewRef.value.getModel();
				setSubmitLoading(true);
				await postV1Menus(model);
				setSubmitLoading(false);
				ElMessage.success('新增成功');
				exposes.drawerVisible.value = false;
				exposes.onReset();
			} catch (error) {
				setSubmitLoading(false);
			}
		};

		const normalizer = (nodeList) => {
			const normalizerList = nodeList.map((item) => {
				return {
					value: item.menuId,
					label: item.name,
					children: item.children && item.children.length > 0 ? normalizer(item.children) : []
				};
			});
			return normalizerList;
		};

		const menuList = computed(() => [
			{
				value: '-1',
				label: '顶级菜单',
				children: normalizer(buildRouteMenuTree(authStore.allMenuList))
			}
		]);
		return () => (
			<>
				<div>
					<BaseTable
						rowKey="id"
						tableConfig={(exposes) => tableSchema(exposes, () => canUpdate.value)}
						canAdd={canCreate.value}
						canEdit={canUpdate.value}
						searchSchema={searchSchema()}
						editViewSchema={editschema(menuList.value)}
						onEdit={onEdit}
						onAdd={onAdd}
					/>
				</div>
			</>
		);
	}
});
