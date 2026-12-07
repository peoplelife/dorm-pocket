import { readFile, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const backend = fileURLToPath(new URL('../', import.meta.url));
const sources = [
  'sql/00_database.sql',
  'sql/01_admin_schema.sql',
  'src/main/resources/db/dorm-migration/V1__app_business.sql',
  'sql/02_admin_seed.sql',
  'sql/03_app_seed.sql',
];
let output = '-- 寝口袋完整初始化：仅用于空库。包含23张表、后管基础数据与App联调示例目录。\n'
  + '-- 由 node sql/build-init.mjs 生成；修改源文件后重新生成。\n'
  + '-- 默认管理员及Argon2id密码哈希已包含在基础数据中，登录信息见sql/README.md。\n'
  + '-- 手工导入后保持DORM_MIGRATION_ENABLED=false，详见sql/README.md。\n';
for (const source of sources) {
  const text = (await readFile(path.join(backend, source), 'utf8')).replace(/\r\n/g, '\n');
  output += `\n-- Source: ${source}\n${text.trimEnd()}\n`;
}
const target = path.join(backend, 'sql/init.sql');
if (process.argv.includes('--check')) {
  if (await readFile(target, 'utf8') !== output) {
    throw new Error('sql/init.sql与源文件不同，请运行node sql/build-init.mjs');
  }
  console.log('sql/init.sql与全部源文件一致');
} else {
  await writeFile(target, output, 'utf8');
  console.log('已生成sql/init.sql（23表+后管基础数据+App示例目录及入库流水）');
}
