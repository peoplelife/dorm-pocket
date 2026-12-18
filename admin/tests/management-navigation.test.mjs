import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { compileFunction } from 'node:vm';
import ts from 'typescript';

const source = await readFile(new URL('../src/routers/index.ts', import.meta.url), 'utf8');
const routerSource = ts.createSourceFile('routers/index.ts', source, ts.ScriptTarget.Latest, true, ts.ScriptKind.TS);
const declarations = routerSource.statements.filter(
	(statement) =>
		(ts.isVariableStatement(statement) &&
			statement.declarationList.declarations.some((declaration) => declaration.name.getText(routerSource) === 'legacyPages')) ||
		(ts.isFunctionDeclaration(statement) &&
			statement.name?.text === 'getDrawerLocation' &&
			statement.modifiers?.some((modifier) => modifier.kind === ts.SyntaxKind.ExportKeyword))
);
assert.equal(declarations.length, 2, 'router exports the drawer location function alongside its legacy routes');
const compiled = ts.transpileModule(declarations.map((declaration) => declaration.getText(routerSource)).join('\n'), {
	compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
});
const navigation = compileFunction(`${compiled.outputText}\nreturn exports;`, ['exports'])({});

test('old order detail links open the list drawer with the original filters and string id', () => {
	assert.equal(typeof navigation.getDrawerLocation, 'function');
	assert.deepEqual(
		navigation.getDrawerLocation('/orders/detail', {
			id: '9007199254740993',
			back: '/orders?paymentStatus=paid&page=3'
		}),
		{ path: '/orders', query: { paymentStatus: 'paid', page: '3', id: '9007199254740993' } }
	);
});

test('old product creation links open a create drawer and unrelated routes remain unchanged', () => {
	assert.equal(typeof navigation.getDrawerLocation, 'function');
	assert.deepEqual(navigation.getDrawerLocation('/catalog/products/edit', {}), {
		path: '/catalog/products',
		query: { create: '1' }
	});
	assert.equal(navigation.getDrawerLocation('/system/user', { id: '42' }), undefined);
});
