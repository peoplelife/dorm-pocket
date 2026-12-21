import { strToU8, zipSync } from 'fflate';
import { createPreviewFormSchema, pickConfig, type PageDocument } from './model';

const templates = import.meta.glob('./export-templates/*.template', {
	eager: true,
	query: '?raw',
	import: 'default'
}) as Record<string, string>;

export const buildPageExample = ({ pageSpec, preview }: PageDocument) => {
	const pageKey = pageSpec.pageKey.replace(/[^a-zA-Z0-9_]/g, '_') || 'generated_page';
	const pagination = {
		enabled: true,
		pageSize: 2,
		pageSizes: [2, 5, 10, 20],
		background: true,
		...pickConfig(pageSpec.pagination, ['enabled', 'pageSize', 'pageSizes', 'background'])
	};
	const values: Record<string, unknown> = {
		TITLE: pageSpec.title,
		ATTRS: { rowKey: 'id', border: true, ...pickConfig(pageSpec.table, ['border', 'stripe', 'size', 'showHeader', 'height']) },
		COLUMNS: preview.columns.map((field) => ({
			attrs: {
				prop: field.key,
				label: field.label,
				minWidth: 130,
				...pickConfig(field.column, ['width', 'minWidth', 'align', 'fixed', 'sortable', 'showOverflowTooltip'])
			},
			options: field.options.map(({ label, value }) => ({ label, value }))
		})),
		FILTERS: preview.filters.map(({ key, type }) => ({ key, type })),
		FORM_KEYS: preview.form.map(({ key }) => key),
		DETAIL_FIELDS: preview.form.map(({ key, options }) => ({
			key,
			options: options.map(({ label, value }) => ({ label, value }))
		})),
		ACTIONS: preview.actions,
		ROWS: preview.rows,
		SEARCH_SCHEMA: createPreviewFormSchema(preview.filters, Math.min(preview.formColumns, 2), false, pageSpec.form),
		EDIT_SCHEMA: createPreviewFormSchema(preview.form, preview.formColumns, true, pageSpec.form),
		PAGINATION_ENABLED: pagination.enabled,
		PAGE_SIZE: pagination.pageSize,
		PAGINATION: pagination.enabled
			? {
					pageSize: pagination.pageSize,
					pageSizes: pagination.pageSizes,
					background: pagination.background,
					layout: 'total, sizes, prev, pager, next',
					size: 'small',
					pagerCount: 5,
					paginationParams: { requestBeginPage: 1, pageKey: '__previewPage', sizeKey: '__previewPageSize' }
				}
			: null
	};
	const files: Record<string, Uint8Array> = {};
	for (const [path, source] of Object.entries(templates)) {
		const filename = path.slice('./export-templates/'.length).replace(/\.template$/, '');
		const code = source.replace(/__([A-Z_]+)__/g, (_, key) => JSON.stringify(values[key], null, 2).replace(/</g, '\\u003c'));
		files[filename] = strToU8(code);
	}
	return {
		filename: `${pageKey}.zip`,
		mimeType: 'application/zip',
		data: zipSync(files)
	};
};
