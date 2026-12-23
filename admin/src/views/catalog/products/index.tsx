import { productSchema as createProductSchema, variantSchema as createVariantSchema, type ProductForm } from './edit-schema';
import { detailModel, detailSchema as productDetailSchema } from './detail-schema';
import { searchSchema as createSearchSchema } from './search-schema';
import { tableConfig, renderVariantTable } from './table-schema';
import { computed, defineComponent, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { BaseTable } from '@/components/base';
import type { BaseTableInstance, TActionOption, TDrawerActions, TEditorOpenContext } from '@/components/base/BaseTable';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
	getV1AdminCategories as listCategories,
	postV1AdminProducts as createProduct,
	postV1AdminProductsByProductIdVariants as createVariant,
	getV1AdminProductsById as getProduct,
	putV1AdminProductsByIdStatus as setProductStatus,
	putV1AdminVariantsByIdEnabled as setVariantEnabled,
	patchV1AdminProductsById as updateProduct,
	patchV1AdminVariantsById as updateVariant
} from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import type { IGetV1AdminCategoriesRes, IGetV1AdminProductsByIdRes as ProductDetail, IGetV1AdminProductsByIdRes } from '@/api';

import { requestErrorMessage } from '@/utils/axios';

type Category = IGetV1AdminCategoriesRes['list'][number];

