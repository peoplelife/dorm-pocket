import { ElCheckbox } from 'element-plus';
import { defineComponent } from 'vue';

export const Checkbox = defineComponent({
	name: 'Checkbox',
	inheritAttrs: false,
	props: { modelValue: null },
	emits: ['update:modelValue'],
	setup(props, { attrs, slots, emit }) {
		return () => (
			<ElCheckbox
				{...attrs}
				modelValue={props.modelValue}
				onUpdate:modelValue={(value) => emit('update:modelValue', value)}
				v-slots={slots}
			/>
		);
	}
});
