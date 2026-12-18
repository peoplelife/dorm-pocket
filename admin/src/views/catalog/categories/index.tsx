import { editSchema } from './edit-schema';
import { tableConfig } from './table-schema';
import { searchSchema } from './search-schema';
import { computed, defineComponent, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BaseTable } from '@/components/base';
import type { BaseTableInstance, TActionOption } from '@/components/base/BaseTable';
import { postV1AdminCategories as createCategory, patchV1AdminCategoriesById as updateCategory } from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import type { IGetV1AdminCategoriesRes, IPostV1AdminCategoriesReq as CategoryWrite } from '@/api';

type Category = IGetV1AdminCategoriesRes['list'][number];

export default defineComponent({
	name: 'ManagementCategories',
	setup() {
		const canRead = usePermission('catalog:category:read');
		const canCreate = usePermission('catalog:category:create');
		const canUpdate = usePermission('catalog:category:update');
		const canUpload = usePermission('system:file:manage');
		const table = ref<BaseTableInstance>();
		const open = ref(false);
		const editing = ref<Category | null>(null);
		const saving = ref(false);
		const uploading = ref(false);
		const busy = computed(() => saving.value || uploading.value);
		const model = reactive<CategoryWrite>({ name: '', iconUrl: null, sortOrder: 0, enabled: true });
		const { dirty, markSaved } = useDirtyForm(() => (open.value ? model : null), busy);
		const writable = computed(() => (editing.value ? canUpdate.value : canCreate.value));
		const formSchema = computed(() =>
			editSchema({
				canUpload: canUpload.value,
				saving: saving.value,
				writable: writable.value,
				onUploading: (value) => (uploading.value = value)
			})
		);
		const editorActions = computed<TActionOption[]>(() => [
			{ text: '取消', handle: (exposes) => exposes.onClose(), buttonProps: { disabled: busy.value } },
			{
				text: '保存',
				handle: (exposes) => exposes.onSubmit(),
				buttonProps: { type: 'primary', loading: saving.value, disabled: !writable.value || uploading.value }
			}
		]);
		function onOpen({ row }: { row?: Category }) {
			editing.value = row || null;
			Object.assign(model, {
				name: row?.name || '',
				iconUrl: row?.iconUrl || null,
				sortOrder: row?.sortOrder || 0,
				enabled: row?.enabled ?? true
			});
			open.value = true;
			markSaved();
		}
		async function close(): Promise<boolean> {
			if (busy.value) return false;
			if (dirty.value) {
				try {
					await ElMessageBox.confirm('有尚未保存的分类修改，确认放弃？', '未保存的修改', {
						confirmButtonText: '放弃修改',
						cancelButtonText: '继续编辑'
					});
				} catch {
					return false;
				}
			}
			open.value = false;
			markSaved();
			return true;
		}
		async function save(exposes) {
			if (busy.value || !writable.value) return;
			if (!model.name.trim()) {
				ElMessage.error('请填写分类名称');
				return;
			}
			saving.value = true;
			try {
				const body = { ...model, name: model.name.trim(), iconUrl: model.iconUrl || null };
				if (editing.value) await updateCategory({ ...body, id: editing.value.id, expectedUpdatedAt: editing.value.updatedAt });
				else await createCategory(body);
				exposes.drawerVisible.value = false;
				open.value = false;
				markSaved();
				ElMessage.success('分类已保存');
				await table.value?.refresh();
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				saving.value = false;
			}
		}
		return () => (
			<section class="management-page">
				<BaseTable
					ref={table}
					rowKey="id"
					tableTitle="分类列表"
					tableActions={
						canCreate.value
							? [{ text: '新增分类', handle: (exposes) => exposes.openAdd(), buttonProps: { type: 'primary' } }]
							: []
					}
					canAdd={canCreate.value}
					canEdit={canUpdate.value}
					addSchema={formSchema.value}
					editSchema={formSchema.value}
					editModel={model}
					onUpdate:editModel={(value) => Object.assign(model, value)}
					drawerWidth="min(560px, 94vw)"
					drawerProps={{
						title: editing.value ? '编辑分类' : '新增分类',
						closeDisabled: busy.value,
						closeOnClickModal: false
					}}
					beforeClose={close}
					addActions={editorActions.value}
					editActions={editorActions.value}
					onOpen={onOpen}
					onClosed={() => {
						open.value = false;
						markSaved();
					}}
					onAdd={save}
					onEdit={save}
					searchSchema={searchSchema}
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={(exposes) => tableConfig({ readable: canRead.value, writable: canUpdate.value, onEdit: exposes.openEdit })}
				/>
			</section>
		);
	}
});
