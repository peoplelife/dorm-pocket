import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { compileFunction } from 'node:vm';
import ts from 'typescript';

async function loadFunctions(path, names) {
	const source = await readFile(new URL(path, import.meta.url), 'utf8');
	const sourceFile = ts.createSourceFile(
		path,
		source,
		ts.ScriptTarget.Latest,
		true,
		path.endsWith('.tsx') ? ts.ScriptKind.TSX : ts.ScriptKind.TS
	);
	const declarationNames = (statement) =>
		ts.isFunctionDeclaration(statement)
			? [statement.name?.text]
			: ts.isVariableStatement(statement)
				? statement.declarationList.declarations.flatMap(({ name }) => (ts.isIdentifier(name) ? [name.text] : []))
				: [];
	const declarations = sourceFile.statements.filter((statement) =>
		declarationNames(statement).some((name) => names.includes(name))
	);
	for (const name of names) {
		if (!declarations.some((statement) => declarationNames(statement).includes(name))) {
			throw new Error(`Missing declaration ${name} in ${path}`);
		}
	}
	const selectedSource = declarations.map((declaration) => declaration.getText(sourceFile).replace(/^export\s+/, '')).join('\n');
	const compiled = ts.transpileModule(`${selectedSource}\nexport { ${names.join(', ')} };`, {
		compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
	});
	return compileFunction(`${compiled.outputText}\nreturn exports;`, ['exports'])({});
}

const money = await loadFunctions('../src/views/catalog/products/index.tsx', ['centsToYuan', 'yuanToCents']);
const stock = await loadFunctions('../src/views/inventory/variants/index.tsx', ['buildStockAdjustment']);
const permissions = await loadFunctions('../src/hooks/usePermission.ts', ['hasPermission']);
const request = await loadFunctions('../src/utils/request.ts', ['createLatestRequest']);
const image = await import('../src/utils/image.ts');
const authorization = await import('../src/utils/authorizationRecovery.ts');

test('money entry converts decimal yuan to exact integer cents and rejects silent rounding', () => {
	assert.equal(typeof money.yuanToCents, 'function');
	assert.equal(money.yuanToCents('19.90'), 1990);
	assert.equal(money.yuanToCents('0.01'), 1);
	assert.equal(money.yuanToCents('0'), 0);
	assert.equal(money.yuanToCents('21474836.47'), 2147483647);
	assert.throws(() => money.yuanToCents('21474836.48'));
	assert.equal(money.yuanToCents('', true), null);
	for (const value of ['1.001', '-1', 'NaN', '1e3', '9007199254740992']) {
		assert.throws(() => money.yuanToCents(value));
	}
	assert.equal(money.centsToYuan(1990), '19.90');
});

test('stock commands use the read balance and reject crossing reservations or invalid restocks', () => {
	assert.equal(typeof stock.buildStockAdjustment, 'function');
	const balance = { variantId: '9007199254740993', onHandQuantity: 10, reservedQuantity: 4 };
	assert.deepEqual(stock.buildStockAdjustment(balance, 'restock', 5, '实际到货'), {
		variantId: '9007199254740993',
		expectedOnHandQuantity: 10,
		targetOnHandQuantity: 15,
		kind: 'restock',
		reason: '实际到货'
	});
	assert.equal(stock.buildStockAdjustment(balance, 'adjust', 6, '盘点').targetOnHandQuantity, 6);
	assert.throws(() => stock.buildStockAdjustment(balance, 'adjust', 3, '盘点'));
	assert.throws(() => stock.buildStockAdjustment(balance, 'restock', 0, '补货'));
	assert.throws(() => stock.buildStockAdjustment(balance, 'restock', 1.1, '补货'));
	assert.throws(() => stock.buildStockAdjustment(balance, 'adjust', 6, '  '));
	assert.throws(() => stock.buildStockAdjustment(balance, 'adjust', 6, '长'.repeat(241)));
});

test('permissions honor explicit grants and the actual super administrator role only', () => {
	assert.equal(typeof permissions.hasPermission, 'function');
	assert.equal(permissions.hasPermission(['catalog:product:read'], {}, ['catalog:product:read']), true);
	assert.equal(permissions.hasPermission([], { roleCodes: ['super_admin'] }, ['inventory:stock:adjust']), true);
	assert.equal(permissions.hasPermission([], { roleCodes: ['admin'] }, ['inventory:stock:adjust']), false);
	assert.equal(permissions.hasPermission([], { username: 'admin' }, ['inventory:stock:adjust']), false);
	assert.equal(permissions.hasPermission(['read'], {}, ['read', 'write']), false);
});

test('late responses cannot overwrite the latest filter result', async () => {
	assert.equal(typeof request.createLatestRequest, 'function');
	const latest = request.createLatestRequest();
	const first = latest.begin();
	const second = latest.begin();
	assert.equal(latest.isCurrent(first), false);
	assert.equal(latest.isCurrent(second), true);
	latest.invalidate();
	assert.equal(latest.isCurrent(second), false);
});

test('image input rejects scriptable formats, over-limit files and unsafe public URLs', () => {
	assert.equal(typeof image.imageValidationError, 'function');
	assert.equal(image.imageValidationError({ type: 'image/jpeg', size: 123 }), '');
	assert.ok(image.imageValidationError({ type: 'image/svg+xml', size: 100 }));
	assert.ok(image.imageValidationError({ type: 'image/png', size: 5242881 }));
	assert.equal(image.isPublicImageUrl('/files/cover.webp'), true);
	assert.equal(image.isPublicImageUrl('https://images.example.test/cover.png'), true);
	assert.equal(image.isPublicImageUrl('javascript:alert(1)'), false);
	assert.equal(image.isPublicImageUrl('//unknown.example.test/img.png'), false);
});

test('concurrent permission denials refresh grants once and invalid identities end the session', async () => {
	assert.equal(typeof authorization.createAuthorizationRecovery, 'function');
	let refreshes = 0;
	let logouts = 0;
	let release;
	const pending = new Promise((resolve) => (release = resolve));
	const recover = authorization.createAuthorizationRecovery({
		refresh: async () => {
			refreshes++;
			await pending;
		},
		logout: async () => {
			logouts++;
		}
	});
	const first = recover(110004);
	const second = recover(110004);
	assert.equal(refreshes, 1);
	release();
	await Promise.all([first, second]);
	assert.equal(logouts, 0);
	for (const code of [110002, 110003, 110005, 110006, 110007]) await recover(code);
	assert.equal(logouts, 5);
	assert.equal(refreshes, 1);
});
