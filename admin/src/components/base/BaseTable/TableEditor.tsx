import { computed, defineComponent, ref, watch, type ExtractPropTypes, type PropType } from 'vue';
import { ElButton } from 'element-plus';
import { Drawer } from '@/components/base/Drawer';
import { Form } from '@/components/base/Form';
import { isString } from '@/utils/is';
import type { TActionOption, TDrawerActions, TEditorOpenContext, TSearchSchema } from './index';

export const tableEditorProps = {
	editViewSchema: {
		type: Object as PropType<TSearchSchema<any>>,
		default: () => ({})
	},
	addSchema: Object as PropType<TSearchSchema<any>>,
	editSchema: Object as PropType<TSearchSchema<any>>,
	detailSchema: Object as PropType<TSearchSchema<any>>,
	editModel: Object as PropType<Record<string, any>>,
	drawerWidth: { type: [Number, String], default: '45%' },
	drawerProps: {
		type: Object as PropType<Partial<Omit<ExtractPropTypes<typeof Drawer.props>, 'modelValue'>>>,
		default: () => ({})
	},
	beforeOpen: Function as PropType<(context: TEditorOpenContext) => boolean | void | Promise<boolean | void>>,
	beforeClose: Function as PropType<(context: TEditorOpenContext) => boolean | void | Promise<boolean | void>>,
	addActions: {
		type: Array as PropType<(TActionOption | TDrawerActions)[]>,
		default: () => ['close', 'submit']
	},
	editActions: {
		type: Array as PropType<(TActionOption | TDrawerActions)[]>,
		default: () => ['close', 'submit']
	},
	detailActions: {
		type: Array as PropType<(TActionOption | TDrawerActions)[]>,
		default: () => ['close']
	},
	canAdd: { type: Boolean, default: true },
	canEdit: { type: Boolean, default: true }
};

export const tableEditorEmits = ['add', 'edit', 'update:editModel', 'open', 'opened', 'close', 'closed'] as const;
type TableEditorEmit = (event: (typeof tableEditorEmits)[number], ...args: any[]) => void;
type TableEditorProps = ExtractPropTypes<typeof tableEditorProps>;

/** Shared controller keeps the table's existing callback API backed by the editor's actual refs. */
export function useTableEditor(props: TableEditorProps, emit: TableEditorEmit) {
	const editViewRef = ref();
	const drawerRef = ref();
	const opening = ref(false);
	const submitLoading = ref(false);
	const mode = ref<TEditorOpenContext['mode']>('edit');
	const row = ref<any>({});
	const drawerVisible = ref(false);
	const title = computed(() => (mode.value === 'add' ? '新增' : mode.value === 'edit' ? '编辑' : '详情'));
	const schema = computed(() => props[`${mode.value}Schema`] ?? props.editViewSchema);
	const canSubmit = computed(() => mode.value !== 'detail' && (mode.value === 'edit' ? props.canEdit : props.canAdd));
	const createEditFormModel = () => {
		const model: Record<PropertyKey, any> = {};
		for (const item of schema.value.formItems ?? []) {
			for (const field of item.fields) model[field.prop] = field.defaultValue ?? '';
		}
		return model;
	};
	const internalEditModel = ref(createEditFormModel());
	const editFormModel = computed({
		get: () => props.editModel ?? internalEditModel.value,
		set: (value) => {
			if (props.editModel === undefined) internalEditModel.value = value;
			else emit('update:editModel', value);
		}
	});
	const context = (): TEditorOpenContext => ({ mode: mode.value, row: row.value });
	watch(drawerVisible, (visible, wasVisible) => {
		if (wasVisible && !visible) emit('close', context());
	});
	const setSubmitLoading = (loading: boolean) => {
		submitLoading.value = loading;
	};
	const openDrawer = async (next: TEditorOpenContext) => {
		if (opening.value) return;
		if (next.mode === 'add' && (!props.canAdd || submitLoading.value)) return;
		if (next.mode === 'edit' && (!props.canEdit || submitLoading.value)) return;
		opening.value = true;
		try {
			if (props.beforeOpen && (await props.beforeOpen(next)) === false) return;
			mode.value = next.mode;
			row.value = next.row;
			if (props.editModel === undefined) editFormModel.value = next.mode === 'add' ? createEditFormModel() : { ...next.row };
			drawerVisible.value = true;
			emit('open', next);
		} catch {
			// 打开前的请求失败由统一请求层提示，抽屉保持关闭。
		} finally {
			opening.value = false;
		}
	};
	const openAdd = () => openDrawer({ mode: 'add' });
	const openEdit = (row: any) => openDrawer({ mode: 'edit', row });
	const openView = (row: any) => openDrawer({ mode: 'detail', row });
	const close = () => {
		drawerVisible.value = false;
	};
	const onClose = () => drawerRef.value.requestClose();
	const onSubmit = () => {
		if (!canSubmit.value || submitLoading.value) return;
		emit(mode.value === 'edit' ? 'edit' : 'add', exposes, setSubmitLoading);
	};
	const exposes = {
		editViewRef,
		editFormModel,
		drawerVisible,
		row,
		mode,
		openAdd,
		openEdit,
		openView,
		close,
		onClose,
		onSubmit
	};
	return { exposes, drawerRef, opening, submitLoading, title, schema, canSubmit, context };
}

