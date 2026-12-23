<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'
import { openTab } from '@/utils/navigation'
import { onMounted } from 'vue'
import { ApiError, showError } from '@/api/request'
import { useShopStore } from '@/stores/shop'

const props = defineProps<{ active: 'home' | 'category' | 'cart' | 'profile' }>()
const tabs = [
  { id: 'home', name: '首页' }, { id: 'category', name: '分类' },
  { id: 'cart', name: '购物袋' }, { id: 'profile', name: '我的' },
] as const
const shop = useShopStore()
onMounted(() => { void shop.ensureBag().catch(error => { if (!(error instanceof ApiError)) showError(error) }) })
</script>

<template>
  <view class="bottom-nav" aria-label="主导航">
    <UiButton
      v-for="tab in tabs" :key="tab.id" class="nav-item"
      :class="{ active: tab.id === active }" :aria-pressed="tab.id === active"
      @click="tab.id !== props.active && openTab(tab.id)"
    >
      <uni-badge class="nav-icon" :text="tab.id === 'cart' ? shop.bagCount : ''" :max-num="Number.MAX_SAFE_INTEGER" absolute="rightTop" :offset="[0, 5]" size="normal">
        <UiIcon :name="tab.id === active ? tab.id + 'Active' : tab.id" :size="22" />
      </uni-badge>
      <text>{{ tab.name }}</text>
    </UiButton>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.bottom-nav {
  display: flex;
  width: 100%;
  background: theme.$color-surface;
  padding: 8px 4px calc(12px + env(safe-area-inset-bottom, 0px));
}
.nav-item {
  flex: 1;
  min-width: 0;
  overflow: visible;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-height: 49px;
  font-size: 11px;
  color: theme.$color-text-secondary;
}
.nav-item.active { color: theme.$color-primary; font-weight: 700; }
.nav-icon { position: relative; display: inline-flex; }
.nav-icon :deep(.uni-badge) {
  min-width: 16px;
  height: 16px;
  padding: 0 3px;
  border: 0;
  border-radius: 8px;
  color: white;
  background: theme.$color-error;
  font-size: 10px;
  line-height: 16px;
  text-align: center;
}
</style>