type Variant = IGetV1AdminProductsByIdRes['variants'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

function yuanToCents(value: string, nullable = false): number | null {
	const text = value.trim();
	if (!text && nullable) return null;
	if (!/^\d+(\.\d{1,2})?$/.test(text)) throw new Error('金额须为非负数，最多两位小数');
	const [whole, fraction = ''] = text.split('.');
	const cents = BigInt(whole) * 100n + BigInt(fraction.padEnd(2, '0'));
	if (cents > 2147483647n) throw new Error('金额超出范围（最大21474836.47元）');
	return Number(cents);
}

export default defineComponent({
	name: 'ManagementProducts',
	setup() {
		const route = useRoute();
		const router = useRouter();
		const canRead = usePermission('catalog:product:read');
		const canCreate = usePermission('catalog:product:create');
		const canUpdate = usePermission('catalog:product:update');
		const canCategory = usePermission('catalog:category:read');
		const initialSearch = {
			name: String(route.query.name || ''),
			categoryId: String(route.query.categoryId || ''),
			status: String(route.query.status || '')
		};
		const initialPage = Math.max(1, Number(route.query.page) || 1);
		const categories = ref<Category[]>([]);
		const categoryLoading = ref(false);
		let categoryRequest = 0;
		async function loadCategories(name = '') {
			if (!canCategory.value) return;
			const request = ++categoryRequest;
			categoryLoading.value = true;
			try {
				const result = await listCategories({ name: name || undefined, page: '1', pageSize: '50' });
				if (categoryRequest === request) categories.value = result.list;
			} catch {
				if (request === categoryRequest) categories.value = [];
			} finally {
				if (request === categoryRequest) categoryLoading.value = false;
			}
		}
		const searchSchema = computed(() =>
			createSearchSchema({
				initialValues: initialSearch,
				categories: categories.value,
				loading: categoryLoading.value,
				canReadCategories: canCategory.value,
				loadCategories
			})
		);
		const table = ref<BaseTableInstance>();
		const id = ref('');
		const open = ref(false);
		const isDetail = ref(false);
		const canStatus = usePermission('catalog:product:status');
		const canVariantCreate = usePermission('catalog:variant:create');
		const canVariantUpdate = usePermission('catalog:variant:update');
		const canVariantStatus = usePermission('catalog:variant:status');
		const canUpload = usePermission('system:file:manage');
		const product = ref<ProductDetail>();
		const model = reactive<ProductForm>({
			categoryId: '',
			name: '',
			coverImageUrl: null,
			description: null,
			sortOrder: 0,
			status: 'inactive'
		});
		const productCategories = ref<Category[]>([]);
		const productCategoryLoading = ref(false);
		let productCategoryRevision = 0;
		const saving = ref(false);
		const uploading = ref(false);
		const loadError = ref('');
		const openVariant = ref(false);
		const editingVariant = ref<Variant>();
		const variantSaving = ref(false);
		const variantModel = reactive({ name: '', price: '', groupPrice: '', enabled: true });
		const variantBaseline = ref('');
		const writable = computed(() => !isDetail.value && (id.value ? canUpdate.value : canCreate.value));
		const anySaving = computed(() => saving.value || variantSaving.value || uploading.value);
		const { dirty, markSaved, confirmLeave } = useDirtyForm(
			() => (open.value && !isDetail.value ? { model, variant: openVariant.value ? variantModel : null } : null),
			anySaving
		);
		async function loadProductCategories(name = '') {
			if (!canCategory.value) return;
			const revision = ++productCategoryRevision;
			productCategoryLoading.value = true;
			try {
				const result = await listCategories({ name: name || undefined, page: '1', pageSize: '50' });
				if (revision === productCategoryRevision) productCategories.value = result.list;
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				if (revision === productCategoryRevision) productCategoryLoading.value = false;
			}
		}
		function apply(data: ProductDetail, replaceModel = true) {
			product.value = data;
			if (replaceModel) {
				Object.assign(model, {
					categoryId: data.categoryId,
					name: data.name,
					coverImageUrl: data.coverImageUrl,
					description: data.description,
					sortOrder: data.sortOrder,
					status: data.status === 'active' ? 'active' : 'inactive'
				});
				markSaved();
			}
		}
		async function save(exposes) {
			if (anySaving.value || !writable.value) return;
			if (!model.name.trim() || !model.categoryId) {
				ElMessage.error('请填写商品名称并选择分类');
				return;
			}
			const editing = !!id.value;
			let productSaved = false;
			saving.value = true;
			try {
				const { status, ...fields } = model;
				const body = {
					...fields,
					name: model.name.trim(),
					coverImageUrl: model.coverImageUrl || null,
					description: model.description || null
				};
				if (id.value && product.value) {
					apply(await updateProduct({ ...body, id: id.value, expectedUpdatedAt: product.value.updatedAt }), false);
				} else {
					const created = await createProduct(body);
					id.value = created.id;
					apply(created, false);
					exposes.mode.value = 'edit';
				}
				productSaved = true;
				if (canStatus.value && (status === 'active') !== (product.value!.status === 'active')) {
					apply(await setProductStatus({ id: id.value, status, expectedUpdatedAt: product.value!.updatedAt }), false);
				}
				apply(product.value!);
				if (editing) exposes.close();
				ElMessage.success('商品资料已保存');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				saving.value = false;
				if (productSaved) table.value?.refresh();
			}
		}
		function beforeVariantOpen({ row }: TEditorOpenContext<Variant>) {
			if (dirty.value) {
				ElMessage.error('请先保存商品资料，再维护规格');
				return false;
			}
			editingVariant.value = row;
			Object.assign(variantModel, {
				name: row?.name || '',
				price: centsToYuan(row?.priceCents),
				groupPrice: centsToYuan(row?.groupPriceCents),
				enabled: row?.enabled ?? true
			});
			variantBaseline.value = JSON.stringify(variantModel);
		}
		function onVariantOpen() {
			openVariant.value = true;
			markSaved();
		}
		async function closeVariant(): Promise<boolean> {
			if (variantSaving.value) return false;
			if (JSON.stringify(variantModel) !== variantBaseline.value) {
				try {
					await ElMessageBox.confirm('有尚未保存的规格修改，确认放弃？', '未保存的修改', {
						confirmButtonText: '放弃修改',
						cancelButtonText: '继续编辑'
					});
				} catch {
					return false;
				}
			}
			openVariant.value = false;
			markSaved();
			return true;
		}
		async function saveVariant(exposes) {
			if (variantSaving.value || (editingVariant.value ? !canVariantUpdate.value : !canVariantCreate.value)) return;
			let body;
			try {
				if (!variantModel.name.trim()) throw new Error('请填写规格名称');
				const priceCents = yuanToCents(variantModel.price)!;
				const groupPriceCents = yuanToCents(variantModel.groupPrice, true);
				if (priceCents <= 0 || (groupPriceCents != null && (groupPriceCents <= 0 || groupPriceCents > priceCents)))
					throw new Error('单买价必须大于0，拼单价须大于0且不高于单买价');
				body = { name: variantModel.name.trim(), priceCents, groupPriceCents };
			} catch (cause) {
				ElMessage.error((cause as Error).message);
				return;
			}
			variantSaving.value = true;
			try {
				if (editingVariant.value)
					await updateVariant({ ...body, id: editingVariant.value.id, expectedUpdatedAt: editingVariant.value.updatedAt });
				else await createVariant({ ...body, productId: id.value, enabled: variantModel.enabled });
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
				variantSaving.value = false;
				return;
			}
			table.value?.refresh();
			// Once the write is acknowledged, this command is finished even if the read fails.
			openVariant.value = false;
			exposes.drawerVisible.value = false;
			markSaved();
			try {
				apply(await getProduct({ id: id.value }));
				ElMessage.success('规格已保存，库存须在库存模块另行调整');
			} catch (cause) {
				loadError.value = requestErrorMessage(cause);
			} finally {
				variantSaving.value = false;
			}
		}
		async function toggleVariant(row: Variant) {
			if (anySaving.value || !canVariantStatus.value) return;
			if (dirty.value) {
				ElMessage.error('请先保存资料修改');
				return;
			}
			try {
				await ElMessageBox.confirm(
					`${row.enabled ? '停用后不能新购买，历史引用保留。' : '启用后可用于新的购买。'}规格：${row.name}`,
					`确认${row.enabled ? '停用' : '启用'}规格`,
					{ confirmButtonText: '确认', cancelButtonText: '取消' }
				);
			} catch {
				return;
			}
			variantSaving.value = true;
			try {
				await setVariantEnabled({ id: row.id, enabled: !row.enabled, expectedUpdatedAt: row.updatedAt });
				apply(await getProduct({ id: id.value }));
				table.value?.refresh();
				ElMessage.success('规格状态已更新');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				variantSaving.value = false;
			}
		}
		async function beforeClose() {
			if (anySaving.value || openVariant.value) return false;
			const confirmed = await confirmLeave();
			if (confirmed) markSaved();
			return confirmed;
		}
		async function beforeOpen(context: TEditorOpenContext<{ id: string }>) {
			id.value = context.row?.id || '';
			isDetail.value = context.mode === 'detail';
			product.value = undefined;
			loadError.value = '';
			Object.assign(model, {
				categoryId: '',
				name: '',
				coverImageUrl: null,
				description: null,
				sortOrder: 0,
				status: 'inactive'
			});
			if (id.value && canRead.value) apply(await getProduct({ id: id.value }));
			if (!isDetail.value) loadProductCategories();
		}
		function onOpen() {
			open.value = true;
			markSaved();
		}
		function closed() {
			open.value = false;
			product.value = undefined;
			loadError.value = '';
			markSaved();
		}
		const canView = computed(() => (id.value ? canRead.value : canCreate.value));
		const productSchema = computed(() =>
			createProductSchema({
				busy: anySaving.value,
				writable: writable.value,
				canStatus: canStatus.value,
				categoryLoading: productCategoryLoading.value,
				canCategory: canCategory.value,
				canUpload: canUpload.value,
				product: product.value,
				categories: productCategories.value,
				loadCategories: loadProductCategories,
				onUploading: (value) => (uploading.value = value)
			})
		);
		const productDetailModel = computed(() => (product.value ? detailModel(product.value) : {}));
		const variantWritable = computed(() => (editingVariant.value ? canVariantUpdate.value : canVariantCreate.value));
		const variantSchema = computed(() =>
			createVariantSchema({ editing: !!editingVariant.value, saving: variantSaving.value, writable: variantWritable.value })
		);
		const actions = computed<(TActionOption | TDrawerActions)[]>(() => [
			{ text: '关闭', handle: (exposes) => exposes.onClose(), buttonProps: { disabled: anySaving.value || openVariant.value } },
			...(writable.value
				? [
						{
							text: '保存资料',
							handle: (exposes) => exposes.onSubmit(),
							buttonProps: {
								type: 'primary' as const,
								loading: saving.value,
								disabled: anySaving.value || !!loadError.value
							}
						}
					]
				: [])
		]);
		const variantActions = computed<TActionOption[]>(() => [
			{ text: '取消', handle: (exposes) => exposes.onClose(), buttonProps: { disabled: variantSaving.value } },
			...(variantWritable.value
				? [
						{
							text: '保存规格',
							handle: (exposes) => exposes.onSubmit(),
							buttonProps: { type: 'primary' as const, loading: variantSaving.value, disabled: variantSaving.value }
						}
					]
				: [])
		]);
		const addSchema = computed(() => (!canView.value || loadError.value ? {} : productSchema.value));
		const editSchema = computed(() => (!canView.value || loadError.value ? {} : productSchema.value));
		const detailSchema = computed(() => (!canView.value || loadError.value ? {} : productDetailSchema));
		const editModel = computed(() => (isDetail.value ? productDetailModel.value : model));
		const drawerProps = computed(() => ({
			title: isDetail.value ? '商品详情' : id.value ? '编辑商品' : '新增商品',
			closeDisabled: anySaving.value || openVariant.value
		}));
		function openFromRoute() {
			if (route.query.create) table.value!.openAdd();
			else if (route.query.id) table.value!.openView({ id: String(route.query.id) });
		}
		watch([() => route.query.id, () => route.query.create], openFromRoute);
		function closeEditor() {
			closed();
			if (route.query.id || route.query.create) {
				const next = { ...route.query };
				delete next.id;
				delete next.create;
				router.replace({ query: next });
			}
		}
		onMounted(() => {
			loadCategories();
			openFromRoute();
		});
		return () => (
			<section class="management-page">
				<BaseTable
					ref={table}
					rowKey="id"
					tableTitle="商品列表"
					tableActions={
						canCreate.value
							? [{ text: '新增商品', handle: (exposes) => exposes.openAdd(), buttonProps: { type: 'primary' } }]
							: []
					}
					canAdd={canCreate.value}
					canEdit={canUpdate.value}
					addSchema={addSchema.value}
					editSchema={editSchema.value}
					detailSchema={detailSchema.value}
					editModel={editModel.value}
					onUpdate:editModel={(value) => {
						if (!isDetail.value) Object.assign(model, value);
					}}
					drawerWidth="min(1040px, 94vw)"
					drawerProps={drawerProps.value}
					addActions={actions.value}
					editActions={actions.value}
					beforeOpen={beforeOpen}
					beforeClose={beforeClose}
					onOpen={onOpen}
					onClosed={closeEditor}
					onAdd={save}
					onEdit={save}
					v-slots={{
						editAfter: () =>
							renderVariantTable({
								canView: canView.value,
								loadError: loadError.value,
								productId: id.value,
								product: product.value,
								isDetail: isDetail.value,
								canCreate: canVariantCreate.value,
								canUpdate: canVariantUpdate.value,
								canStatus: canVariantStatus.value,
								busy: anySaving.value,
								saving: variantSaving.value,
								editingVariant: editingVariant.value,
								schema: variantSchema.value,
								model: variantModel,
								actions: variantActions.value,
								onToggle: toggleVariant,
								onUpdateModel: (value) => Object.assign(variantModel, value),
								beforeOpen: beforeVariantOpen,
								onOpen: onVariantOpen,
								beforeClose: closeVariant,
								onSave: saveVariant
							})
					}}
					searchSchema={searchSchema.value}
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={(exposes) =>
						tableConfig({
							readable: canRead.value,
							writable: canUpdate.value,
							initialPage,
							route,
							router,
							onEdit: (id) => exposes.openEdit({ id }),
							onView: (id) => exposes.openView({ id })
						})
					}
				/>
			</section>
		);
	}
});
