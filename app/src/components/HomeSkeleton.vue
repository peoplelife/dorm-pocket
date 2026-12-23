<template>
  <view class="content home-skeleton" aria-label="首页内容加载中" aria-busy="true" role="status">
    <view aria-hidden="true">
      <view class="skeleton-location"><up-skeleton class="placeholder address" title-width="100%" title-height="100%" /><up-skeleton class="placeholder status" title-width="100%" title-height="100%" /></view>
      <up-skeleton class="placeholder search" title-width="100%" title-height="100%" />
      <up-skeleton class="placeholder banner" title-width="100%" title-height="100%" />
      <view class="skeleton-categories">
        <view v-for="index in 5" :key="index" class="skeleton-category">
          <up-skeleton class="placeholder category-icon" title-width="100%" title-height="100%" /><up-skeleton class="placeholder category-label" title-width="100%" title-height="100%" />
        </view>
      </view>
      <up-skeleton class="placeholder heading" title-width="100%" title-height="100%" /><up-skeleton class="placeholder subtitle" title-width="100%" title-height="100%" />
      <view class="skeleton-products">
        <view v-for="index in 6" :key="index" class="skeleton-card">
          <up-skeleton class="placeholder product-image" title-width="100%" title-height="100%" />
          <view class="product-copy">
            <up-skeleton class="placeholder product-name" title-width="100%" title-height="100%" /><up-skeleton class="placeholder product-spec" title-width="100%" title-height="100%" />
            <view class="price-row"><up-skeleton class="placeholder price" title-width="100%" title-height="100%" /><up-skeleton class="placeholder add" title-width="100%" title-height="100%" /></view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.home-skeleton { padding-bottom: 18px; pointer-events: none; }
.placeholder { flex: none; min-width: 0; border-radius: 7px; }
.placeholder :deep(.u-skeleton__wrapper), .placeholder :deep(.u-skeleton__wrapper__content) { height: 100%; border-radius: inherit; }
.placeholder :deep(.u-skeleton__wrapper__content__title) { border-radius: inherit; background: linear-gradient(90deg, rgba(theme.$color-border, .55) 25%, theme.$color-border 37%, rgba(theme.$color-border, .55) 50%); background-size: 400% 100%; }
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
@media (prefers-reduced-motion: reduce) { .placeholder :deep(.animate) { animation: none; } }
</style>
