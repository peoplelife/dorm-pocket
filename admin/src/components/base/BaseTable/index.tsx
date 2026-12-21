import {
	ElPagination,
	ElTable,
	ElTableColumn,
	ElButton,
	ElIcon,
	ElForm,
	ElFormItem,
	ElInput,
	ElSelect,
	ElDatePicker,
	ElInputNumber,
	ElCollapseTransition,
	ElUpload
} from 'element-plus';
import type { ButtonProps } from 'element-plus';
import { ArrowUpBold } from '@element-plus/icons-vue';

import { Card } from '@/components/base/Card';
import { Form } from '@/components/base/Form';
import { TableEditor, tableEditorEmits, tableEditorProps, useTableEditor } from './TableEditor';
export { TableEditor } from './TableEditor';
export type { TableEditorInstance } from './TableEditor';
import {
	defineComponent,
	toRefs,
	type PropType,
	ref,
	computed,
	onMounted,
	onBeforeUnmount,
	type ExtractPropTypes,
	type VNodeChild,
	watch
} from 'vue';
import http from '@/utils/axios';
import { isObject, isString } from '@/utils/is';
import { download, getFileNameFromDisposition } from '@/utils/file';

//搜索表单配置
type ElFormProps = ExtractPropTypes<(typeof ElForm)['props']>;
type ElFormItemProps = ExtractPropTypes<(typeof ElFormItem)['props']>;
type ElInputProps = ExtractPropTypes<(typeof ElInput)['props']>;
type ElSelectProps = ExtractPropTypes<(typeof ElSelect)['props']>;
type ElDatePickerProps = ExtractPropTypes<(typeof ElDatePicker)['props']>;
type ElInputNumberProps = ExtractPropTypes<(typeof ElInputNumber)['props']>;
type ElUploadProps = ExtractPropTypes<(typeof ElUpload)['props']>;
type TFieldAttrsMap = {
	input: Partial<ElInputProps>;
	select: Partial<ElSelectProps>;
	date: Partial<ElDatePickerProps>;
	number: Partial<ElInputNumberProps>;
	upload: Partial<ElUploadProps>;
	custom: Record<string, any>;
	iconselect: Record<string, any>;
	treeSelect: Record<string, any>;
	radio: Record<string, any>;
	inputNumber: Record<string, any>;
	switch: Record<string, any>;
	checkbox: Record<string, any>;
};
// 从 TFieldAttrsMap 派生，确保类型一致性
type TSearchFieldType = keyof TFieldAttrsMap;
type TSearchFieldAttrs<Type extends TSearchFieldType> = TFieldAttrsMap[Type] & Record<string, any>;
export type TSearchFormAttrs = Partial<ElFormProps>;
export type TSearchFormItemAttrs = Partial<ElFormItemProps>;
export interface TSearchField<T = Record<string, any>, Type extends TSearchFieldType = TSearchFieldType> {
	prop: keyof T | string;
	type: Type;
	attrs?: TSearchFieldAttrs<Type>;
	defaultValue?: any;
	transform?: (value: any, model: T) => Record<string, any>;
	render?: (model: T) => VNodeChild;
	detailRender?: (model: T) => VNodeChild;
}
export interface TSearchFormItem<T = Record<string, any>> {
	col?: {
		span?: number;
		offset?: number;
		xs?: number;
		sm?: number;
		md?: number;
		lg?: number;
		xl?: number;
	};
	attrs?: TSearchFormItemAttrs;
	fields: TSearchField<T>[];
}
export interface TSearchSchema<T = Record<string, any>> {
	attrs?: TSearchFormAttrs;
	formItems?: TSearchFormItem<T>[];
}

//按钮组类型
export type TSearchActions = 'reset' | 'search';
export type TTableActions = 'add' | 'export' | 'tools';
export type TDrawerActions = 'close' | 'submit';
export interface TEditorOpenContext<T = any> {
	mode: 'add' | 'edit' | 'detail';
	row?: T;
}
export interface BaseTableInstance {
	openAdd(): Promise<void>;
	openEdit(row: any): Promise<void>;
	openView(row: any): Promise<void>;
	close(): void;
	refresh(): Promise<boolean>;
}
export type TActionOption = {
	text: string;
	handle?: (expose: any) => void;
	buttonProps?: Partial<ButtonProps>;
};

//表格配置
type ElTableProps = ExtractPropTypes<(typeof ElTable)['props']>;
export type vitalTableAttrs = Partial<ElTableProps>;
export interface vitalTableFetch<T = any> {
	enabled?: boolean;
	url?: string;
	api?: (params: T) => Promise<any>;
	beforeFetch?: (params: T) => T | false | void | Promise<T | false | void>;
	params?: T;
	body?: T;
	method?: 'get' | 'post';
	afterFetch?: (result: any) => any;
	converter?: (result: any) => Array<any>;
}
type ElTableColumnProps = ExtractPropTypes<(typeof ElTableColumn)['props']>;
export type TTableColumn = {
	attrs: Partial<ElTableColumnProps> & {
		render?: (scope: any) => any;
	};
};

