import { TableEditor } from '@/components/base';
import type { TableEditorInstance, TActionOption, TEditorOpenContext } from '@/components/base/BaseTable';
import { editSchema } from './edit-schema';
import { detailSections } from './detail-schema';
import { computed, defineComponent, onMounted, reactive, ref } from 'vue';
import {
	ElButton,
	ElDescriptions,
	ElDescriptionsItem,
	ElDivider,
	ElEmpty,
	ElMessage,
	ElMessageBox,
	ElSkeleton
} from 'element-plus';
import { getV1AdminShop as getShopSettings, patchV1AdminShop as updateShopSettings } from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import type { IGetV1AdminShopRes as ShopSettings, IPatchV1AdminShopReq as ShopWrite } from '@/api';

import { requestErrorMessage } from '@/utils/axios';

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

function yuanToCents(value: string, nullable = false): number | null {
	const text = value.trim();
	if (!text && nullable) return null;
	if (!/^\d+(\.\d{1,2})?$/.test(text)) throw new Error('金额须为非负数，最多两位小数');
	const [whole, fraction = ''] = text.split('.');
	const cents = BigInt(whole) * 100n + BigInt(fraction.padEnd(2, '0'));
	if (cents > 2147483647n) throw new Error('金额超出范围（最大21474836.47元）');
	return Number(cents);
}

