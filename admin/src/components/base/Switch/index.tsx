import { ElSwitch } from 'element-plus';
import { defineComponent } from 'vue';

export const Switch = defineComponent({
	name: 'BaseSwitch',
	inheritAttrs: false,
	props: { modelValue: null },
	emits: ['update:modelValue'],
	setup(props, { attrs, slots, emit }) {
		return () => (
			<ElSwitch
				{...attrs}
				modelValue={props.modelValue}
				onUpdate:modelValue={(value) => emit('update:modelValue', value)}
				v-slots={slots}
			/>
		);
	}
});
