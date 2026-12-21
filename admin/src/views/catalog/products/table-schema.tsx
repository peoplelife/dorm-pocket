import { BaseTable } from '@/components/base/BaseTable';
import type { TActionOption, TBaseTableConfig, TEditorOpenContext, TSearchSchema } from '@/components/base/BaseTable';
import type { VariantForm } from './edit-schema';

import { ElAlert, ElButton, ElDivider, ElEmpty, ElTag } from 'element-plus';

import { publicImageUrl } from '@/utils/image';
import { formatDateTime } from '@/utils/time';
import { getV1AdminProducts } from '@/api';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';
import type { IGetV1AdminProductsByIdRes as ProductDetail, IGetV1AdminProductsByIdRes } from '@/api';

type Variant = IGetV1AdminProductsByIdRes['variants'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const productStatusLabels: Record<string, string> = { draft: '草稿', active: '上架', inactive: '下架' };

export const tableConfig = (options: {
	readable: boolean;
	writable: boolean;
	initialPage: number;
	route: RouteLocationNormalizedLoaded;
	router: Router;
	onEdit: (id: string) => void;
	onView: (id: string) => void;
}): TBaseTableConfig => ({
	attrs: { emptyText: options.readable ? '暂无符合条件的记录' : '暂无查看权限' },
	fetch: {
		enabled: options.readable,
		api: getV1AdminProducts,
		beforeFetch: (query) => {
			void options.router.replace({
				query: {
					...options.route.query,
					name: undefined,
					categoryId: undefined,
					status: undefined,
					...query,
					pageSize: options.route.query.pageSize
				}
			});
		}
	},
	pagination: {
		currentPage: options.initialPage,
		pageSize: 20,
		pageSizes: [10, 20, 50],
		background: true,
		layout: 'total, sizes, prev, pager, next',
		paginationParams: { requestBeginPage: 1, pageKey: 'page', sizeKey: 'pageSize' }
	},
	columns: [
		{
			attrs: {
				label: '主图',
				width: 90,
				render: ({ row }) =>
					row.coverImageUrl ? <img class="management-image" src={publicImageUrl(row.coverImageUrl)} alt={row.name} /> : '—'
			}
		},
		{ attrs: { prop: 'name', label: '商品名称', minWidth: 220 } },
		{ attrs: { prop: 'categoryName', label: '分类', minWidth: 120 } },
		{
			attrs: {
				label: '状态',
				width: 100,
				render: ({ row }) => (
					<ElTag type={row.status === 'active' ? 'success' : row.status === 'draft' ? 'info' : 'warning'}>
						{productStatusLabels[row.status] || row.status}
					</ElTag>
				)
			}
		},
		{ attrs: { prop: 'sortOrder', label: '排序', width: 80 } },
		{ attrs: { label: '更新时间', minWidth: 180, render: ({ row }) => formatDateTime(row.updatedAt) } },
		{
			attrs: {
				label: '操作',
				fixed: 'right',
				width: 150,
				render: ({ row }) => (
					<>
						{options.writable && (
							<ElButton type="primary" link onClick={() => options.onEdit(row.id)}>
								编辑
							</ElButton>
						)}
						{options.readable && (
							<ElButton type="primary" link onClick={() => options.onView(row.id)}>
								详情
							</ElButton>
						)}
					</>
				)
			}
		}
	]
});

interface VariantTableOptions {
	defaultVariantId: string | null;
	canUpdate: boolean;
	canStatus: boolean;
	busy: boolean;
	onEdit: (row: Variant) => void;
	onToggle: (row: Variant) => void;
}

export const variantTableConfig = (options: VariantTableOptions): TBaseTableConfig => ({
	attrs: { emptyText: '尚无规格，请新增规格后上架' },
	columns: [
		{
			attrs: {
				label: '规格',
				minWidth: 180,
				render: ({ row }) => (
					<span>
						{row.name}
						{row.id === options.defaultVariantId && <small style="color:#275c40;margin-left:8px">默认</small>}
					</span>
				)
			}
		},
		{ attrs: { label: '单买价（元）', width: 130, render: ({ row }) => centsToYuan(row.priceCents) } },
		{
			attrs: {
				label: '拼单价（元）',
				width: 130,
				render: ({ row }) => (row.groupPriceCents == null ? '沿用单买价' : centsToYuan(row.groupPriceCents))
			}
		},
		{
			attrs: {
				label: '状态',
				width: 100,
				render: ({ row }) => <ElTag type={row.enabled ? 'success' : 'info'}>{row.enabled ? '启用' : '停用'}</ElTag>
			}
		},
		{ attrs: { prop: 'onHandQuantity', label: '实存', width: 90 } },
		{ attrs: { prop: 'reservedQuantity', label: '占用', width: 90 } },
		{ attrs: { prop: 'availableQuantity', label: '可售', width: 90 } },
		...(options.canUpdate || options.canStatus
			? [
					{
						attrs: {
							label: '操作',
							fixed: 'right' as const,
							width: 170,
							render: ({ row }) => (
								<>
									{options.canUpdate && (
										<ElButton link type="primary" disabled={options.busy} onClick={() => options.onEdit(row)}>
											编辑
										</ElButton>
									)}
									{options.canStatus && (
										<ElButton link disabled={options.busy} onClick={() => options.onToggle(row)}>
											{row.enabled ? '停用' : '启用'}
										</ElButton>
									)}
								</>
							)
						}
					}
				]
			: [])
	]
});

interface VariantTableRenderOptions {
	canView: boolean;
	loadError: string;
	productId: string;
	product?: ProductDetail;
	isDetail: boolean;
	canCreate: boolean;
	canUpdate: boolean;
	canStatus: boolean;
	busy: boolean;
	saving: boolean;
	editingVariant?: Variant;
	schema: TSearchSchema<VariantForm>;
	model: VariantForm;
	actions: TActionOption[];
	onToggle: (row: Variant) => void;
	onUpdateModel: (value: Record<string, unknown>) => void;
	beforeOpen: (context: TEditorOpenContext<Variant>) => boolean | void;
	onOpen: () => void;
	beforeClose: () => Promise<boolean>;
	onSave: (exposes: any) => Promise<void>;
}

export const renderVariantTable = (options: VariantTableRenderOptions) => {
	if (!options.canView) return <ElEmpty description="暂无访问权限" />;
	if (options.loadError) return <ElEmpty description="暂无数据" />;
	if (!options.productId) return <ElAlert title="请先保存商品，再添加规格" type="info" closable={false} />;
	return (
		options.product && (
			<>
				{options.isDetail && <ElDivider>商品规格</ElDivider>}
				<BaseTable
					embedded={options.isDetail}
					rowKey="id"
					tableTitle="规格与价格"
					showCard={false}
					showSearch={false}
					showPagination={false}
					canAdd={!options.isDetail && options.canCreate}
					canEdit={!options.isDetail && options.canUpdate}
					tableActions={[
						...(!options.isDetail && options.canCreate
							? [
									{
										text: '新增规格',
										handle: (exposes) => exposes.openAdd(),
										buttonProps: { type: 'primary' as const, disabled: options.busy }
									}
								]
							: [])
					]}
					data={options.product.variants}
					tableConfig={(exposes) =>
						variantTableConfig({
							defaultVariantId: options.product!.defaultVariantId,
							canUpdate: !options.isDetail && options.canUpdate,
							canStatus: !options.isDetail && options.canStatus,
							busy: options.busy,
							onEdit: exposes.openEdit,
							onToggle: options.onToggle
						})
					}
					addSchema={options.schema}
					editSchema={options.schema}
					editModel={options.model}
					onUpdate:editModel={options.onUpdateModel}
					drawerWidth="min(560px, 94vw)"
					drawerProps={{
						title: options.editingVariant ? '编辑规格价格' : '新增规格',
						closeDisabled: options.saving,
						closeOnClickModal: false
					}}
					beforeOpen={options.beforeOpen}
					onOpen={options.onOpen}
					beforeClose={options.beforeClose}
					addActions={options.actions}
					editActions={options.actions}
					onAdd={options.onSave}
					onEdit={options.onSave}
				/>
			</>
		)
	);
};
