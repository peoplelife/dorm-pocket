import { editSchema } from './edit-schema';
import { tableConfig, verificationTableConfig } from './table-schema';
import { searchSchema } from './search-schema';
import { computed, defineComponent, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';
import { ElAlert, ElButton, ElMessage, ElMessageBox } from 'element-plus';
import { BaseTable } from '@/components/base';
import type { BaseTableInstance, TActionOption, TEditorOpenContext } from '@/components/base/BaseTable';
import {
	postV1AdminInventoryAdjustments as adjustInventory,
	getV1AdminInventoryVariants as listInventory,
	getV1AdminStockMovements as listMovements
} from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useDirtyForm } from '@/hooks/useDirtyForm';
import type { IGetV1AdminInventoryVariantsRes, IGetV1AdminStockMovementsRes } from '@/api';

type InventoryBalance = IGetV1AdminInventoryVariantsRes['list'][number];

type StockMovement = IGetV1AdminStockMovementsRes['list'][number];

function buildStockAdjustment(
	balance: Pick<InventoryBalance, 'variantId' | 'onHandQuantity' | 'reservedQuantity'>,
	kind: 'restock' | 'adjust',
	value: number,
	reason: string
) {
	if (!Number.isSafeInteger(value) || value < 0 || (kind === 'restock' && value === 0))
		throw new Error('数量须为有效整数，补货量必须大于0');
	if (!reason.trim()) throw new Error('请填写调整原因');
	if (reason.trim().length > 240) throw new Error('调整原因最多240字');
	const target = kind === 'restock' ? balance.onHandQuantity + value : value;
	if (!Number.isSafeInteger(target) || target > 2147483647) throw new Error('目标实存超出范围');
	if (target < balance.reservedQuantity) throw new Error('目标实存不能低于已占用库存');
	return {
		variantId: balance.variantId,
		expectedOnHandQuantity: balance.onHandQuantity,
		targetOnHandQuantity: target,
		kind,
		reason: reason.trim()
	};
}

