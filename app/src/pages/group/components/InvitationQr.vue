<script setup lang="ts">
import { computed, getCurrentInstance, nextTick } from 'vue'
import qrcode from 'qrcode-generator'

const props = defineProps<{ value: string; title: string }>()
const instance = getCurrentInstance()
const code = computed(() => {
  const value = qrcode(0, 'M')
  value.addData(props.value)
  value.make()
  return value
})
const image = computed(() => 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(code.value.createSvgTag({ cellSize: 4, margin: 16, scalable: true }).replace('fill="white"', 'fill="#F3F4F0"').replace('fill="black"', 'fill="#234D34"')))

async function poster() {
  await nextTick()
  const ctx = uni.createCanvasContext('group-invitation-poster', instance?.proxy)
  ctx.setFillStyle('#F9FAF6'); ctx.fillRect(0, 0, 600, 780)
  ctx.setFillStyle('#234D34'); ctx.fillRect(24, 24, 552, 160)
  ctx.setFillStyle('#D4ED79'); ctx.setFontSize(22); ctx.fillText('寝口袋 · 宿舍拼单', 48, 72)
  ctx.setFillStyle('#FFFFFF'); ctx.setFontSize(26)
  // 长地址分行，避免绘出画布；海报不包含收货电话和联系人。
  const titleLines = Array.from(props.title.matchAll(/.{1,16}/gu), match => match[0])
  titleLines.slice(0, 2).forEach((line, index) => ctx.fillText(line, 48, 120 + index * 34))
  ctx.setFillStyle('#FFFFFF'); ctx.fillRect(70, 220, 460, 460)
  const modules = code.value.getModuleCount()
  const cell = Math.floor(420 / (modules + 8))
  const size = cell * modules
  const startX = Math.floor((600 - size) / 2)
  const startY = 240 + Math.floor((420 - size) / 2)
  ctx.setFillStyle('#234D34')
  for (let row = 0; row < modules; row++) for (let col = 0; col < modules; col++) if (code.value.isDark(row, col)) ctx.fillRect(startX + col * cell, startY + row * cell, cell, cell)
  ctx.setFillStyle('#414942'); ctx.setFontSize(22); ctx.setTextAlign('center'); ctx.fillText('扫码查看拼单 · 和室友一起选零食', 300, 730)
  await new Promise<void>(resolve => ctx.draw(false, () => resolve()))
  return new Promise<string>((resolve, reject) => uni.canvasToTempFilePath({ canvasId: 'group-invitation-poster', width: 600, height: 780, destWidth: 1200, destHeight: 1560, fileType: 'png', success: result => resolve(result.tempFilePath), fail: reject }, instance?.proxy))
}
defineExpose({ poster })
</script>

<template>
  <view class="qr-background"><image class="invitation-qr" :src="image" mode="aspectFit" aria-label="本次拼单邀请二维码" /></view>
  <canvas canvas-id="group-invitation-poster" id="group-invitation-poster" class="poster-canvas" :width="600" :height="780" aria-hidden="true" />
</template>

<style scoped lang="scss">
.qr-background { display: flex; align-items: center; justify-content: center; padding: 12px; width: 184px; height: 184px; border-radius: 12px; background: #F3F4F0; }
.invitation-qr { width: 160px; height: 160px; }
.poster-canvas { position: fixed; left: -2000px; top: 0; width: 600px; height: 780px; pointer-events: none; }
</style>
