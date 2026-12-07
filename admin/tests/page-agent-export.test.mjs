import assert from 'node:assert/strict';
import { after, test } from 'node:test';
import { createServer } from 'vite';
import { createSSRApp, h } from 'vue';
import { renderToString } from 'vue/server-renderer';
import { ElMessage, ElMessageBox } from 'element-plus';
import { unzipSync, strFromU8 } from 'fflate';
import { posix } from 'node:path';

globalThis.localStorage = { getItem: () => null, setItem() {}, removeItem() {} };
const originalSuccess = ElMessage.success;
const originalConfirm = ElMessageBox.confirm;
ElMessage.success = () => {};
ElMessageBox.confirm = async () => 'confirm';
const examples = new Map();
const server = await createServer({
	appType: 'custom',
	logLevel: 'silent',
	server: { middlewareMode: true },
	plugins: [
		{
			name: 'downloaded-page-examples',
			resolveId(id, importer) {
				if (examples.has(id)) return id;
				if (id.startsWith('.') && importer?.startsWith('/src/views/downloaded/')) {
					const resolved = posix.resolve(posix.dirname(importer), id);
					return [resolved, `${resolved}.tsx`, `${resolved}.ts`].find((candidate) => examples.has(candidate));
				}
			},
			load(id) {
				if (examples.has(id)) return examples.get(id);
				if (id.replaceAll('\\', '/').endsWith('/src/utils/axios.ts')) return 'export default {}';
			}
		}
	]
});
after(async () => {
	ElMessage.success = originalSuccess;
	ElMessageBox.confirm = originalConfirm;
	await server.close();
});
const exporter = await server.ssrLoadModule('/src/views/ai/pageAgent/export.ts').catch((error) => {
	if (error.code !== 'ERR_LOAD_URL') throw error;
	return {};
});
const field = { key: 'name', label: '姓名', type: 'input', required: true, options: [], column: { width: 180 } };
const quantity = { key: 'quantity', label: '数量', type: 'number', required: true, defaultValue: 0, options: [] };
const status = {
	key: 'status',
	label: '状态',
	type: 'select',
	options: [
		{ label: '启用', value: 'enabled' },
		{ label: '停用', value: 'disabled' }
	]
};
const document = {
	pageSpec: {
		pageKey: 'employees',
		title: '员工管理',
		actions: ['create', 'edit', 'delete', 'detail'],
		formColumns: 2,
		fields: [field, quantity, status].map(({ type, ...item }) => ({ ...item, kind: type, searchable: type !== 'number' })),
		table: { border: false, stripe: true, size: 'small' },
		pagination: { enabled: true, pageSize: 2, pageSizes: [2, 5], background: false },
		form: { labelPosition: 'right', labelWidth: 100 }
	},
	preview: {
		columns: [field, quantity, status],
		filters: [field, status],
		form: [field, quantity, status],
		actions: ['create', 'edit', 'delete', 'detail'],
		formColumns: 2,
		rows: [
			{ id: '1', name: '甲', quantity: 0, status: 'enabled' },
			{ id: '2', name: '乙', quantity: 2, status: 'disabled' },
			{ id: '3', name: '丙', quantity: 3, status: 'enabled' }
		],
		total: 3
	}
};
const renderPage = async (component, props = {}) => {
	let render;
	await renderToString(
		createSSRApp({
			setup() {
				render = component.setup(props);
				return () => h('div');
			}
		})
	);
	return render();
};
const loadExample = async (pageDocument) => {
	assert.equal(typeof exporter.buildPageExample, 'function', 'a Vue example must be generated for download');
	const file = exporter.buildPageExample(pageDocument);
	assert.equal(file.mimeType, 'application/zip');
	const files = unzipSync(file.data);
	const prefix = `/src/views/downloaded/example_${examples.size}/`;
	for (const [path, content] of Object.entries(files)) examples.set(`${prefix}${path}`, strFromU8(content));
	const id = `${prefix}index.tsx`;
	const { default: component } = await server.ssrLoadModule(id);
	return { file, files, page: await renderPage(component) };
};

test('ZIP contains separate page, table, search, edit, mock, types and styles that compile together', async () => {
	const snapshot = structuredClone(document);
	const { file, files, page } = await loadExample(document);
	assert.equal(file.filename, 'employees.zip');
	assert.deepEqual(Object.keys(files).sort(), [
		'edit-schema.tsx',
		'index.scss',
		'index.tsx',
		'mock.ts',
		'search-schema.tsx',
		'table-schema.tsx',
		'types.ts'
	]);
	const table = page.children[1];
	assert.equal(table.props.tableTitle, '员工管理');
	assert.deepEqual(table.props.tableActions, ['add']);
	assert.deepEqual(table.props.searchActions, ['reset', 'search']);
	const config = table.props.tableConfig({});
	assert.equal(config.attrs.border, false);
	assert.equal(config.attrs.stripe, true);
	assert.equal(config.columns[0].attrs.width, 180);
	assert.equal(config.pagination.background, false);
	const { pageKey, sizeKey } = config.pagination.paginationParams;
	assert.deepEqual(await config.fetch.api({ [pageKey]: 2, [sizeKey]: 2 }), {
		list: [{ id: '3', name: '丙', quantity: 3, status: 'enabled' }],
		total: 3
	});
	assert.deepEqual(await config.fetch.api({ status: 'disabled' }), {
		list: [{ id: '2', name: '乙', quantity: 2, status: 'disabled' }],
		total: 1
	});
	assert.equal(table.props.editViewSchema.formItems[1].fields[0].defaultValue, 0);
	assert.equal(table.props.editViewSchema.formItems[1].attrs.rules[0].type, 'number');
	assert.equal(table.props.editViewSchema.attrs.labelPosition, 'right');
	assert.deepEqual(document, snapshot);
});

