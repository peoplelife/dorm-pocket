<script setup lang="ts">
import { computed } from 'vue'
import UiButton from '@/components/UiButton.vue'
import type { GroupSummary } from '@/types/api/group'
import { dateTime } from '@/utils/display'
import { formatMoney } from '@/utils/money'

const props = defineProps<{ group: GroupSummary; history?: boolean; now: number; threshold?: number | null }>()
defineEmits<{ view: []; restart: [] }>()
const seconds = computed(() => props.group.status === 'open' ? Math.max(0, Math.ceil((Date.parse(props.group.expiresAt) - props.now) / 1000)) : 0)
const active = computed(() => !props.history && props.group.status === 'open' && seconds.value > 0)
const remaining = computed(() => [Math.floor(seconds.value / 60), seconds.value % 60].map(n => String(n).padStart(2, '0')).join(':'))
const badge = computed(() => {
  if (active.value) {
    const missing = Math.max(0, props.group.minMembers - props.group.memberCount)
    return missing > 0 ? `还差 ${missing} 人` : '人数已满足'
  }
  return ({ open: '选购已截止', locked: '已生成订单', completed: '已完成', cancelled: '已取消', expired: '已过期' })[props.group.status]
})
const progress = computed(() => {
  if (!active.value || !props.group.money || props.threshold == null) return null
  const subtotal = props.group.money.itemsAmountCents - props.group.money.discountCents
  return { missing: Math.max(0, props.threshold - subtotal), percent: props.threshold > 0 ? Math.max(0, Math.min(100, Math.round(subtotal / props.threshold * 100))) : 100 }
})
const address = computed(() => props.group.buildingName + (props.group.isHost && props.group.room ? ' · ' + props.group.room + ' 寝' : ''))
</script>

<template>
  <view class="group-summary-card" :class="{ 'is-history': history }">
    <view class="card-top"><view class="address-and-status"><UiButton class="group-address" :aria-label="'查看拼单详情：' + address" @click="$emit('view')">{{ address }}</UiButton><text class="group-badge" :class="{ forming: active }">{{ badge }}</text></view><view v-if="active" class="group-countdown"><image src="/static/group/hub-clock.svg" mode="aspectFit" /><text>剩余 {{ remaining }}</text></view></view>
    <view class="host-line"><text class="host-avatar" aria-hidden="true">{{ Array.from(group.hostNickname)[0] }}</text><text class="host-description">{{ group.hostNickname }} 发起 · <template v-if="history">共 {{ group.memberCount }} 人参与</template><template v-else>室友已加入 <text class="member-number">{{ group.memberCount }}/{{ group.maxMembers }}</text> 人</template></text></view>
    <view v-if="progress" class="free-delivery-progress"><view class="progress-label"><text v-if="progress.missing">再选 <text class="amount">{{ formatMoney(progress.missing) }}</text> 即可免配送费</text><text v-else>已享免配送费</text><text class="percentage">{{ progress.percent }}%</text></view><view class="progress-track" role="progressbar" aria-label="免配送费进度" :aria-valuenow="progress.percent" :aria-valuemin="0" :aria-valuemax="100"><view :style="{ width: progress.percent + '%' }" /></view></view>
    <view v-if="!history" class="card-bottom"><view class="item-overview"><view v-if="group.previewImageUrls.length" class="product-images"><image v-for="url in group.previewImageUrls" :key="url" :src="url" mode="aspectFill" /></view><text class="item-count">{{ group.itemCount ? '大家已选 ' + group.itemCount + ' 件零食' : '还没有选购零食' }}</text></view><UiButton class="view-group" @click="$emit('view')">查看拼单</UiButton></view>
    <view v-else class="history-bottom"><text class="created-at">创建于 {{ dateTime(group.createdAt) }}</text><UiButton class="restart-group" @click="$emit('restart')">重新发起</UiButton></view>
  </view>
</template>

<style scoped lang="scss">
.group-summary-card { display: flex; flex-direction: column; gap: 14px; padding: 16px; border-radius: 18px; background: white; color: #1A1C1A; box-shadow: 0 2px 6px rgba(9,54,31,.04); }
.card-top { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; min-width: 0; }
.address-and-status { display: flex; flex: 1; min-width: 0; align-items: center; gap: 8px; flex-wrap: wrap; }
.group-address { min-width: 0; max-width: 100%; padding: 0; font-size: 16px; font-weight: 700; line-height: 22px; text-align: left; overflow-wrap: anywhere; }
.group-badge { flex: none; padding: 2px 8px; border-radius: 999px; background: #E2E3DF; color: #414942; font-size: 10px; line-height: 14px; }
.group-badge.forming { background: #FFDBCF; color: #812900; }
.group-countdown { display: flex; flex: none; align-items: center; gap: 4px; color: #FF9770; font-size: 12px; line-height: 16px; }
.group-countdown image { flex: none; width: 14.02px; height: 14px; }
.host-line { display: flex; gap: 8px; align-items: center; min-width: 0; color: #414942; font-size: 12px; line-height: 16px; }
.host-avatar { flex: none; display: flex; align-items: center; justify-content: center; width: 20px; height: 20px; border-radius: 50%; background: #BCEFC8; color: #234D34; font-size: 10px; }
.host-description { min-width: 0; overflow-wrap: anywhere; }
.member-number { color: #1A1C1A; font-weight: 500; }
.free-delivery-progress { display: flex; flex-direction: column; gap: 6px; padding: 10px; border-radius: 12px; background: #F3F4F0; }
.progress-label { display: flex; justify-content: space-between; align-items: flex-start; gap: 6px; font-size: 12px; line-height: 16px; }
.amount { color: #7D2800; font-weight: 700; }
.percentage { flex: none; color: #234D34; }
.progress-track { height: 6px; overflow: hidden; border-radius: 999px; background: #E2E3DF; }
.progress-track view { height: 100%; border-radius: inherit; background: #234D34; }
.card-bottom { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding-top: 2px; }
.item-overview { display: flex; align-items: center; gap: 10px; flex: 1; min-width: 0; }
.product-images { display: flex; align-items: center; flex: none; }
.product-images image { flex: none; width: 40px; height: 40px; border: 2px solid white; border-radius: 8px; background: #EDEEEA; }
.product-images image + image { margin-left: -8px; }
.item-count { min-width: 0; color: #414942; font-size: 12px; line-height: 16px; overflow-wrap: anywhere; }
.view-group { flex: none; padding: 10px 16px; border-radius: 999px; background: #234D34; color: white; font-size: 14px; line-height: 18px; }
.is-history { gap: 12px; background: rgba(255,255,255,.8); color: #414942; box-shadow: 0 2px 12px rgba(9,54,31,.03); }
.is-history .host-avatar { background: #E2E3DF; color: #414942; }
.history-bottom { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; padding-top: 5px; border-top: 1px solid rgba(193,201,192,.3); }
.created-at { min-width: 0; color: #717972; font-size: 11px; line-height: 16px; overflow-wrap: anywhere; }
.restart-group { flex: none; padding: 7px 15px; border: 1px solid #C1C9C0; border-radius: 999px; color: #414942; font-size: 12px; line-height: 16px; }
@media (max-width: 355px) { .card-bottom { flex-wrap: wrap; } .item-overview { flex-basis: 140px; } .view-group { margin-left: auto; padding-inline: 14px; } }
</style>
