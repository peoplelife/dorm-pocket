<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
defineProps<{ title: string; subtitle?: string; action?: string; ticket?: boolean }>()
defineEmits<{ open: [] }>()
</script>

<template>
  <view class="snack-banner" :class="{ ticket }">
    <image v-if="ticket" class="ticket-back" src="/static/home/ticket.svg" mode="scaleToFill" />
    <view class="banner-copy">
      <text class="eyebrow">DORM SNACK CLUB</text>
      <text class="banner-title">{{ title }}</text>
      <text v-if="subtitle" class="banner-subtitle">{{ subtitle }}</text>
      <UiButton v-if="action" class="banner-button" @click="$emit('open')">{{ action }} ↗</UiButton>
    </view>
    <image v-if="ticket" class="divider" src="/static/home/ticket-divider.svg" mode="scaleToFill" />
    <image class="banner-photo" src="/static/home/night-snacks.png" mode="aspectFill" />
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.snack-banner { position: relative; isolation: isolate; display: flex; align-items: stretch; min-height: 113px; overflow: hidden; border-radius: 22px; background: theme.$color-accent; color: theme.$color-primary; }
.snack-banner.ticket { min-height: 155px; border-radius: 0; background: transparent; }
.ticket-back { position: absolute; width: 100%; height: 100%; inset: 0; z-index: -1; }
.banner-copy { box-sizing: border-box; display: flex; min-width: 0; flex: 1; flex-direction: column; align-items: flex-start; justify-content: center; gap: 5px; padding: 12px 0 12px 17px; z-index: 1; }
.ticket .banner-copy { flex: 0 0 42%; padding-right: 5px; }
.eyebrow { font-size: 9px; font-weight: 700; }
.banner-title { font-size: clamp(20px, 6.15vw, 26px); font-weight: 700; white-space: pre-line; line-height: 1.35; }
.banner-subtitle { font-size: 11px; }
.banner-photo { width: 40%; min-height: 101px; height: auto; align-self: stretch; margin: 6px 6px 0 6px; border-radius: 16px; background: theme.$color-accent; }
.ticket .banner-photo { flex: 1; width: 0; margin: 18px 3px 0 9px; }
.divider { align-self: stretch; width: 1px; height: auto; margin: 18px 0; }
.banner-button { display: grid; place-items: center; border-radius: 20px; font-weight: 700; font-size: 11px; color: white; background: theme.$color-primary; padding: 0 11px; min-height: 40px; border-block: 6px solid transparent; background-clip: padding-box; }
</style>
