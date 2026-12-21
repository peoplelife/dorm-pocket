import type { TSearchSchema } from '@/components/base/BaseTable';
import { UpLoad } from '@/components/base';
import type { IGetV1AdminCategoriesRes, IGetV1AdminProductsByIdRes as ProductDetail, IPostV1AdminProductsReq } from '@/api';

type Category = IGetV1AdminCategoriesRes['list'][number];

type ProductWrite = Omit<IPostV1AdminProductsReq, 'variants'>;

interface ProductFormOptions {
	busy: boolean;
	writable: boolean;
	canStatus: boolean;
	categoryLoading: boolean;
	canCategory: boolean;
	canUpload: boolean;
	product?: ProductDetail;
	categories: Category[];
	loadCategories: (name?: string) => void;
	onUploading: (value: boolean) => void;
}
export interface ProductForm extends ProductWrite {
	status: 'active' | 'inactive';
}
export interface VariantForm {
	name: string;
	price: string;
	groupPrice: string;
	enabled: boolean;
}

export const productSchema = (options: ProductFormOptions): TSearchSchema<ProductForm> => ({
	attrs: { labelPosition: 'top', disabled: options.busy || !options.writable },
	formItems: [
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '商品名称', required: true },
			fields: [{ prop: 'name', type: 'input', attrs: { 'aria-label': '商品名称', maxlength: 160 } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '所属分类', required: true },
			fields: [
				{
					prop: 'categoryId',
					type: 'select',
					attrs: {
						'aria-label': '所属分类',
						filterable: true,
						remote: true,
						remoteMethod: options.loadCategories,
						loading: options.categoryLoading,
						disabled: !options.canCategory,
						placeholder: '输入名称搜索分类',
						options: [
							...(options.product && !options.categories.some((item) => item.id === options.product!.categoryId)
								? [{ value: options.product.categoryId, label: options.product.categoryName }]
								: []),
							...options.categories.map((category) => ({
								value: category.id,
								label: `${category.name}${category.enabled ? '' : '（已停用）'}`
							}))
						]
					}
				}
			]
		},
		{
			col: { span: 24 },
			attrs: { label: '商品主图' },
			fields: [
				{
					prop: 'coverImageUrl',
					type: 'custom',
					render: (formModel) => (
						<div>
							<UpLoad
								modelValue={formModel.coverImageUrl || ''}
								onUpdate:modelValue={(value) => {
									formModel.coverImageUrl = value || null;
								}}
								disabled={!options.canUpload || !options.writable || options.busy}
								onUploading={options.onUploading}
								accept="image/png,image/jpeg,image/webp"
							/>
							<p class="management-muted">单张主图，PNG、JPEG 或 WebP，最多 5MB。上架前必须上传。</p>
						</div>
					)
				}
			]
		},
		{
			col: { span: 24 },
			attrs: { label: '商品描述' },
			fields: [
				{ prop: 'description', type: 'input', attrs: { 'aria-label': '商品描述', type: 'textarea', rows: 5, maxlength: 5000 } }
			]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '排序' },
			fields: [{ prop: 'sortOrder', type: 'number', attrs: { 'aria-label': '排序', precision: 0, min: 0, max: 2147483647 } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '上架状态' },
			fields: [
				{
					prop: 'status',
					type: 'radio',
					attrs: {
						options: [
							{ label: '上架', value: 'active' },
							{ label: '下架', value: 'inactive' }
						],
						disabled: !options.canStatus || !options.product
					}
				}
			]
		}
	]
});

export const variantSchema = (options: { editing: boolean; saving: boolean; writable: boolean }): TSearchSchema<VariantForm> => {
	const formItems: NonNullable<TSearchSchema<VariantForm>['formItems']> = [
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '规格名称', required: true },
			fields: [{ prop: 'name', type: 'input', attrs: { 'aria-label': '规格名称', maxlength: 100 } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '单买价（元）', required: true },
			fields: [{ prop: 'price', type: 'input', attrs: { 'aria-label': '单买价（元）' } }]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '拼单价（元）' },
			fields: [{ prop: 'groupPrice', type: 'input', attrs: { 'aria-label': '拼单价（元）', placeholder: '留空沿用单买价' } }]
		}
	];
	if (!options.editing)
		formItems.push({
			col: { xs: 24, sm: 12 },
			attrs: { label: '启用' },
			fields: [{ prop: 'enabled', type: 'switch', attrs: { 'aria-label': '启用' } }]
		});
	return { attrs: { labelPosition: 'top', disabled: options.saving || !options.writable }, formItems };
};
