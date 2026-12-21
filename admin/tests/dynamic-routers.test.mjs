import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import vm from 'node:vm';
import ts from 'typescript';
import { createMemoryHistory, createRouter } from 'vue-router';

const routerText = await readFile(new URL('../src/routers/index.ts', import.meta.url), 'utf8');
const routerSource = ts.createSourceFile('routers/index.ts', routerText, ts.ScriptTarget.Latest, true, ts.ScriptKind.TS);
const declarations = routerSource.statements.filter(
	(statement) =>
		(ts.isVariableStatement(statement) &&
			statement.declarationList.declarations.some((declaration) => declaration.name.getText(routerSource) === 'legacyPages')) ||
		(ts.isFunctionDeclaration(statement) &&
			statement.name?.text === 'getDrawerLocation' &&
			statement.modifiers?.some((modifier) => modifier.kind === ts.SyntaxKind.ExportKeyword))
);
if (declarations.length !== 2) throw new Error('Missing drawer navigation declarations in routers/index.ts');
const compiled = ts.transpileModule(declarations.map((declaration) => declaration.getText(routerSource)).join('\n'), {
	compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
});
const { getDrawerLocation } = vm.compileFunction(`${compiled.outputText}\nreturn exports;`, ['exports'])({});

test('latest menus replace old dynamic routes and logout keeps only static routes', async () => {
	const component = { render: () => null };
	const router = createRouter({
		history: createMemoryHistory(),
		routes: [
			{ path: '/login', name: 'login', component },
			{ path: '/404', name: '404', component },
			{ path: '/layout', name: 'layout', component }
		]
	});
	const auth = {
		authMenuListGet: [{}],
		flatMenuListGet: [
			{ path: '/catalog/products', name: 'products', component, meta: {} },
			{ path: '/catalog/products/edit', name: 'productEdit', component, meta: {} }
		],
		getAuthList: async () => {}
	};
	const source = (await readFile(new URL('../src/routers/modules/dynamicRouters.ts', import.meta.url), 'utf8')).replace(
		/import\.meta\.glob\([^)]*\)/g,
		'({})'
	);
	const { outputText } = ts.transpileModule(source, {
		compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.CommonJS }
	});
	const exports = {};
	vm.runInNewContext(outputText, {
		exports,
		require: (id) =>
			({
				'@/stores/modules/auth': { useAuthStore: () => auth },
				'@/stores/modules/user': { useUserStore: () => ({ setToken: () => {} }) },
				'@/routers/index': { default: router, getDrawerLocation },
				'element-plus': { ElNotification: () => {} },
				'@/config': { LOGIN_URL: '/login' }
			})[id]
	});

	await exports.initDynamicRouters();
	assert.equal(router.hasRoute('products'), true);
	assert.equal(router.hasRoute('productEdit'), false);

	auth.flatMenuListGet = [{ path: '/delivery/tasks', name: 'delivery', component, meta: {} }];
	await exports.initDynamicRouters();
	assert.equal(router.hasRoute('products'), false);
	assert.equal(router.hasRoute('delivery'), true);

	exports.clearDynamicRouters();
	assert.equal(router.hasRoute('delivery'), false);
	assert.equal(router.hasRoute('layout'), true);
	assert.equal(router.hasRoute('login'), true);
	assert.equal(router.hasRoute('404'), true);
});
