import type { TSearchSchema } from '@/components/base/BaseTable';
import { UpLoad } from '@/components/base';
import type { IPostV1AdminCategoriesReq as CategoryWrite } from '@/api';

interface CategoryFormOptions {
	canUpload: boolean;
	saving: boolean;
	writable: boolean;
	onUploading: (value: boolean) => void;
}

export const editSchema = (options: CategoryFormOptions): TSearchSchema<CategoryWrite> => ({
	attrs: { labelPosition: 'top', disabled: options.saving || !options.writable },
	formItems: [
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '分类名称', required: true },
			fields: [{ prop: 'name', type: 'input', attrs: { maxlength: 64 } }]
		},
		{
			col: { span: 24 },
			attrs: { label: '分类图标' },
			fields: [
				{
					prop: 'iconUrl',
					type: 'custom',
					render: (form) => (
						<>
							<UpLoad
								modelValue={form.iconUrl || ''}
								onUpdate:modelValue={(value) => (form.iconUrl = value || null)}
								disabled={!options.canUpload || options.saving || !options.writable}
								onUploading={options.onUploading}
								accept="image/png,image/jpeg,image/webp"
							/>
							<p class="management-muted">PNG、JPEG 或 WebP，最多 5MB</p>
						</>
					)
				}
			]
		},
		{
			col: { xs: 24, sm: 12 },
			attrs: { label: '排序' },
			fields: [{ prop: 'sortOrder', type: 'inputNumber', attrs: { min: 0, max: 2147483647, precision: 0 } }]
		},
		{ col: { xs: 24, sm: 12 }, attrs: { label: '启用' }, fields: [{ prop: 'enabled', type: 'switch' }] }
	]
});
