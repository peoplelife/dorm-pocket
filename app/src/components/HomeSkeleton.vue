<template>
  <view class="content home-skeleton" aria-label="首页内容加载中" aria-busy="true" role="status">
    <view aria-hidden="true">
      <view class="skeleton-location"><view class="placeholder address" /><view class="placeholder status" /></view>
      <view class="placeholder search" />
      <view class="placeholder banner" />
      <view class="skeleton-categories">
        <view v-for="index in 5" :key="index" class="skeleton-category">
          <view class="placeholder category-icon" /><view class="placeholder category-label" />
        </view>
      </view>
      <view class="placeholder heading" /><view class="placeholder subtitle" />
      <view class="skeleton-products">
        <view v-for="index in 6" :key="index" class="skeleton-card">
          <view class="placeholder product-image" />
          <view class="product-copy">
            <view class="placeholder product-name" /><view class="placeholder product-spec" />
            <view class="price-row"><view class="placeholder price" /><view class="placeholder add" /></view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.home-skeleton { padding-bottom: 18px; pointer-events: none; }
.placeholder { background: theme.$color-border; border-radius: 7px; animation: skeleton-pulse 1.5s ease-in-out infinite; }
.skeleton-location { display: flex; align-items: center; justify-content: space-between; gap: 16px; height: 39px; margin-top: -4px; margin-bottom: 5px; }
.address { width: 45%; height: 14px; }
.status { width: 42px; height: 12px; }
.search { height: 44px; border-radius: theme.$radius-control; }
.banner { height: 155px; margin-top: 14px; border-radius: 22px 8px 28px 8px; }
.skeleton-categories { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 3px; margin: 17px 0 14px; }
.skeleton-category { display: flex; flex-direction: column; align-items: center; gap: 6px; min-width: 0; }
.category-icon { width: 46px; max-width: 100%; height: 46px; border-radius: 23px 6px 23px 6px; }
.skeleton-category:nth-child(even) .category-icon { border-radius: 6px 23px 6px 23px; }
.category-label { width: 70%; height: 12px; }
.heading { width: 35%; height: 24px; margin-bottom: 8px; }
.subtitle { width: 60%; height: 12px; margin-bottom: 14px; }
.skeleton-products { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.skeleton-card { min-width: 0; overflow: hidden; border-radius: 18px 6px 26px 6px; background: theme.$color-surface; }
.product-image { width: 100%; aspect-ratio: 169 / 125; border-radius: 15px; }
.product-copy { display: flex; flex-direction: column; gap: 7px; padding: 10px 12px 12px; }
.product-name { width: 85%; height: 16px; }
.product-spec { width: 65%; height: 11px; }
.price-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-top: 5px; }
.price { width: 45%; height: 21px; }
.add { width: 31px; height: 31px; flex: none; border-radius: 11px; }
@keyframes skeleton-pulse { 0%, 100% { opacity: 0.55; } 50% { opacity: 1; } }
@media (prefers-reduced-motion: reduce) { .placeholder { animation: none; } }
</style>
