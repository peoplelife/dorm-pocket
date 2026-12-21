import { ElInputNumber } from 'element-plus';
import { defineComponent } from 'vue';

export const InputNumber = defineComponent({
	name: 'InputNumber',
	inheritAttrs: false,
	props: { modelValue: null },
	emits: ['update:modelValue'],
	setup(props, { attrs, slots, emit }) {
		return () => (
			<ElInputNumber
				{...attrs}
				modelValue={props.modelValue}
				onUpdate:modelValue={(value) => emit('update:modelValue', value)}
				v-slots={slots}
			/>
		);
	}
});