type TableEditorController = ReturnType<typeof useTableEditor>;
export interface TableEditorInstance {
	openAdd(): Promise<void>;
	openEdit(row: any): Promise<void>;
	openView(row: any): Promise<void>;
	close(): void;
	onClose(): Promise<void>;
	onSubmit(): void;
}

export const TableEditor = defineComponent({
	props: {
		...tableEditorProps,
		controller: Object as PropType<TableEditorController>
	},
	emits: [...tableEditorEmits],
	setup(props, { emit, expose, slots }) {
		const editor = props.controller ?? useTableEditor(props, emit);
		const { exposes, drawerRef, title, schema, canSubmit, submitLoading, context } = editor;
		const { mode, drawerVisible, editViewRef, editFormModel, onClose, onSubmit } = exposes;
		expose(exposes);
		const actions = computed(() =>
			mode.value === 'detail' ? props.detailActions : mode.value === 'edit' ? props.editActions : props.addActions
		);
		return () => (
			<Drawer
				ref={drawerRef}
				title={title.value}
				size={props.drawerWidth}
				closeOnPressEscape={false}
				{...props.drawerProps}
				beforeClose={() => (props.beforeClose ? props.beforeClose(context()) : props.drawerProps.beforeClose?.())}
				v-model={drawerVisible.value}
				onOpened={() => emit('opened', context())}
				onClosed={() => emit('closed', context())}
				v-slots={{
					footer: () => (
						<div class="flex justify-end">
							{actions.value.map((item, index) => {
								if (item === 'close')
									return (
										<ElButton key={index} onClick={onClose}>
											关闭
										</ElButton>
									);
								if (item === 'submit')
									return canSubmit.value ? (
										<ElButton key={index} type="primary" loading={submitLoading.value} onClick={onSubmit}>
											提交
										</ElButton>
									) : null;
								if (isString(item)) return null;
								return (
									<ElButton key={index} {...item.buttonProps} onClick={() => item.handle?.(exposes)}>
										{item.text}
									</ElButton>
								);
							})}
						</div>
					),
					default: () => (
						<>
							{slots.editorBefore?.(exposes)}
							{slots[mode.value] ? (
								slots[mode.value]!(exposes)
							) : (
								<Form
									mode={canSubmit.value ? mode.value : 'detail'}
									searchSchema={schema.value}
									ref={editViewRef}
									v-model={editFormModel.value}
								/>
							)}
							{slots.editAfter?.(exposes)}
						</>
					)
				}}
			/>
		);
	}
});