export default defineComponent({
	name: 'ManagementInventory',
	setup() {
		const route = useRoute();
		const canRead = usePermission('inventory:stock:read');
		const canAdjust = usePermission('inventory:stock:adjust');
		const canMovements = usePermission('inventory:movement:read');
		const initialSearch = {
			productId: String(route.query.productId || ''),
			soldOut: String(route.query.soldOut || '')
		};
		const table = ref<BaseTableInstance>();
		const selected = ref<InventoryBalance>();
		const open = ref(false);
		const saving = ref(false);
		const verifying = ref(false);
		const uncertain = ref(false);
		const verifiedBalance = ref<InventoryBalance>();
		const verifiedMovements = ref<StockMovement[]>([]);
		const verificationComplete = ref(false);
		const input = reactive({ kind: 'restock' as 'restock' | 'adjust', quantity: undefined as number | undefined, reason: '' });
		const adjustmentSchema = computed(() => {
			const schema = editSchema(input.kind);
			return { ...schema, attrs: { ...schema.attrs, disabled: saving.value || uncertain.value || !canAdjust.value } };
		});
		const { dirty, markSaved } = useDirtyForm(() => (open.value ? input : null), saving);
		const target = computed(() =>
			selected.value && input.quantity != null
				? input.kind === 'restock'
					? selected.value.onHandQuantity + input.quantity
					: input.quantity
				: null
		);
		function beforeOpen({ row }: TEditorOpenContext<InventoryBalance>) {
			selected.value = { ...row! };
			Object.assign(input, { kind: 'restock', quantity: undefined, reason: '' });
			uncertain.value = false;
			verifiedBalance.value = undefined;
			verifiedMovements.value = [];
			verificationComplete.value = false;
		}
		async function close(): Promise<boolean> {
			if (saving.value || verifying.value) return false;
			if (dirty.value || uncertain.value) {
				try {
					await ElMessageBox.confirm(
						uncertain.value ? '本次提交结果尚需核对。关闭会保留真实库存与流水，确认关闭？' : '有尚未提交的库存调整，确认放弃？',
						'确认关闭',
						{ confirmButtonText: '关闭', cancelButtonText: '继续核对' }
					);
				} catch {
					return false;
				}
			}
			return true;
		}
		function onOpen() {
			open.value = true;
			markSaved();
		}
		function onClosed() {
			open.value = false;
			markSaved();
		}
		async function verify() {
			if (!selected.value || verifying.value) return;
			verifying.value = true;
			verifiedBalance.value = undefined;
			verifiedMovements.value = [];
			verificationComplete.value = false;
			try {
				const balances = await listInventory({ variantId: selected.value.variantId, page: '1', pageSize: '20' });
				const found = balances.list.find((row) => row.variantId === selected.value!.variantId);
				if (!found) {
					ElMessage.error('无法找到原规格');
					return;
				}
				verifiedBalance.value = found;
				if (canMovements.value)
					verifiedMovements.value = (
						await listMovements({ variantId: selected.value.variantId, page: '1', pageSize: '20' })
					).list;
				verificationComplete.value = canMovements.value;
				await table.value?.refresh();
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
			} finally {
				verifying.value = false;
			}
		}
		async function submit() {
			if (!selected.value || saving.value || uncertain.value || !canAdjust.value) return;
			let body;
			try {
				body = buildStockAdjustment(selected.value, input.kind, input.quantity as number, input.reason);
			} catch (cause) {
				ElMessage.error((cause as Error).message);
				return;
			}
			try {
				await ElMessageBox.confirm(
					`${selected.value.productName} / ${selected.value.variantName}：实存 ${body.expectedOnHandQuantity} → ${body.targetOnHandQuantity}，差额 ${body.targetOnHandQuantity - body.expectedOnHandQuantity}。原因：${body.reason}`,
					'确认库存调整',
					{ type: 'warning', confirmButtonText: '确认调整', cancelButtonText: '返回检查' }
				);
			} catch {
				return;
			}
			if (saving.value || !canAdjust.value) return;
			saving.value = true;
			try {
				const result = await adjustInventory(body);
				ElMessage[result.status === 'applied' ? 'success' : 'info'](
					result.status === 'applied' ? '库存已调整' : '当前无需变化；这不证明此前请求成功'
				);
				table.value?.close();
				markSaved();
				await table.value?.refresh();
			} catch (cause) {
				// 接口错误由统一请求层提示，保留当前输入。
				// A transport failure never causes a replay. The user inspects the real ledger first.
				uncertain.value = true;
				await verify();
			} finally {
				saving.value = false;
			}
		}
		const editActions = computed<TActionOption[]>(() => [
			{
				text: '关闭',
				handle: (exposes) => exposes.onClose(),
				buttonProps: { disabled: saving.value || verifying.value }
			},
			uncertain.value
				? {
						text: '已核对，开始新的调整',
						buttonProps: {
							type: 'primary',
							disabled:
								!verifiedBalance.value || !verificationComplete.value || verifying.value || saving.value || !canMovements.value
						},
						handle: () => {
							selected.value = verifiedBalance.value;
							uncertain.value = false;
							input.quantity = undefined;
							markSaved();
						}
					}
				: {
						text: '确认调整',
						buttonProps: { type: 'primary', loading: saving.value, disabled: !canAdjust.value },
						handle: (exposes) => exposes.onSubmit()
					}
		]);
		return () => (
			<section class="management-page">
				<BaseTable
					ref={table}
					rowKey="variantId"
					tableTitle="库存余额列表"
					tableActions={[]}
					searchSchema={searchSchema(initialSearch)}
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={() =>
						tableConfig({
							readable: canRead.value,
							canAdjust: canAdjust.value,
							onAdjust: (row) => table.value?.openEdit(row)
						})
					}
					canAdd={false}
					canEdit={canAdjust.value}
					editSchema={adjustmentSchema.value}
					editModel={input}
					onUpdate:editModel={(value) => Object.assign(input, value)}
					editActions={editActions.value}
					drawerWidth="min(740px, 94vw)"
					drawerProps={{
						title: '补货 / 盘点',
						closeOnClickModal: false,
						closeOnPressEscape: true,
						closeDisabled: saving.value || verifying.value
					}}
					beforeOpen={beforeOpen}
					beforeClose={close}
					onOpen={onOpen}
					onClosed={onClosed}
					onEdit={submit}
					v-slots={{
						editorBefore: () =>
							selected.value && (
								<>
									<h3>
										{selected.value.productName} / {selected.value.variantName}
									</h3>
									<div class="management-summary">
										<div>
											读取时实存<strong>{selected.value.onHandQuantity}</strong>
										</div>
										<div>
											已占用<strong>{selected.value.reservedQuantity}</strong>
										</div>
										<div>
											可售<strong>{selected.value.availableQuantity}</strong>
										</div>
									</div>
								</>
							),
						editAfter: () =>
							selected.value && (
								<>
									<p>
										目标实存：{target.value ?? '—'}；本次差额：
										{target.value == null ? '—' : target.value - selected.value.onHandQuantity}
									</p>
									{uncertain.value && (
										<div>
											<ElAlert
												class="management-error"
												title="本次调整结果待确认，请核对库存和流水后再操作。"
												type="warning"
												closable={false}
											/>
											<ElButton loading={verifying.value} onClick={verify}>
												重新查询余额与流水
											</ElButton>
											{verifiedBalance.value && (
												<p>
													当前实存 {verifiedBalance.value.onHandQuantity}，占用 {verifiedBalance.value.reservedQuantity}
													，可售 {verifiedBalance.value.availableQuantity}
												</p>
											)}
											{!canMovements.value && <p>暂无库存流水查看权限，请联系有权限的经营人员核对。</p>}
											{verifiedMovements.value.length > 0 && (
												<BaseTable
													embedded
													rowKey="id"
													tableActions={[]}
													data={canMovements.value ? verifiedMovements.value : []}
													tableConfig={verificationTableConfig}
												/>
											)}
										</div>
									)}
								</>
							)
					}}
				/>
			</section>
		);
	}
});
