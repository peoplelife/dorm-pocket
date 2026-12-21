import { ElDrawer } from 'element-plus';
import { defineComponent, type PropType } from 'vue';

export const Drawer = defineComponent({
	inheritAttrs: false,
	props: {
		modelValue: Boolean,
		title: String,
		size: { type: [String, Number], default: '45%' },
		closeDisabled: Boolean,
		showClose: { type: Boolean, default: true },
		closeOnClickModal: { type: Boolean, default: true },
		closeOnPressEscape: { type: Boolean, default: true },
		beforeClose: Function as PropType<() => boolean | void | Promise<boolean | void>>
	},
	emits: ['update:modelValue', 'opened', 'closed'],
	setup(props, { attrs, slots, emit, expose }) {
		const requestClose = async () => {
			if (props.closeDisabled) return;
			if (props.beforeClose && (await props.beforeClose()) === false) return;
			emit('update:modelValue', false);
		};
		expose({ requestClose });
		return () => (
			<ElDrawer
				destroyOnClose
				appendToBody
				{...attrs}
				modelValue={props.modelValue}
				title={props.title}
				size={props.size}
				showClose={!props.closeDisabled && props.showClose}
				closeOnClickModal={!props.closeDisabled && props.closeOnClickModal}
				closeOnPressEscape={!props.closeDisabled && props.closeOnPressEscape}
				beforeClose={requestClose}
				onOpened={() => emit('opened')}
				onClosed={() => emit('closed')}
				v-slots={{ ...slots, footer: slots.footer ? () => slots.footer!({ requestClose }) : undefined }}
			/>
		);
	}
});
