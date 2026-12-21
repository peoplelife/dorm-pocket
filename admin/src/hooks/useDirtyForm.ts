import { computed, onBeforeUnmount, onMounted, ref, type Ref } from 'vue';
import { onBeforeRouteLeave } from 'vue-router';
import { ElMessageBox } from 'element-plus';

export function useDirtyForm(snapshot: () => unknown, saving?: Ref<boolean>) {
	const saved = ref('');
	const ready = ref(false);
	const dirty = computed(() => ready.value && JSON.stringify(snapshot()) !== saved.value);
	const markSaved = () => {
		saved.value = JSON.stringify(snapshot());
		ready.value = true;
	};
	const confirmLeave = async () => {
		if (saving?.value) return false;
		if (!dirty.value) return true;
		try {
			await ElMessageBox.confirm('有尚未保存的修改，确认离开？', '未保存的修改', {
				type: 'warning',
				confirmButtonText: '离开',
				cancelButtonText: '继续编辑'
			});
			return true;
		} catch {
			return false;
		}
	};
	// An invalid identity must reach login even while a write or dirty form is present.
	onBeforeRouteLeave((to) => (to.path === '/login' ? true : confirmLeave()));
	const beforeUnload = (event: BeforeUnloadEvent) => {
		if (dirty.value || saving?.value) {
			event.preventDefault();
			event.returnValue = '';
		}
	};
	onMounted(() => window.addEventListener('beforeunload', beforeUnload));
	onBeforeUnmount(() => window.removeEventListener('beforeunload', beforeUnload));
	return { dirty, markSaved, confirmLeave };
}
