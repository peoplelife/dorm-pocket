import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';

async function mount(page, example) {
	await page.route('**/component-fixture', (route) =>
		route.fulfill({
			contentType: 'text/html',
			body: '<html><body><div id="fixture"></div></body></html>'
		})
	);
	await page.goto('/component-fixture');
	await page.evaluate(async (source) => {
		const vue = await import('/node_modules/.vite/deps/vue.js');
		const element = await import('/node_modules/.vite/deps/element-plus.js');
		const { BaseTable, TableEditor } = await import('/src/components/base/BaseTable/index.tsx');
		const { Form } = await import('/src/components/base/Form/index.tsx');
		const { BaseSelect } = await import('/src/components/base/Select/index.tsx');
		// Match the versioned dependency URL used by the real store, avoiding a second Pinia instance.
		const storeSource = await (await fetch('/src/stores/modules/global.ts')).text();
		const piniaPath = storeSource.match(/from\s*["']([^"']*\/pinia\.js[^"']*)["']/)[1];
		const { createPinia, setActivePinia } = await import(piniaPath);
		const component = new Function('vue', 'element', 'BaseTable', 'Form', 'BaseSelect', 'TableEditor', source)(
			vue,
			element,
			BaseTable,
			Form,
			BaseSelect,
			TableEditor
		);
		const pinia = createPinia();
		setActivePinia(pinia);
		vue.createApp(component).use(pinia).use(element.default).mount('#fixture');
	}, example);
}

test('Form renders external reloads and shared date/number/switch/checkbox fields without losing edits', async ({ page }) => {
	await mount(
		page,
		`return { setup() {
    const model = vue.ref({ name:'原资料', enabled:false, dates:null, createdAt:'', quantity:1, confirmed:false });
    const schema = { formItems:[
      { col:{span:24}, attrs:{label:'名称'}, fields:[{prop:'name',type:'input',attrs:{'aria-label':'名称'}}] },
      { col:{span:24}, attrs:{label:'启用'}, fields:[{prop:'enabled',type:'switch'}] },
      { col:{span:24}, fields:[{prop:'dates',type:'date',attrs:{type:'datetimerange',startPlaceholder:'开始时间',endPlaceholder:'结束时间'}}] },
      { col:{span:24}, attrs:{label:'日期时间'}, fields:[{prop:'createdAt',type:'date',attrs:{type:'datetime',placeholder:'选择时间',valueFormat:'YYYY-MM-DDTHH:mm'}}] },
      { col:{span:24}, attrs:{label:'数量'}, fields:[{prop:'quantity',type:'number',attrs:{'aria-label':'数量'}}] },
      { col:{span:24}, fields:[{prop:'confirmed',type:'checkbox',attrs:{label:'确认操作'}}] }
    ] };
    return () => vue.h('div',[
      vue.h(element.ElButton,{onClick:()=>model.value={name:'重新读取的资料',enabled:true,dates:null,createdAt:'',quantity:1,confirmed:false}},()=> '重新读取'),
      vue.h(Form,{searchSchema:schema,modelValue:model.value,'onUpdate:modelValue':v=>model.value=v}),
      vue.h('output',JSON.stringify(model.value))
    ]);
  } };`
	);
	await expect(page.getByRole('textbox', { name: '名称', exact: true })).toHaveValue('原资料');
	await page.getByRole('button', { name: '重新读取', exact: true }).click();
	await expect(page.getByRole('textbox', { name: '名称', exact: true })).toHaveValue('重新读取的资料');
	await page.getByRole('textbox', { name: '名称', exact: true }).fill('新编辑');
	await expect(page.locator('output')).toContainText('新编辑');
	await expect(page.getByRole('switch')).toHaveAttribute('aria-checked', 'true');
	await expect(page.getByPlaceholder('开始时间')).toBeVisible();
	await page.getByRole('switch').click();
	await page.getByPlaceholder('选择时间').fill('2026-12-17 09:30:00');
	await page.getByPlaceholder('选择时间').press('Enter');
	await page.getByRole('spinbutton', { name: '数量', exact: true }).fill('3');
	await page.getByRole('spinbutton', { name: '数量', exact: true }).press('Tab');
	await page.getByRole('checkbox', { name: '确认操作', exact: true }).check();
	await expect(page.locator('output')).toContainText('"enabled":false');
	await expect(page.locator('output')).toContainText('"createdAt":"2026-12-17T09:30"');
	await expect(page.locator('output')).toContainText('"quantity":3');
	await expect(page.locator('output')).toContainText('"confirmed":true');
});

test('BaseSelect updates async options and live disabled state', async ({ page }) => {
	await mount(
		page,
		`return { setup() {
    const options=vue.ref([]),disabled=vue.ref(false);
    return ()=>vue.h('div',[
      vue.h(element.ElButton,{onClick:()=>options.value=[{value:'42',label:'新分类'}]},()=> '加载选项'),
      vue.h(element.ElButton,{onClick:()=>disabled.value=true},()=> '撤销权限'),
      vue.h(BaseSelect,{options:options.value,disabled:disabled.value,modelValue:'','aria-label':'动态分类'})
    ]);
  } };`
	);
	await page.getByRole('button', { name: '加载选项', exact: true }).click();
	await page.getByRole('combobox', { name: '动态分类' }).click();
	await expect(page.getByRole('option', { name: '新分类', exact: true })).toBeVisible();
	await page.getByRole('option', { name: '新分类', exact: true }).click();
	await page.getByRole('button', { name: '撤销权限', exact: true }).click();
	await expect(page.locator('.el-select__wrapper')).toHaveClass(/is-disabled/);
});

test('Form detail mode only uses explicit detailRender for custom readonly sections', async ({ page }) => {
	await mount(
		page,
		`return { setup() {
    return () => vue.h(Form,{ mode:'detail', modelValue:{note:'已保存的说明'}, searchSchema:{formItems:[
      {col:{span:24},attrs:{label:'说明'},fields:[{prop:'note',type:'custom',render:()=>vue.h(element.ElInput,{'aria-label':'编辑说明'})}]},
      {col:{span:24},fields:[{prop:'summary',type:'custom',
        render:()=>vue.h(element.ElInput,{'aria-label':'编辑分区'}),
        detailRender:model=>vue.h('section',{'aria-label':'只读分区'},'事实：'+model.note)}]}
    ]}});
  } };`
	);
	await expect(page.getByRole('textbox', { name: '编辑说明' })).toHaveCount(0);
	await expect(page.getByRole('textbox', { name: '编辑分区' })).toHaveCount(0);
	await expect(page.getByRole('region', { name: '只读分区', exact: true })).toHaveText('事实：已保存的说明');
	await expect(page.locator('#fixture')).toContainText('已保存的说明');
});

test('BaseTable fetch configuration owns initial filters, pagination, search, reset and refresh', async ({ page }) => {
	await mount(
		page,
		`return { setup() {
    const table=vue.ref(),query=vue.ref({});
    return ()=>vue.h('div',[
      vue.h(element.ElButton,{onClick:()=>table.value.refresh()},()=> '刷新列表'),
      vue.h(BaseTable,{ref:table,rowKey:'id',tableActions:[],
        searchSchema:{formItems:[
          {attrs:{label:'名称'},fields:[{prop:'name',type:'input',defaultValue:'初始条件',attrs:{'aria-label':'名称'}}]},
          {attrs:{label:'时间范围'},fields:[{prop:'dates',type:'date',attrs:{type:'datetimerange'},
            defaultValue:[new Date('2026-12-16T00:00:00Z'),new Date('2026-12-17T02:00:00Z')],
            transform:value=>({createdFrom:value[0].toISOString(),createdTo:value[1].toISOString()})}]}
        ]},
        tableConfig:()=>({fetch:{api:async params=>{query.value={...params};return {list:[{id:'9007199254740993',name:'库存记录'}],pagination:{total:45}}}},
          pagination:{currentPage:2,pageSize:10,pageSizes:[10,20,50],layout:'total, sizes, prev, pager, next',paginationParams:{requestBeginPage:1,pageKey:'page',sizeKey:'pageSize'}}})},
        {default:()=>vue.h(element.ElTableColumn,{prop:'name',label:'名称'})}),
      vue.h('output',JSON.stringify(query.value))
    ]);
  } };`
	);
	await expect(page.getByRole('cell', { name: '库存记录', exact: true })).toBeVisible();
	await expect(page.locator('output')).toHaveText(
		'{"name":"初始条件","createdFrom":"2026-12-16T00:00:00.000Z","createdTo":"2026-12-17T02:00:00.000Z","page":2,"pageSize":10}'
	);
	await page.locator('.el-pager').getByText('3', { exact: true }).click();
	await expect(page.locator('output')).toContainText('"page":3');
	await page.getByRole('textbox', { name: '名称', exact: true }).fill('新条件');
	await page.getByRole('button', { name: '搜索', exact: true }).click();
	await expect(page.locator('output')).toHaveText(
		'{"name":"新条件","createdFrom":"2026-12-16T00:00:00.000Z","createdTo":"2026-12-17T02:00:00.000Z","page":1,"pageSize":10}'
	);
	await page.getByRole('textbox', { name: '名称', exact: true }).fill('未查询条件');
	await page.getByRole('button', { name: '刷新列表', exact: true }).click();
	await expect(page.locator('output')).toHaveText(
		'{"name":"新条件","createdFrom":"2026-12-16T00:00:00.000Z","createdTo":"2026-12-17T02:00:00.000Z","page":1,"pageSize":10}'
	);
	await page.getByRole('button', { name: '重置', exact: true }).click();
	await expect(page.getByRole('textbox', { name: '名称', exact: true })).toHaveValue('');
	await expect(page.locator('output')).toHaveText('{"page":1,"pageSize":10}');
	await expect(page.getByRole('cell', { name: '库存记录', exact: true })).toBeVisible();
	await expect(page.getByRole('button', { name: '新增', exact: true })).toHaveCount(0);
});

test('BaseTable uses caller-supplied search text and independent display configuration', async ({ page }) => {
	await mount(
		page,
		`return { setup() {
    const visible=vue.ref(true);
    return ()=>vue.h('div',[
      vue.h(element.ElButton,{onClick:()=>visible.value=false},()=> '隐藏筛选'),
      vue.h(BaseTable,{rowKey:'id',tableActions:[],showSearch:visible.value,showPagination:false,
        searchText:'检索记录',searchSchema:{formItems:[{col:{span:24},attrs:{label:'任意条件'},fields:[{prop:'term',type:'input'}]}]},
        tableConfig:()=>({attrs:{emptyText:'调用方指定的空态'},pagination:{pageSize:20,paginationParams:{requestBeginPage:1,pageKey:'page',sizeKey:'pageSize'}}})})
    ]);
  } };`
	);
	await expect(page.getByRole('button', { name: '检索记录', exact: true })).toBeVisible();
	await expect(page.locator('.el-pagination')).toHaveCount(0);
	await expect(page.locator('.el-table__empty-text')).toHaveText('调用方指定的空态');
	await page.getByRole('button', { name: '隐藏筛选', exact: true }).click();
	await expect(page.getByRole('button', { name: '检索记录', exact: true })).toHaveCount(0);
});

test('standalone TableEditor selects independent schemas, preserves callback refs and suppresses detail submission', async ({
	page
}) => {
	await mount(
		page,
		`return { setup() {
    const editor=vue.ref(),attempts=vue.ref(0),saved=vue.ref({}),events=vue.ref([]);
    const schema=(label,prop)=>({formItems:[{col:{span:24},attrs:{label},fields:[
      {prop,type:'input',defaultValue:'新增默认',attrs:{'aria-label':label}}
    ]}]});
    const save=api=>{
      saved.value={mode:api.mode.value,raw:vue.isRef(api.editViewRef)&&vue.isRef(api.drawerVisible),model:api.editViewRef.value.getModel()};
      api.drawerVisible.value=false;
    };
    const blocked=async rejected=>{
      await editor.value.openView(rejected?{rejected:true}:{blocked:true});
      attempts.value++;
    };
    return ()=>vue.h('div',[
      vue.h(element.ElButton,{onClick:()=>blocked(false)},()=> '拒绝打开'),
      vue.h(element.ElButton,{onClick:()=>blocked(true)},()=> '读取失败'),
      vue.h(element.ElButton,{onClick:()=>editor.value.openAdd()},()=> '打开新增'),
      vue.h(element.ElButton,{onClick:()=>editor.value.openEdit({editNote:'编辑资料'})},()=> '打开编辑'),
      vue.h(element.ElButton,{onClick:()=>editor.value.openView({detailNote:'只读资料'})},()=> '查看详情'),
      vue.h(TableEditor,{ref:editor,addSchema:schema('新增字段','addNote'),editSchema:schema('编辑字段','editNote'),
        detailSchema:schema('详情字段','detailNote'),editViewSchema:schema('旧字段','legacy'),
        detailActions:['close','submit'],beforeOpen:async ({row})=>{
          await Promise.resolve();
          if(row?.blocked)return false;
          if(row?.rejected)throw new Error('读取失败');
        },onAdd:save,onEdit:save,onOpen:({mode})=>events.value.push('open:'+mode),
        onClosed:({mode})=>events.value.push('closed:'+mode)}),
      vue.h('output',{'data-testid':'attempts'},String(attempts.value)),
      vue.h('output',{'data-testid':'saved'},JSON.stringify(saved.value)),
      vue.h('output',{'data-testid':'events'},events.value.join(','))
    ]);
  } };`
	);
	await page.getByRole('button', { name: '拒绝打开', exact: true }).click();
	await expect(page.getByTestId('attempts')).toHaveText('1');
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await page.getByRole('button', { name: '读取失败', exact: true }).click();
	await expect(page.getByTestId('attempts')).toHaveText('2');
	await expect(page.getByRole('dialog')).toHaveCount(0);

	await page.getByRole('button', { name: '打开新增', exact: true }).click();
	await expect(page.getByRole('textbox', { name: '新增字段', exact: true })).toHaveValue('新增默认');
	await expect(page.getByRole('textbox', { name: '旧字段', exact: true })).toHaveCount(0);
	await page.getByRole('textbox', { name: '新增字段', exact: true }).fill('录入新增');
	await page.getByRole('button', { name: '提交', exact: true }).click();
	await expect(page.getByTestId('saved')).toHaveText('{"mode":"add","raw":true,"model":{"addNote":"录入新增"}}');
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await expect(page.getByTestId('events')).toContainText('closed:add');

	await page.getByRole('button', { name: '打开编辑', exact: true }).click();
	await expect(page.getByRole('textbox', { name: '编辑字段', exact: true })).toHaveValue('编辑资料');
	await expect(page.getByRole('textbox', { name: '新增字段', exact: true })).toHaveCount(0);
	await page.getByRole('textbox', { name: '编辑字段', exact: true }).fill('修改资料');
	await page.getByRole('button', { name: '提交', exact: true }).click();
	await expect(page.getByTestId('saved')).toHaveText('{"mode":"edit","raw":true,"model":{"editNote":"修改资料"}}');
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await expect(page.getByTestId('events')).toContainText('closed:edit');

	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page.getByRole('dialog')).toContainText('详情字段');
	await expect(page.getByRole('dialog')).toContainText('只读资料');
	await expect(page.getByRole('dialog').getByRole('textbox')).toHaveCount(0);
	await expect(page.getByRole('button', { name: '提交', exact: true })).toHaveCount(0);
	await page.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await expect(page.getByTestId('events')).toHaveText('open:add,closed:add,open:edit,closed:edit,open:detail,closed:detail');
});