export default defineComponent({
	name: 'ManagementShopSettings',
	setup() {
		const canRead = usePermission('shop:settings:read');
		const canUpdate = usePermission('shop:settings:update');
		const loading = ref(false);
		const saving = ref(false);
		const editorRef = ref<TableEditorInstance>();
		const loadError = ref('');
		const loaded = ref<ShopSettings>();
		const model = reactive({
			name: '',
			deliveryFee: '',
			freeDeliveryThreshold: '',
			etaMinMinutes: 0,
			etaMaxMinutes: 0,
			paymentTimeoutMinutes: 0,
			groupMinMembers: 2,
			groupMaxMembers: 2,
			groupDurationMinutes: 0,
			supportContact: '',
			userAgreementUrl: '',
			privacyPolicyUrl: '',
			accountClosureUrl: ''
		});
		const { dirty, markSaved, confirmLeave } = useDirtyForm(() => model, saving);
		function apply(data: ShopSettings) {
			loaded.value = data;
			Object.assign(model, {
				name: data.name,
				deliveryFee: centsToYuan(data.deliveryFeeCents),
				freeDeliveryThreshold: centsToYuan(data.freeDeliveryThresholdCents),
				etaMinMinutes: data.etaMinMinutes,
				etaMaxMinutes: data.etaMaxMinutes,
				paymentTimeoutMinutes: data.paymentTimeoutMinutes,
				groupMinMembers: data.groupMinMembers,
				groupMaxMembers: data.groupMaxMembers,
				groupDurationMinutes: data.groupDurationMinutes,
				supportContact: data.supportContact || '',
				userAgreementUrl: data.userAgreementUrl || '',
				privacyPolicyUrl: data.privacyPolicyUrl || '',
				accountClosureUrl: data.accountClosureUrl || ''
			});
			markSaved();
		}
		async function load() {
			if (!canRead.value) return;
			loading.value = true;
			loadError.value = '';
			try {
				apply(await getShopSettings());
			} catch (cause) {
				loadError.value = requestErrorMessage(cause);
			} finally {
				loading.value = false;
			}
		}
		async function save() {
			if (saving.value || !canUpdate.value || !loaded.value) return;
			let body: ShopWrite;
			try {
				if (!model.name.trim()) throw new Error('请填写店铺名称');
				if (model.etaMaxMinutes < model.etaMinMinutes) throw new Error('预计送达最大分钟不能小于最小值');
				if (model.groupMaxMembers < model.groupMinMembers) throw new Error('拼单人数上限不能小于下限');
				for (const key of [
					'etaMinMinutes',
					'etaMaxMinutes',
					'paymentTimeoutMinutes',
					'groupMinMembers',
					'groupMaxMembers',
					'groupDurationMinutes'
				] as const) {
					if (
						!Number.isSafeInteger(model[key]) ||
						model[key] < (key.startsWith('eta') ? 0 : key.startsWith('group') && key.endsWith('Members') ? 2 : 1)
					)
						throw new Error('时限、分钟和人数须填写有效整数');
				}
				for (const key of ['userAgreementUrl', 'privacyPolicyUrl', 'accountClosureUrl'] as const) {
					if (model[key] && !/^https?:\/\//i.test(model[key])) throw new Error('政策链接须使用有效的 http 或 https 地址');
				}
				body = {
					name: model.name.trim(),
					deliveryFeeCents: yuanToCents(model.deliveryFee)!,
					freeDeliveryThresholdCents: yuanToCents(model.freeDeliveryThreshold, true),
					etaMinMinutes: model.etaMinMinutes,
					etaMaxMinutes: model.etaMaxMinutes,
					paymentTimeoutMinutes: model.paymentTimeoutMinutes,
					groupMinMembers: model.groupMinMembers,
					groupMaxMembers: model.groupMaxMembers,
					groupDurationMinutes: model.groupDurationMinutes,
					supportContact: model.supportContact.trim() || null,
					userAgreementUrl: model.userAgreementUrl.trim() || null,
					privacyPolicyUrl: model.privacyPolicyUrl.trim() || null,
					accountClosureUrl: model.accountClosureUrl.trim() || null,
					expectedUpdatedAt: loaded.value.updatedAt
				};
			} catch (cause) {
				ElMessage.error((cause as Error).message);
				return;
			}
			saving.value = true;
			try {
				apply(await updateShopSettings(body));
				editorRef.value?.close();
				ElMessage.success('店铺配置已保存');
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				saving.value = false;
			}
		}
		async function reload() {
			if (saving.value || loading.value) return;
			if (dirty.value) {
				try {
					await ElMessageBox.confirm('重新读取会放弃未保存的配置，确认重新读取？', '重新读取配置', {
						confirmButtonText: '重新读取',
						cancelButtonText: '继续编辑'
					});
				} catch {
					return;
				}
			}
			await load();
		}
		function edit() {
			if (!loaded.value || !canUpdate.value) return;
			editorRef.value?.openEdit(loaded.value);
		}
		function beforeOpen({ row }: TEditorOpenContext<ShopSettings>) {
			apply(row!);
		}
		async function beforeClose() {
			if (!(await confirmLeave())) return false;
			if (loaded.value) apply(loaded.value);
			return true;
		}
		onMounted(load);
		const shopSchema = computed(() => {
			const schema = editSchema({ saving: saving.value, writable: canUpdate.value });
			return { ...schema, attrs: { ...schema.attrs, class: 'management-form' } };
		});
		const editActions = computed<TActionOption[]>(() => [
			{ text: '取消', handle: (exposes) => exposes.onClose(), buttonProps: { disabled: saving.value } },
			...(canUpdate.value
				? [
						{
							text: '保存配置',
							handle: (exposes) => exposes.onSubmit(),
							buttonProps: { type: 'primary' as const, loading: saving.value, disabled: !dirty.value }
						}
					]
				: [])
		]);
		return () => (
			<section class="management-page">
				<div class="management-actions management-page-actions">
					<ElButton disabled={saving.value || loading.value} onClick={reload}>
						重新读取配置
					</ElButton>
					{canUpdate.value && (
						<ElButton type="primary" disabled={!loaded.value || loading.value || !!loadError.value} onClick={edit}>
							编辑配置
						</ElButton>
					)}
				</div>
				{!canRead.value ? (
					<ElEmpty description="暂无查看权限" />
				) : loading.value ? (
					<ElSkeleton rows={10} animated />
				) : loadError.value ? (
					<ElEmpty description="暂无数据" />
				) : (
					loaded.value && (
						<>
							{detailSections(loaded.value).map((section) => (
								<section key={section.title}>
									<ElDivider contentPosition="center">{section.title}</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{section.items.map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</section>
							))}
							<TableEditor
								ref={editorRef}
								canAdd={false}
								canEdit={canUpdate.value}
								editSchema={shopSchema.value}
								editModel={model}
								onUpdate:editModel={(value) => Object.assign(model, value)}
								editActions={editActions.value}
								drawerWidth="min(760px, 94vw)"
								drawerProps={{ title: '编辑店铺配置', closeDisabled: saving.value, closeOnPressEscape: true }}
								beforeOpen={beforeOpen}
								beforeClose={beforeClose}
								onEdit={save}
							/>
						</>
					)
				)}
			</section>
		);
	}
});