//分页配置
type ElPaginationProps = ExtractPropTypes<(typeof ElPagination)['props']>;
export interface PaginationParams {
	requestBeginPage: number;
	pageKey: string;
	sizeKey: string;
}
export type PaginationConfig = Partial<ElPaginationProps> & {
	paginationParams: PaginationParams;
};

//表格最终配置
export interface TBaseTableConfig<T = any> {
	attrs?: vitalTableAttrs;
	fetch?: vitalTableFetch<T>;
	columns?: TTableColumn[];
	pagination?: PaginationConfig;
}
export type TBaseTableConfigFactory = (exposes: any) => TBaseTableConfig;

//导出配置
export type TExportConfig = {
	api: TAnyFunction<Promise<any>>;
	fileName?: string;
	loading?: boolean;
};

export const BaseTable = defineComponent({
	props: {
		...tableEditorProps,
		embedded: Boolean,
		showCard: { type: Boolean, default: true },
		showSearch: { type: Boolean, default: true },
		showPagination: { type: Boolean, default: true },
		searchText: { type: String, default: '搜索' },
		data: {
			type: Array,
			default: () => []
		},
		tableConfig: {
			type: Function as PropType<TBaseTableConfigFactory>,
			default: () => () => ({})
		},
		searchSchema: {
			type: Object as PropType<TSearchSchema>,
			default: () => ({})
		},
		// Search From 标题
		searchTitle: {
			type: String,
			default: '筛选'
		},
		// Table 标题
		tableTitle: {
			type: String,
			default: '列表'
		},
		// Search Form 按钮组
		searchActions: {
			type: Array as PropType<(TActionOption | TSearchActions)[]>,
			default: () => ['reset', 'search']
		},
		// Search Form 是否出现 收起 | 展开 折叠面板效果
		collapse: {
			type: Boolean,
			default: true
		},
		//列表
		rowKey: {
			type: String,
			required: true
		},
		//表格按钮组配置
		tableActions: {
			type: Array as PropType<(TTableActions | TActionOption)[]>,
			default: () => ['add']
		},
		// Optional capabilities keep existing consumers compatible; guarded pages pass live grants.
		canExport: { type: Boolean, default: true },
		//导出配置
		exportConfig: {
			type: Object as PropType<TExportConfig>,
			default: () => ({})
		}
	},
	emits: [...tableEditorEmits, 'delete'],
	setup(props, { emit, expose, slots }) {
		const { searchSchema, tableConfig, searchTitle, tableTitle, searchActions, collapse, rowKey, tableActions, exportConfig } =
			toRefs(props);
		//创建搜索表单数据
		const createFormModel = () => {
			const model = {};
			(searchSchema.value.formItems ?? []).forEach((item) => {
				item.fields.forEach((field) => {
					model[field.prop] = field.defaultValue ?? '';
				});
			});
			return ref(model);
		};
		const formModel = createFormModel();
		const remoteData = ref<any[]>([]);
		const total = ref(0);
		const params = ref<Record<string, any>>({});

		const getSearchParams = () => {
			const result: Record<string, any> = {};
			for (const item of searchSchema.value.formItems ?? []) {
				for (const field of item.fields) {
					const value = formModel.value[field.prop];
					if (value === '' || value === null || value === undefined) continue;
					Object.assign(result, field.transform ? field.transform(value, formModel.value) : { [field.prop]: value });
				}
			}
			return result;
		};
		const buildRequestParams = () => {
			const pageConfig = pagination.value?.paginationParams;
			const nextParams = getSearchParams();
			if (pageConfig) {
				nextParams[pageConfig.pageKey] = pageConfig.requestBeginPage;
				nextParams[pageConfig.sizeKey] = params.value[pageConfig.sizeKey] ?? (Number(pagination.value?.pageSize) || 20);
			}
			return nextParams;
		};

		const tableRef = ref();

		const searchRef = ref();

		const tableLoading = ref(false);
		const exportLoading = ref(false);
		const editor = useTableEditor(props, emit);
		const { exposes, opening } = editor;
		const { openAdd } = exposes;

		const collapseVisible = ref(true);
		// 计算图标样式：collapse 为 true 则旋转 180 度，否则 0 度
		const arrowStyle = computed(() => ({
			transform: collapseVisible.value ? 'rotate(0deg)' : 'rotate(180deg)',
			transition: 'transform .3s ease'
		}));

		const exports = () => {
			if (!props.canExport || exportLoading.value || !exportConfig.value.api) return;
			const { api, fileName = '', loading = false } = exportConfig.value;
			const params = getSearchParams();
			exportLoading.value = true;
			api({ ...params }, { responseType: 'blob', loading })
				.then((response) => {
					if (!props.canExport) return;
					const filename = getFileNameFromDisposition(response.headers['content-disposition']) || fileName;
					download({ data: response.data, filename });
				})
				.catch(() => {})
				.finally(() => {
					exportLoading.value = false;
				});
		};
		const onSerach = () => {
			params.value = buildRequestParams();
			return fetchTableList();
		};
		const onReset = () => {
			searchRef.value.reset();
			formModel.value = Object.fromEntries(Object.keys(formModel.value).map((key) => [key, '']));
			params.value = buildRequestParams();
			return fetchTableList();
		};
		//暴露属性方法给外部使用
		Object.assign(exposes, {
			searchRef,
			onSerach,
			onReset,
			refresh: () => fetchTableList()
		});

		const normalizedTableConfig = computed<TBaseTableConfig>(() => {
			const configFactory = tableConfig.value as TBaseTableConfigFactory;
			const config = configFactory?.(exposes);
			return config ?? {};
		});

		const columns = computed(() => normalizedTableConfig.value.columns ?? []);
		const tableAttrs = computed(() => normalizedTableConfig.value.attrs ?? {});
		const fetch = computed(() => normalizedTableConfig.value.fetch);
		const pagination = computed(() => normalizedTableConfig.value.pagination);
		const tableData = computed(() =>
			fetch.value?.api || fetch.value?.url ? (fetch.value.enabled === false ? [] : remoteData.value) : props.data
		);

		let requestVersion = 0;
		const fetchTableList = async () => {
			const request = ++requestVersion;
			const config = fetch.value;
			if (config?.enabled === false) {
				remoteData.value = [];
				total.value = 0;
				tableLoading.value = false;
				return false;
			}
			if (!config?.api && !config?.url) return false;
			tableLoading.value = true;
			try {
				const query = { ...params.value };
				const prepared = await config.beforeFetch?.(query);
				if (prepared === false) return false;
				const requestParams = prepared ?? query;
				const res = config.api
					? await config.api(requestParams)
					: await http[config.method ?? 'post'](config.url as string, requestParams);
				if (request !== requestVersion) return false;
				total.value = res.pagination?.total ?? res.total ?? 0;
				remoteData.value = config.converter?.(res) ?? res.list ?? [];
				return true;
			} catch {
				if (request === requestVersion) {
					remoteData.value = [];
					total.value = 0;
				}
				return false;
			} finally {
				if (request === requestVersion) tableLoading.value = false;
			}
		};
		watch(
			() => fetch.value?.enabled,
			() => fetchTableList()
		);
		onBeforeUnmount(() => requestVersion++);

		const onCurrentPageChange = (page: number) => {
			const pageConfig = pagination.value?.paginationParams;
			if (!pageConfig) return;
			params.value[pageConfig.pageKey] = page;
			fetchTableList();
		};

		const onPageSizeChange = (pageSize: number) => {
			const pageConfig = pagination.value?.paginationParams;
			if (!pageConfig) return;
			params.value[pageConfig.sizeKey] = pageSize;
			params.value[pageConfig.pageKey] = pageConfig.requestBeginPage;
			fetchTableList();
		};

		const renderPagination = () => {
			if (!pagination.value) return null;
			const { paginationParams, ...paginationAttrs } = pagination.value;
			return (
				<ElPagination
					{...paginationAttrs}
					currentPage={Number(params.value[paginationParams.pageKey])}
					pageSize={Number(params.value[paginationParams.sizeKey])}
					total={total.value}
					onUpdate:current-page={onCurrentPageChange}
					onUpdate:page-size={onPageSizeChange}
				/>
			);
		};

		const renderSearchFormBtns = () => {
			return (
				<div>
					{searchActions.value.map((item: TSearchActions | TActionOption, index) => {
						const action = isString(item) ? item : '';
						const text = isObject(item) ? (item as TActionOption).text : null;
						switch (action) {
							case 'reset':
								return (
									<ElButton key={index} type="info" icon="Refresh" onClick={onReset}>
										重置
									</ElButton>
								);
							case 'search':
								return (
									<ElButton key={index} type="primary" icon="Search" onClick={onSerach}>
										{props.searchText}
									</ElButton>
								);
							default:
								const button = item as TActionOption;
								return (
									<ElButton key={index} {...button.buttonProps} onClick={() => button.handle?.(exposes)}>
										{text}
									</ElButton>
								);
						}
					})}
				</div>
			);
		};

		const renderTableAction = () => {
			return (
				<div class="flex items-center">
					{tableActions.value.map((item, index) => {
						const action = isString(item) ? item : '';
						const text = isObject(item) ? (item as TActionOption).text : null;
						switch (action) {
							case 'add':
								if (!props.canAdd) return null;
								return (
									<ElButton type="primary" onClick={openAdd}>
										新增
									</ElButton>
								);
							case 'export':
								if (!props.canExport) return null;
								return (
									<ElButton type="primary" onClick={exports} loading={exportLoading.value}>
										导出
									</ElButton>
								);
							case 'tools':
								return (
									<ElButton type="primary" onClick={openAdd}>
										工具
									</ElButton>
								);
							default:
								const button = item as TActionOption;
								return (
									<ElButton key={index} {...button.buttonProps} onClick={() => button.handle?.(exposes)}>
										{text}
									</ElButton>
								);
						}
					})}
				</div>
			);
		};

		const renderColumn = (columns: TTableColumn[]) => {
			return columns.map((item) => {
				const { render, ...attrs } = item.attrs;
				const slots = render ? { default: (scope: any) => render(scope) } : null;
				return <ElTableColumn {...attrs} v-slots={slots} />;
			});
		};

		params.value = getSearchParams();
		const pageConfig = pagination.value?.paginationParams;
		if (pageConfig) {
			params.value[pageConfig.pageKey] = pagination.value?.currentPage ?? pageConfig.requestBeginPage;
			params.value[pageConfig.sizeKey] = Number(pagination.value?.pageSize) || 20;
		}
		onMounted(() => fetchTableList());

		expose(exposes);
		const renderTable = () => (
			<ElTable
				data={tableData.value}
				{...tableAttrs.value}
				rowKey={rowKey.value}
				ref={tableRef}
				v-loading={tableLoading.value || opening.value}
			>
				{slots.default?.() || renderColumn(columns.value)}
			</ElTable>
		);
		const TableContainer = defineComponent({
			setup:
				(_props, { slots: content }) =>
				() =>
					props.showCard ? (
						<Card
							title={tableTitle.value}
							v-slots={{
								headerRight: () => (
									<>
										{slots.actions?.()}
										{renderTableAction()}
									</>
								)
							}}
						>
							{content.default?.()}
						</Card>
					) : (
						<section>
							<div class="flex justify-between items-center mb-20">
								<span class="text-18 font-bold">{tableTitle.value}</span>
								<div class="flex items-center">
									{slots.actions?.()}
									{renderTableAction()}
								</div>
							</div>
							{content.default?.()}
						</section>
					)
		});
		return () => (
			<div class="base-table">
				{!props.embedded && props.showSearch && (
					<Card
						title={searchTitle.value}
						class="mb-10"
						v-slots={{
							headerRight: () => (
								<div class="flex items-center">
									{renderSearchFormBtns()}
									{collapse.value && (
										<div>
											<ElButton type="primary" text onClick={() => (collapseVisible.value = !collapseVisible.value)}>
												<span class="pr-2">{collapseVisible.value ? '收起' : '展开'}</span>
												<ElIcon>
													<ArrowUpBold style={arrowStyle.value} />
												</ElIcon>
											</ElButton>
										</div>
									)}
								</div>
							)
						}}
					>
						<ElCollapseTransition>
							<div v-show={collapseVisible.value}>
								<Form
									searchSchema={searchSchema.value}
									modelValue={formModel.value}
									onUpdate:modelValue={(value) => {
										formModel.value = value;
									}}
									ref={searchRef}
								/>
							</div>
						</ElCollapseTransition>
					</Card>
				)}
				{props.embedded ? (
					renderTable()
				) : (
					<TableContainer>
						{renderTable()}
						{props.showPagination && pagination.value && <div class="mt-10">{renderPagination()}</div>}
					</TableContainer>
				)}
				{!props.embedded && (
					<TableEditor
						controller={editor}
						editViewSchema={props.editViewSchema}
						addSchema={props.addSchema}
						editSchema={props.editSchema}
						detailSchema={props.detailSchema}
						editModel={props.editModel}
						drawerWidth={props.drawerWidth}
						drawerProps={props.drawerProps}
						beforeOpen={props.beforeOpen}
						beforeClose={props.beforeClose}
						addActions={props.addActions}
						editActions={props.editActions}
						detailActions={props.detailActions}
						canAdd={props.canAdd}
						canEdit={props.canEdit}
						onOpened={(context) => emit('opened', context)}
						onClosed={(context) => emit('closed', context)}
						v-slots={{
							add: slots.add,
							edit: slots.edit,
							detail: slots.detail,
							editorBefore: slots.editorBefore,
							editAfter: slots.editAfter
						}}
					/>
				)}
			</div>
		);
	}
});
