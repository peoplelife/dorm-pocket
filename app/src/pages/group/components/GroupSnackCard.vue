<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import QuantityStepper from '@/components/QuantityStepper.vue'
import type { OrderLine } from '@/types/shop'
import { formatPrice } from '@/utils/money'
defineProps<{ item: OrderLine; selected: boolean; max: number; disabled?: boolean }>()
defineEmits<{ select: []; change: [quantity: number] }>()
</script>

<template>
  <view class="snack-card">
    <UiButton class="snack-select" :disabled="disabled || item.availability !== 'available'" :aria-label="'选择' + item.name" :aria-pressed="selected" @click="$emit('select')">
      <view class="check-box" :class="{ checked: selected }"><image v-if="selected" src="/static/group/check.svg" mode="aspectFit" /></view>
    </UiButton>
    <image v-if="item.coverImageUrl" class="snack-photo" :src="item.coverImageUrl" mode="aspectFill" />
    <view class="snack-copy">
      <text class="snack-name">{{ item.name }}</text>
      <text class="snack-spec">{{ item.specName }}</text>
      <view class="snack-bottom">
        <text class="snack-price">{{ item.availability === 'available' ? formatPrice(item.priceCents) : '暂不可售' }}</text>
        <QuantityStepper :quantity="item.quantity" :label="item.name" :min="1" :max="max" :disabled="disabled || item.availability !== 'available'" @change="value => $emit('change', value)"><template #minus>−</template><template #plus>＋</template></QuantityStepper>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.snack-card { display: flex; gap: 13px; align-items: center; min-width: 0; padding: 15px 14px; background: white; border: 1px solid rgba(226,227,223,.3); border-radius: 18px; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.snack-select { flex: none; display: flex; align-items: center; justify-content: center; width: 22px; min-height: 44px; }
.check-box { display: flex; align-items: center; justify-content: center; width: 22px; height: 22px; border: 1px solid #A5ADA6; border-radius: 4px; }
.check-box.checked { border-color: #09361F; background: #09361F; }
.check-box image { width: 20px; height: 20px; }
.snack-photo { flex: none; width: 64px; height: 64px; border-radius: 12px; }
.snack-copy { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.snack-name { font-size: 16px; line-height: 24px; color: #1A1C1A; overflow-wrap: anywhere; }
.snack-spec { font-size: 12px; line-height: 16px; color: #414942; overflow-wrap: anywhere; }
.snack-bottom { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 4px; padding-top: 4px; }
.snack-price { font-size: 18px; font-weight: 600; color: #BA1A1A; line-height: 24px; }
.snack-bottom :deep(.stepper) { gap: 8px; background: transparent; }
.snack-bottom :deep(.stepper button) { width: 24px; height: 24px; min-height: 24px; background: #EDEEEA; border-radius: 4px; color: #414942; }
@media (max-width: 355px) { .snack-card { gap: 9px; padding: 12px; } .snack-photo { width: 52px; height: 52px; } .snack-name { font-size: 14px; line-height: 21px; } }
</style>
