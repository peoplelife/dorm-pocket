<script setup lang="ts">
import type { GroupRules } from '@/types/api/store'
import { formatPrice } from '@/utils/money'
defineProps<{ rules?: GroupRules; threshold?: number | null; compact?: boolean }>()
</script>

<template>
  <view class="rules-notice" :class="{ compact }">
    <view class="rules-icon"><image :src="compact ? '/static/group/info.svg' : '/static/group/perks.svg'" mode="aspectFit" /></view>
    <view class="rules-copy">
      <text v-if="!compact" class="rules-title">拼单福利与规则</text>
      <text>由发起人统一结算付款<template v-if="rules">，满 {{ rules.minMembers }} 人可结算</template><template v-if="threshold != null">；商品优惠后满 {{ formatPrice(threshold) }} 免配送费</template>；超过选购期限后不可继续加入或选购。</text>
    </view>
  </view>
</template>

<style scoped lang="scss">
.rules-notice { display: flex; align-items: flex-start; gap: 12px; padding: 16px; border: 1px solid rgba(226,227,223,.5); border-radius: 18px; background: #F3F4F0; color: #414942; }
.rules-icon { display: flex; align-items: center; justify-content: center; flex: none; width: 40px; height: 40px; border-radius: 12px; background: #D4ED79; }
.rules-icon image { width: 24px; height: 24px; }
.rules-copy { display: flex; flex-direction: column; gap: 4px; min-width: 0; font-size: 12px; line-height: 17px; overflow-wrap: anywhere; }
.rules-title { color: #1A1C1A; font-size: 16px; line-height: 24px; }
.compact { gap: 8px; border: 0; border-radius: 12px; padding: 12px; }
.compact .rules-icon { width: 18px; height: 20px; background: transparent; }
.compact .rules-icon image { width: 18px; height: 20px; }
</style>
