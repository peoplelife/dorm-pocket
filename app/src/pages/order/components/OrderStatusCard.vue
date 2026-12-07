<script setup lang="ts">
import UiIcon from '@/components/UiIcon.vue'

defineProps<{ title: string; description: string; tone: 'waiting' | 'checking' | 'success' | 'neutral'; countdown?: string }>()
</script>

<template>
  <view class="order-status-card" :class="tone" role="status">
    <view class="status-main">
      <view class="status-symbol" aria-hidden="true">
        <image v-if="tone !== 'neutral'" :src="'/static/icons/order-' + (tone === 'waiting' ? 'clock' : tone === 'checking' ? 'loading' : 'confirmed') + '.svg'" mode="aspectFit" />
        <UiIcon v-else name="box" :size="22" />
      </view>
      <view class="status-copy"><text class="status-title">{{ title }}</text><text class="status-description">{{ description }}</text></view>
      <view v-if="tone === 'waiting'" class="status-bag" aria-hidden="true"><image src="/static/icons/order-bag.svg" mode="aspectFit" /></view>
    </view>
    <view v-if="countdown" class="order-countdown"><image src="/static/icons/order-countdown.svg" mode="aspectFit" aria-hidden="true" /><text>剩余 <text class="countdown-digits">{{ countdown }}</text></text></view>
  </view>
</template>

<style scoped lang="scss">
@use "../../../styles/tokens" as theme;
.order-status-card { padding: 16px; border-radius: 18px; background: #f0f2eb; }
.order-status-card.waiting { background: linear-gradient(120deg, #ddf2e2, #ffffff 92%); }
.order-status-card.success { background: linear-gradient(162deg, #bfeecb, #f3f4f0); }
.order-status-card.checking { background: linear-gradient(110deg, #ecf6c5, #e3f1a9); }
.status-main { display: flex; align-items: flex-start; gap: 12px; }
.status-copy { display: flex; flex: 1; min-width: 0; flex-direction: column; gap: 4px; }
.status-title { color: #09361f; font-size: 18px; font-weight: 600; line-height: 26px; overflow-wrap: anywhere; }
.status-description { color: #414942; font-size: 12px; line-height: 19px; overflow-wrap: anywhere; }
.status-symbol { display: flex; flex: none; align-items: center; justify-content: center; width: 44px; height: 44px; border-radius: 50%; background: #e7e9e5; }
.status-symbol image { width: 23.333px; height: 23.333px; }
.waiting .status-main { gap: 8px; flex-wrap: wrap; }
.waiting .status-symbol { width: 28px; height: 28px; background: #234d34; }
.waiting .status-symbol image { width: 15px; height: 15px; }
.waiting .status-copy { min-width: 140px; }
.waiting .status-description { margin-left: -36px; }
.status-bag { display: flex; flex: none; align-items: center; justify-content: center; width: 48px; height: 48px; border-radius: 16px; background: rgba(212, 237, 121, .5); }
.status-bag image { width: 19.5px; height: 22.75px; }
.success .status-symbol { width: 48px; height: 48px; background: #09361f; box-shadow: 0 1px 1px rgba(9, 54, 31, .2); }
.success .status-copy { padding-top: 2px; }
.checking .status-symbol { background: white; }
.checking .status-symbol image { width: 24px; height: 24px; animation: checking-spin 1.1s linear infinite; }
.order-countdown { display: inline-flex; align-items: center; gap: 8px; margin-top: 12px; padding: 6px 12px; border-radius: 99px; background: #ffdbcf; color: #581900; font-size: 12px; line-height: 16px; }
.order-countdown image { width: 12px; height: 14px; }
.countdown-digits { margin-left: 4px; font-family: monospace; font-weight: 700; font-variant-numeric: tabular-nums; }
@keyframes checking-spin { to { transform: rotate(360deg); } }
@media (max-width: 355px) { .status-bag { display: none; } }
@media (prefers-reduced-motion: reduce) { .checking .status-symbol image { animation: none; } }
</style>
