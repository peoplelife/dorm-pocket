<script setup lang="ts">
withDefaults(defineProps<{ name: string; size?: number }>(), { size: 20 })

const icons: Record<string, string> = {
  bell: 'bbba1', pin: '8fcd9', pinSmall: '6792c', down: 'a6b4f', search: 'e0f21',
  plus: '9ca21', plusGreen: 'ff110', minus: 'a5714', check: '93192', arrow: 'f0cbe',
  back: '37640', share: 'ff723', heart: 'ab537', tick: 'ec3b9', clock: '6c71d',
  phone: '6741c', gear: 'f7d05', wallet: '992dc', box: '226c7',
  refund: '46fc9', coupon: '27c9f', headset: '8b554', bagGreen: 'd2c9d', pinLight: '7707e',
  home: '17028', homeActive: '708af', category: 'e66da', categoryActive: '02106',
  cart: '9ffb1', cartActive: 'bcd9a', profile: '69343', profileActive: 'd00ad',
}
</script>

<template>
  <image
    class="ui-icon"
    :src="'/static/icons/' + icons[name] + '.svg'"
    :style="{ width: size + 'px', height: size + 'px' }"
    mode="aspectFit"
    aria-hidden="true"
  />
</template>

<style scoped>
.ui-icon { display: inline-block; flex: none; vertical-align: middle; }
</style>
