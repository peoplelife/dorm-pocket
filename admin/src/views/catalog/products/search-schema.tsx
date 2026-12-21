import type { TSearchSchema } from '@/components/base/BaseTable';
import type { IGetV1AdminCategoriesRes } from '@/api';

type Category = IGetV1AdminCategoriesRes['list'][number];

interface ProductSearchOptions {
	initialValues: { name: string; categoryId: string; status: string };
	categories: Category[];
	loading: boolean;
	canReadCategories: boolean;
	loadCategories: (name?: string) => void;
}

export const searchSchema = (options: ProductSearchOptions): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '商品名称' },
			fields: [
				{
					prop: 'name',
					type: 'input',
					defaultValue: options.initialValues.name,
					attrs: { 'aria-label': '商品名称', placeholder: '商品名称', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '商品分类' },
			fields: [
				{
					prop: 'categoryId',
					defaultValue: options.initialValues.categoryId,
					type: 'select',
					attrs: {
						'aria-label': '商品分类',
						placeholder: '全部分类',
						clearable: true,
						filterable: true,
						remote: true,
						remoteMethod: options.loadCategories,
						loading: options.loading,
						disabled: !options.canReadCategories,
						options: options.categories.map((category) => ({
							value: category.id,
							label: `${category.name}${category.enabled ? '' : '（停用）'}`
						}))
					}
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '商品状态' },
			fields: [
				{
					prop: 'status',
					defaultValue: options.initialValues.status,
					type: 'select',
					attrs: {
						'aria-label': '商品状态',
						placeholder: '全部状态',
						options: [
							{ value: '', label: '全部状态' },
							{ value: 'draft', label: '草稿' },
							{ value: 'active', label: '上架' },
							{ value: 'inactive', label: '下架' }
						]
					}
				}
			]
		}
	]
});
