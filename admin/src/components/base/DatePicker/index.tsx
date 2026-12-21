import { ElDatePicker } from 'element-plus';
import { defineComponent } from 'vue';

export const DatePicker = defineComponent({
	name: 'DatePicker',
	inheritAttrs: false,
	props: { modelValue: null },
	emits: ['update:modelValue'],
	setup(props, { attrs, slots, emit }) {
		return () => (
			<ElDatePicker
				{...attrs}
				modelValue={props.modelValue}
				onUpdate:modelValue={(value) => emit('update:modelValue', value)}
				v-slots={slots}
			/>
		);
	}
});
