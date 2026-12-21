import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { compileFunction } from 'node:vm';
import ts from 'typescript';

async function loadFunctions(path, names, dependencies = []) {
	const source = await readFile(new URL(path, import.meta.url), 'utf8');
	const sourceFile = ts.createSourceFile(path, source, ts.ScriptTarget.Latest, true, ts.ScriptKind.TS);
	const selectedNames = [...dependencies, ...names];
	const declarationNames = (statement) =>
		ts.isFunctionDeclaration(statement)
			? [statement.name?.text]
			: ts.isVariableStatement(statement)
				? statement.declarationList.declarations.flatMap(({ name }) => (ts.isIdentifier(name) ? [name.text] : []))
				: [];
	const declarations = sourceFile.statements.filter((statement) =>
		declarationNames(statement).some((name) => selectedNames.includes(name))
	);
	for (const name of selectedNames) {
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

const { requestErrorMessage, requestFailureDiagnostic, isUncertainWrite } = await loadFunctions(
	'../src/utils/axios.ts',
	['requestErrorMessage', 'requestFailureDiagnostic', 'isUncertainWrite'],
	['safeTraceId']
);

test('HTTP failures show a recoverable message rather than server or transport internals', () => {
	for (const [status, message] of [
		[404, '请求的服务暂不可用'],
		[500, '服务暂不可用'],
		[503, '服务暂不可用']
	]) {
		const text = requestErrorMessage({
			httpStatus: status,
			code: 500000,
			message: 'SQLSyntaxErrorException SELECT secret FROM credentials',
			traceId: 'trace-http-42'
		});
		assert.ok(text.includes(message));
		assert.doesNotMatch(text, /trace-http-42|traceId/);
		assert.doesNotMatch(text, /SQL|SELECT|credentials/);
	}
	assert.match(requestErrorMessage({ code: 'ECONNABORTED', message: 'timeout of 15000ms exceeded' }), /超时/);
	assert.doesNotMatch(requestErrorMessage({ code: 'ERR_NETWORK', message: 'Network Error' }), /Network Error/);
});

test('business failures retain actionable feedback but reject technical bodies and unsafe trace identifiers', () => {
	assert.match(
		requestErrorMessage({ code: 180003, message: '商品已被其他人员修改，请重新读取', traceId: 'conflict-42' }),
		/商品已被其他人员修改/
	);
	for (const message of [
		'<html>upstream failure</html>',
		'java.sql.SQLException: secret',
		'Request failed with status code 404'
	]) {
		assert.doesNotMatch(requestErrorMessage({ code: 180003, message }), /html|java\.sql|Request failed/);
	}
	assert.doesNotMatch(
		requestErrorMessage({ code: 180003, message: '请重新读取', traceId: 'trace\nAuthorization: Bearer secret' }),
		/Bearer|secret/
	);
});

test('failure diagnostics contain only bounded routing and correlation facts', () => {
	assert.equal(typeof requestFailureDiagnostic, 'function');
	const diagnostic = requestFailureDiagnostic({
		config: {
			method: 'post',
			url: 'https://user:pass@example.test/api/v1/admin/categories?phone=13800000000#private',
			headers: { Authorization: 'Bearer private-token' },
			data: { password: 'private-password' }
		},
		response: { status: 500, data: { code: 500000, traceId: 'trace-diagnostic-42', message: 'private-body' } }
	});
	assert.deepEqual(diagnostic, {
		method: 'POST',
		path: '/api/v1/admin/categories',
		status: 500,
		businessCode: 500000,
		traceId: 'trace-diagnostic-42'
	});
	assert.doesNotMatch(JSON.stringify(diagnostic), /private|13800000000|user:pass|Authorization|password/);
});

test('business feedback removes trace metadata from the message without changing the diagnostic payload', () => {
	for (const suffix of [
		'（traceId: trace-business-42）',
		' (Trace ID: trace-business-42)',
		' [trace_id=trace-business-42]',
		' X-Trace-Id: trace-business-42'
	]) {
		const failure = { code: 180003, message: `分类已变更，请重新读取${suffix}`, traceId: 'trace-business-42' };
		assert.equal(requestErrorMessage(failure), '分类已变更，请重新读取');
		assert.equal(requestFailureDiagnostic(failure).traceId, 'trace-business-42');
		assert.ok(failure.message.endsWith(suffix));
	}
	for (const message of ['traceId: trace-business-42', 'traceId 为 trace-business-42，请联系管理员']) {
		const text = requestErrorMessage({ code: 180003, message });
		assert.ok(text.length > 0);
		assert.doesNotMatch(text, /trace.?id|trace-business-42/i);
	}
});

test('error presentation preserves authorization codes and uncertain write classification', () => {
	assert.equal(isUncertainWrite({ code: 'ERR_NETWORK' }), true);
	assert.equal(isUncertainWrite({ code: 180003, httpStatus: 200 }), false);
	assert.equal(isUncertainWrite({ response: { status: 500 } }), false);
	assert.match(requestErrorMessage({ code: 110004, message: '无权执行此操作' }), /无权执行此操作/);
});
