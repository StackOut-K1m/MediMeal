<template>
  <div class="crop-backdrop" @click.self="emit('cancel')">
    <section class="crop-dialog" role="dialog" aria-modal="true" aria-label="프로필 이미지 자르기">
      <header>
        <div>
          <h2>프로필 이미지 자르기</h2>
          <p>사진을 드래그하고 확대해 위치를 맞춰 주세요.</p>
        </div>
        <button type="button" class="close-button" aria-label="닫기" @click="emit('cancel')">×</button>
      </header>

      <div class="crop-stage" :class="{ loading: !imageReady }">
        <canvas
          ref="canvasRef"
          width="400"
          height="400"
          aria-label="프로필 이미지 자르기 미리보기"
          @pointerdown="startDrag"
          @pointermove="drag"
          @pointerup="endDrag"
          @pointercancel="endDrag"
        ></canvas>
        <p v-if="loadError" class="crop-error">이미지 파일을 불러오지 못했습니다.</p>
      </div>

      <label class="zoom-control">
        <span>확대</span>
        <input v-model.number="zoom" type="range" min="1" max="3" step="0.01" aria-label="이미지 확대" />
      </label>

      <footer>
        <button type="button" class="cancel-button" @click="emit('cancel')">취소</button>
        <button type="button" class="apply-button" :disabled="!imageReady || loadError || saving" @click="saveCrop">
          {{ saving ? '처리 중...' : '이대로 사용' }}
        </button>
      </footer>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({ file: { type: File, required: true } })
const emit = defineEmits(['save', 'cancel'])

const canvasRef = ref(null)
const imageReady = ref(false)
const loadError = ref(false)
const saving = ref(false)
const zoom = ref(1)
const offsetX = ref(0)
const offsetY = ref(0)
const image = new Image()
let objectUrl = ''
let dragging = false
let startX = 0
let startY = 0
let startOffsetX = 0
let startOffsetY = 0

function draw() {
  const canvas = canvasRef.value
  if (!canvas || !imageReady.value) return
  const context = canvas.getContext('2d')
  const baseScale = Math.max(canvas.width / image.naturalWidth, canvas.height / image.naturalHeight)
  const scale = baseScale * zoom.value
  const width = image.naturalWidth * scale
  const height = image.naturalHeight * scale
  const maxX = Math.max(0, (width - canvas.width) / 2)
  const maxY = Math.max(0, (height - canvas.height) / 2)
  offsetX.value = Math.max(-maxX, Math.min(maxX, offsetX.value))
  offsetY.value = Math.max(-maxY, Math.min(maxY, offsetY.value))
  context.clearRect(0, 0, canvas.width, canvas.height)
  context.drawImage(
    image,
    (canvas.width - width) / 2 + offsetX.value,
    (canvas.height - height) / 2 + offsetY.value,
    width,
    height,
  )
}

function startDrag(event) {
  if (!imageReady.value) return
  dragging = true
  startX = event.clientX
  startY = event.clientY
  startOffsetX = offsetX.value
  startOffsetY = offsetY.value
  event.currentTarget.setPointerCapture(event.pointerId)
}

function drag(event) {
  if (!dragging) return
  const canvas = canvasRef.value
  const scale = canvas.width / canvas.getBoundingClientRect().width
  offsetX.value = startOffsetX + (event.clientX - startX) * scale
  offsetY.value = startOffsetY + (event.clientY - startY) * scale
  draw()
}

function endDrag() {
  dragging = false
}

function saveCrop() {
  const canvas = canvasRef.value
  if (!canvas || saving.value) return
  saving.value = true
  canvas.toBlob((blob) => {
    saving.value = false
    if (!blob) return
    emit('save', new File([blob], 'profile.jpg', { type: 'image/jpeg' }))
  }, 'image/jpeg', 0.9)
}

watch(zoom, draw)

onMounted(() => {
  objectUrl = URL.createObjectURL(props.file)
  image.onload = () => {
    imageReady.value = true
    draw()
  }
  image.onerror = () => {
    loadError.value = true
  }
  image.src = objectUrl
})

onBeforeUnmount(() => {
  if (objectUrl) URL.revokeObjectURL(objectUrl)
})
</script>

<style scoped>
.crop-backdrop {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: grid;
  place-items: center;
  padding: var(--space-9);
  background: rgb(17 28 23 / 64%);
  backdrop-filter: blur(4px);
}

.crop-dialog {
  width: min(430px, 100%);
  padding: 19px;
  border-radius: var(--radius-3xl);
  background: var(--color-white);
  box-shadow: 0 24px 70px rgb(0 0 0 / 28%);
}

.crop-dialog header,
.crop-dialog footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-6);
}

.crop-dialog h2 { margin: 0; color: var(--color-text-heading); font-size: 1.05rem; }
.crop-dialog p { margin: 5px 0 0; color: #77857f; font-size: 0.76rem; }

.close-button {
  width: 30px;
  height: 30px;
  padding: 0;
  border: 0;
  border-radius: var(--radius-round);
  background: #f0f4f1;
  color: #66736e;
  font-size: 1.2rem;
  cursor: pointer;
}

.crop-stage {
  position: relative;
  width: min(100%, 340px);
  aspect-ratio: 1;
  margin: var(--space-9) auto var(--space-7);
  overflow: hidden;
  border-radius: var(--radius-lg);
  background: #e8eeea;
  touch-action: none;
}

.crop-stage::after {
  content: '';
  position: absolute;
  inset: 8px;
  border: 2px solid var(--color-white);
  border-radius: var(--radius-round);
  box-shadow: 0 0 0 500px rgb(19 29 24 / 44%);
  pointer-events: none;
}

.crop-stage canvas {
  display: block;
  width: 100%;
  height: 100%;
  cursor: grab;
}

.crop-stage canvas:active { cursor: grabbing; }
.crop-stage.loading { background: linear-gradient(110deg, #e7ede9 25%, #f7faf8 40%, #e7ede9 60%); }

.crop-error {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  margin: 0;
  padding: var(--space-10);
  background: #f8eeee;
  color: #b84b3d;
  text-align: center;
}

.zoom-control {
  display: flex;
  align-items: center;
  gap: var(--space-6);
  color: #46534e;
  font-size: 0.78rem;
  font-weight: var(--font-weight-bold);
}

.zoom-control input { flex: 1; accent-color: var(--color-primary); }

.crop-dialog footer { justify-content: flex-end; margin-top: var(--space-9); }
.crop-dialog footer button { padding: 9px var(--space-8); border-radius: var(--radius-9); font-weight: var(--font-weight-extrabold); cursor: pointer; }
.cancel-button { border: 1px solid #dce4df; background: var(--color-white); color: #56635e; }
.apply-button { border: 0; background: var(--color-primary); color: var(--color-white); }
.apply-button:disabled { opacity: 0.55; cursor: wait; }
</style>
