<template>
  <form class="profile-edit-form" @submit.prevent="handleSubmit">

    <fieldset>
      <legend>기본 정보</legend>
      <div class="form-group">
        <label>이름 <span class="required">*</span></label>
        <input v-model="form.name" type="text" placeholder="이름" required maxlength="50" />
      </div>
      <div class="form-group">
        <label>닉네임</label>
        <input v-model="form.nickname" type="text" placeholder="닉네임 (선택)" maxlength="50" />
      </div>
      <div class="form-group">
        <label>전화번호</label>
        <input v-model="form.phone" type="tel" placeholder="010-0000-0000 (선택)" maxlength="20" />
      </div>
      <div class="form-group">
        <label>인증 이메일</label>
        <input v-model="form.contactEmail" type="email" placeholder="비밀번호 찾기·알림 수신용 이메일" maxlength="255" />
        <p class="field-hint">비밀번호 찾기 및 서비스 알림에 사용됩니다.</p>
      </div>
    </fieldset>

    <fieldset>
      <legend>건강 정보</legend>
      <div class="form-row">
        <div class="form-group">
          <label>생년월일</label>
          <input v-model="form.birthDate" type="date" />
        </div>
        <div class="form-group">
          <label>성별</label>
          <select v-model="form.gender">
            <option value="">선택 안 함</option>
            <option value="MALE">남성</option>
            <option value="FEMALE">여성</option>
            <option value="OTHER">기타</option>
          </select>
        </div>
      </div>
      <div class="form-row">
        <div class="form-group">
          <label>키 (cm)</label>
          <input v-model.number="form.height" type="number" placeholder="예: 170" min="50" max="250" step="0.1" />
        </div>
        <div class="form-group">
          <label>몸무게 (kg)</label>
          <input v-model.number="form.weight" type="number" placeholder="예: 65" min="20" max="300" step="0.1" />
        </div>
      </div>
    </fieldset>

    <fieldset>
      <legend>목표 설정</legend>
      <div class="form-group">
        <label>활동량</label>
        <select v-model="form.activityLevel">
          <option value="">선택 안 함</option>
          <option value="LOW">낮음 (주로 앉아서 생활)</option>
          <option value="NORMAL">보통 (가벼운 운동 주 1~3회)</option>
          <option value="HIGH">높음 (운동 주 3~5회)</option>
          <option value="VERY_HIGH">매우 높음 (매일 강도 높은 운동)</option>
        </select>
      </div>
      <div class="form-group">
        <label>건강 목표</label>
        <select v-model="form.healthGoal">
          <option value="">선택 안 함</option>
          <option value="DIET">체중 감량</option>
          <option value="MAINTAIN">체중 유지</option>
          <option value="MUSCLE">근육 증가</option>
        </select>
      </div>
      <div class="form-group">
        <label>알레르기</label>
        <input v-model="form.allergy" type="text" placeholder="예: 견과류, 유제품 (선택)" maxlength="255" />
      </div>
    </fieldset>

    <p v-if="errorMsg" class="form-error">{{ errorMsg }}</p>

    <div class="form-buttons">
      <button type="button" class="btn-cancel" @click="emit('cancel')">취소</button>
      <button type="submit" class="btn-save">저장</button>
    </div>
  </form>
</template>

<script setup>
import { reactive, watch } from 'vue'

const props = defineProps({
  initial:  { type: Object, default: () => ({}) },
  errorMsg: { type: String, default: '' }
})

const emit = defineEmits(['save', 'cancel'])

const form = reactive({
  name:          props.initial.name          ?? '',
  nickname:      props.initial.nickname      ?? '',
  phone:         props.initial.phone         ?? '',
  // 인증 이메일: 저장된 값 → users.email 기본값 → 빈 값 순으로 설정
  contactEmail:  props.initial.contactEmail  || props.initial.email || '',
  birthDate:     props.initial.birthDate     ?? '',
  gender:        props.initial.gender        ?? '',
  height:        props.initial.height        ?? '',
  weight:        props.initial.weight        ?? '',
  activityLevel: props.initial.activityLevel ?? '',
  healthGoal:    props.initial.healthGoal    ?? '',
  allergy:       props.initial.allergy       ?? ''
})

// 부모에서 initial 값이 바뀌면 동기화
watch(() => props.initial, (val) => {
  Object.keys(form).forEach(key => {
    if (key === 'contactEmail') {
      form[key] = val.contactEmail || val.email || ''
    } else {
      form[key] = val[key] ?? ''
    }
  })
}, { deep: true })

function handleSubmit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.profile-edit-form {
  max-width: 480px;
  margin: 1.5rem auto 0;
  display: flex;
  flex-direction: column;
  gap: 1.2rem;
}

fieldset {
  border: 1.5px solid #d4e8db;
  border-radius: 12px;
  padding: 1.2rem 1.4rem;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

legend {
  font-size: 0.88rem;
  font-weight: 700;
  color: #2f7d51;
  padding: 0 0.4rem;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.8rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

label {
  font-size: 0.88rem;
  font-weight: 600;
  color: #253033;
}

.required { color: #e74c3c; }

input, select {
  padding: 0.55rem 0.85rem;
  border: 1.5px solid #c8ddd0;
  border-radius: 8px;
  font-size: 0.95rem;
  background: #fff;
  outline: none;
  transition: border-color 0.2s;
}

input:focus, select:focus { border-color: #2f7d51; }

.form-error {
  color: #c0392b;
  font-size: 0.88rem;
  margin: 0;
}

.form-buttons {
  display: flex;
  gap: 0.75rem;
  justify-content: flex-end;
}

.btn-cancel {
  padding: 0.55rem 1.4rem;
  border: 1.5px solid #c8ddd0;
  border-radius: 8px;
  background: #fff;
  color: #6b7a7d;
  cursor: pointer;
  font-size: 0.95rem;
}

.btn-save {
  padding: 0.55rem 1.4rem;
  border: none;
  border-radius: 8px;
  background: #2f7d51;
  color: #fff;
  cursor: pointer;
  font-size: 0.95rem;
  font-weight: 600;
}

.btn-save:hover  { background: #256641; }
.btn-cancel:hover { border-color: #2f7d51; color: #2f7d51; }

.field-hint { font-size: 0.8rem; color: #6b7a7d; margin: 0.2rem 0 0; }
</style>
