import { ElCol, ElForm, ElFormItem, ElInput, ElInputNumber, ElRow } from 'element-plus';
import { computed, defineComponent, toRefs, ref, watch, type PropType } from 'vue';
import { IconSelect } from '@/components/base/IconSelect';
import { Radio } from '@/components/base/Radio';
import { BaseSelect } from '@/components/base/Select';
import { TreeSelect } from '@/components/base/TreeSelect';
import { UpLoad } from '@/components/base/UpLoad';
import { BASE_COMPONENTS } from '../config';

export const Form = defineComponent({
	props: {
		labelWidth: [String, Number],
		labelPosition: String as PropType<'left' | 'right' | 'top'>,
		disabled: { type: Boolean, default: undefined },
		mode: {
			type: String,
			default: 'edit'
		},
		searchSchema: {
			type: Object,
			default: () => ({})
		},
		modelValue: {
			type: Object,
			default: () => ({})
		}
	},
	emits: ['update:modelValue'],
	setup(props, { expose, emit, slots, attrs: formAttrs }) {
		const { searchSchema, modelValue, mode } = toRefs(props);
		const formRef = ref();
		const localModel = ref({ ...modelValue.value });

		const attrs = computed(() => searchSchema.value.attrs);
		const formItems = computed(() => searchSchema.value.formItems ?? []);

		//渲染组件
		const renderFiled = (field) => {
			const Comp = BASE_COMPONENTS[field.type];
			const prop = field.prop;
			if (mode.value === 'detail') {
				if (field.detailRender) return <div class="w-full">{field.detailRender(localModel.value)}</div>;
				return <div>{localModel.value[prop]}</div>;
			}

			if (field.type === 'custom') return field.render?.(localModel.value);
			if (!Comp) return null;

			return <Comp {...field.attrs} v-model={localModel.value[prop]} />;
		};

		const reset = () => {
			formRef.value.resetFields();
			emit('update:modelValue', { ...localModel.value });
		};
		const getModel = () => {
			return localModel.value;
		};
		const setModel = (model) => {
			localModel.value = { ...model };
		};

		watch(
			() => modelValue.value,
			(value) => {
				const keys = Object.keys(value);
				if (keys.length !== Object.keys(localModel.value).length || keys.some((key) => value[key] !== localModel.value[key]))
					localModel.value = { ...value };
			},
			{ deep: true }
		);
		watch(
			() => localModel.value,
			(newValue) => {
				emit('update:modelValue', { ...newValue });
			},
			{ deep: true }
		);
		expose({ reset, getModel, setModel, validate: () => formRef.value.validate() });
		return () => (
			<ElForm
				{...attrs.value}
				{...formAttrs}
				labelWidth={props.labelWidth ?? attrs.value?.labelWidth}
				labelPosition={props.labelPosition ?? attrs.value?.labelPosition}
				disabled={props.disabled ?? attrs.value?.disabled}
				ref={formRef}
				model={localModel.value}
			>
				{slots.default?.()}
				<ElRow gutter={20}>
					{formItems.value.length > 0 &&
						formItems.value.map((item) => {
							return (
								<ElCol key={item.fields.map((field) => field.prop).join('-')} {...item.col}>
									{item.fields.length > 0 &&
										item.fields.map((field) => {
											return (
												<ElFormItem key={field.prop} {...item.attrs} prop={field.prop}>
													{renderFiled(field)}
												</ElFormItem>
											);
										})}
								</ElCol>
							);
						})}
				</ElRow>
			</ElForm>
		);
	}
});