test('separate mock and schema modules support create, edit, detail and delete without changing the generated snapshot', async () => {
	const { page } = await loadExample(document);
	const table = page.children[1];
	let detail;
	const config = table.props.tableConfig({
		openView: (row) => {
			detail = row;
		}
	});
	let model = { name: '新增员工', quantity: 0, status: 'enabled' };
	let closed = 0;
	const exposes = { editViewRef: { value: { getModel: () => model, validate: async () => true } }, onClose: () => closed++ };
	await table.props.onAdd(exposes, () => {});
	let result = await config.fetch.api({ name: '新增员工' });
	assert.equal(result.total, 1);
	assert.ok(result.list[0].id);
	model = { ...result.list[0], name: '修改后的员工' };
	await table.props.onEdit(exposes, () => {});
	result = await config.fetch.api({ name: '修改后的员工' });
	assert.equal(result.total, 1);
	assert.equal(closed, 2);
	const actions = config.columns.at(-1).attrs.render({ row: result.list[0] });
	actions.children[1].props.onClick();
	assert.equal(detail.status, '启用');
	await actions.children[2].props.onClick();
	assert.equal((await config.fetch.api({ name: '修改后的员工' })).total, 0);
	assert.equal(document.preview.rows.length, 3);
});

test('latest page settings and script-like user text survive export as data', async () => {
	const current = structuredClone(document);
	const text = '</script><script>throw new Error("not code")</script> $& $\' $`';
	current.pageSpec.title = text;
	current.pageSpec.table.border = true;
	current.pageSpec.pagination.enabled = false;
	current.preview.columns[0].label = text;
	current.preview.rows = [{ id: 'latest', name: text, quantity: 0, status: 'enabled' }];
	const { page } = await loadExample(current);
	const table = page.children[1];
	assert.equal(table.props.tableTitle, text);
	const config = table.props.tableConfig({});
	assert.equal(config.columns[0].attrs.label, text);
	assert.equal(config.attrs.border, true);
	assert.equal(config.pagination, undefined);
	assert.deepEqual(await config.fetch.api({}), {
		list: [{ id: 'latest', name: text, quantity: 0, status: 'enabled' }],
		total: 1
	});
});

test('preview download button uses the shared browser downloader and is disabled while generating', async () => {
	const { default: Preview } = await server.ssrLoadModule('/src/views/ai/pageAgent/preview.tsx');
	let page = await renderPage(Preview, { document, downloadDisabled: true });
	assert.equal(page.children[0].children[1].props.disabled, true);
	page = await renderPage(Preview, { document, downloadDisabled: false });
	const originalDocument = globalThis.document;
	const originalCreateUrl = URL.createObjectURL;
	const originalRevokeUrl = URL.revokeObjectURL;
	let blob;
	let clicked = false;
	let revoked;
	const anchor = {
		style: {},
		click: () => {
			clicked = true;
		}
	};
	globalThis.document = { createElement: () => anchor, body: { appendChild() {}, removeChild() {} } };
	URL.createObjectURL = (value) => {
		blob = value;
		return 'blob:example';
	};
	URL.revokeObjectURL = (value) => {
		revoked = value;
	};
	try {
		page.children[0].children[1].props.onClick();
		assert.equal(clicked, true);
		assert.equal(anchor.download, 'employees.zip');
		assert.equal(revoked, 'blob:example');
		assert.equal(blob.type, 'application/zip');
		const files = unzipSync(new Uint8Array(await blob.arrayBuffer()));
		assert.ok(files['index.tsx']);
		assert.ok(files['table-schema.tsx']);
	} finally {
		globalThis.document = originalDocument;
		URL.createObjectURL = originalCreateUrl;
		URL.revokeObjectURL = originalRevokeUrl;
	}
});

test('archive contains only code files at its root regardless of the page key', () => {
	const unsafe = structuredClone(document);
	unsafe.pageSpec.pageKey = '../../outside';
	const file = exporter.buildPageExample(unsafe);
	assert.equal(file.mimeType, 'application/zip');
	for (const path of Object.keys(unzipSync(file.data))) {
		assert.equal(posix.normalize(path), path);
		assert.equal(posix.basename(path), path);
		assert.match(path, /\.(tsx?|scss)$/);
	}
});
