<script setup>
import { computed } from 'vue'
import { CircleCheckFilled, CircleCloseFilled, MagicStick } from '@element-plus/icons-vue'
import { questionTypeLabel, questionTypeTag } from '@/utils/exam-dict'

const props = defineProps({
  answers: { type: Array, default: () => [] },
  showAnswer: { type: Boolean, default: true },
  // 单题模式下传入当前题在完整列表中的下标，保证题号与答题卡一致
  startIndex: { type: Number, default: 0 }
})

const sortedAnswers = computed(() =>
  [...(props.answers || [])].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))
)

function selectedKeys(userAnswer) {
  if (!userAnswer) return []
  const matched = String(userAnswer).toUpperCase().match(/[A-Z]/g)
  return matched ? Array.from(new Set(matched)) : []
}

function fillAnswers(userAnswer) {
  if (!userAnswer) return []
  return String(userAnswer).split('||').map((item) => item.trim())
}

function optionClass(answer, optionKey, isCorrect) {
  const selected = selectedKeys(answer.userAnswer).includes(String(optionKey).toUpperCase())
  return {
    'is-selected': selected,
    'is-correct': props.showAnswer && isCorrect,
    'is-wrong': props.showAnswer && selected && !isCorrect
  }
}

function isHtmlContent(text) {
  return !!text && /<\/?[a-z][\s\S]*>/i.test(String(text))
}

function scoreTagType(answer) {
  if (answer.questionType === 5) return 'info'
  if (answer.reviewStatus === 10) return 'warning'
  if (answer.isCorrect === true) return 'success'
  if (answer.isCorrect === false) return 'danger'
  return 'info'
}
</script>

<template>
  <div class="review-list">
    <div v-for="(answer, index) in sortedAnswers" :key="answer.id" class="review-card lx-card">
      <div class="review-head">
        <span class="q-no">{{ startIndex + index + 1 }}</span>
        <el-tag :type="questionTypeTag(answer.questionType)" size="small">
          {{ questionTypeLabel(answer.questionType) }}
        </el-tag>
        <el-tag :type="scoreTagType(answer)" size="small" class="ml8">
          <template v-if="answer.questionType === 5">材料题</template>
          <template v-else-if="answer.reviewStatus === 10">待阅卷</template>
          <template v-else>
            得分 {{ answer.score ?? answer.autoScore ?? 0 }} / {{ answer.fullScore ?? 0 }}
          </template>
        </el-tag>
        <el-tag v-if="answer.isCorrect === true" type="success" size="small" class="ml6">回答正确</el-tag>
        <el-tag v-else-if="answer.isCorrect === false" type="danger" size="small" class="ml6">回答错误</el-tag>
      </div>

      <div class="review-content exam-html" v-html="answer.questionContent" />

      <!-- 选项 -->
      <div v-if="answer.options && answer.options.length > 0" class="option-list">
        <div
          v-for="option in answer.options"
          :key="option.optionKey"
          class="option-item"
          :class="optionClass(answer, option.optionKey, option.isCorrect)"
        >
          <span class="option-key">{{ option.optionKey }}</span>
          <span class="option-content exam-html" v-html="option.content" />
          <el-icon v-if="showAnswer && option.isCorrect" class="option-icon correct">
            <CircleCheckFilled />
          </el-icon>
          <el-icon
            v-else-if="
              showAnswer &&
              selectedKeys(answer.userAnswer).includes(String(option.optionKey).toUpperCase()) &&
              !option.isCorrect
            "
            class="option-icon wrong"
          >
            <CircleCloseFilled />
          </el-icon>
        </div>
      </div>

      <!-- 填空 -->
      <div v-else-if="answer.questionType === 4" class="fill-answer">
        <div v-for="(val, i) in fillAnswers(answer.userAnswer)" :key="i" class="fill-item">
          <span class="answer-label">第 {{ i + 1 }} 空：</span>
          <span :class="showAnswer && answer.isCorrect === false ? 'wrong-text' : 'blue-text'">
            {{ val || '（未作答）' }}
          </span>
        </div>
        <div v-if="!answer.userAnswer" class="muted">（未作答）</div>
      </div>

      <!-- 主观题 -->
      <div v-else-if="[6, 7].includes(answer.questionType)" class="subjective-answer">
        <div class="answer-label">考生作答：</div>
        <div v-if="isHtmlContent(answer.userAnswer)" class="exam-html answer-box" v-html="answer.userAnswer" />
        <div v-else class="answer-box answer-text">{{ answer.userAnswer || '（未作答）' }}</div>
      </div>

      <!-- 其他 -->
      <div v-else-if="answer.questionType !== 5" class="raw-answer">
        <span class="answer-label">我的答案：</span>
        <span class="strong">{{ answer.userAnswer || '（未作答）' }}</span>
      </div>

      <!-- 正确答案与解析 -->
      <template v-if="showAnswer && answer.questionType !== 5">
        <div v-if="answer.questionAnswer" class="correct-answer">
          <span class="answer-label">正确答案：</span>
          <span class="correct-text strong">{{ answer.questionAnswer }}</span>
        </div>
        <div v-if="answer.hitPoints" class="hit-points">
          <span class="answer-label">得分点：</span>{{ answer.hitPoints }}
        </div>
        <div v-if="answer.analysis" class="analysis-box">
          <div class="analysis-title">
            <el-icon><MagicStick /></el-icon>
            答案解析
          </div>
          <div class="exam-html" v-html="answer.analysis" />
        </div>
        <div v-if="answer.reviewRemark" class="review-remark">
          <span class="answer-label">阅卷评语：</span>{{ answer.reviewRemark }}
        </div>
      </template>
    </div>

    <el-empty v-if="sortedAnswers.length === 0" description="暂无答题明细" />
  </div>
</template>

<style scoped>
.review-card {
  padding: 16px;
  margin-bottom: 14px;
}
.review-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}
.ml8 {
  margin-left: 2px;
}
.ml6 {
  margin-left: 0;
}
.q-no {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  font-size: 13px;
  font-weight: 800;
  color: #fff;
  background: var(--brand-blue);
  border-radius: 8px;
}
.review-content {
  font-size: 15px;
  line-height: 1.9;
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}
.option-item {
  display: flex;
  align-items: flex-start;
  padding: 10px 14px;
  font-size: 14px;
  line-height: 1.7;
  background: #f7f8fa;
  border: 1px solid transparent;
  border-radius: 12px;
}
.option-key {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  margin-right: 10px;
  font-size: 13px;
  font-weight: 800;
  color: var(--text-regular);
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: 50%;
}
.option-content {
  flex: 1;
}
.option-icon {
  margin-left: 8px;
  margin-top: 3px;
  font-size: 18px;
}
.option-icon.correct {
  color: var(--el-color-success);
}
.option-icon.wrong {
  color: var(--el-color-danger);
}
.option-item.is-selected {
  background: var(--brand-blue-light);
  border-color: #9fdcf0;
}
.option-item.is-selected .option-key {
  color: #fff;
  background: var(--brand-blue);
  border-color: var(--brand-blue);
}
.option-item.is-correct {
  background: var(--el-color-success-light-9);
  border-color: var(--el-color-success-light-5);
}
.option-item.is-correct .option-key {
  color: #fff;
  background: var(--el-color-success);
  border-color: var(--el-color-success);
}
.option-item.is-wrong {
  background: var(--el-color-danger-light-9);
  border-color: var(--el-color-danger-light-5);
}
.option-item.is-wrong .option-key {
  color: #fff;
  background: var(--el-color-danger);
  border-color: var(--el-color-danger);
}

.answer-label {
  font-weight: 700;
  color: var(--text-main);
}
.raw-answer,
.fill-answer,
.subjective-answer,
.correct-answer,
.hit-points {
  margin-top: 12px;
  font-size: 14px;
  line-height: 1.8;
}
.answer-box {
  padding: 10px 14px;
  margin-top: 6px;
  background: #f7f8fa;
  border-radius: 10px;
}
.answer-text {
  white-space: pre-wrap;
}
.fill-item {
  padding: 3px 0;
}
.strong {
  font-weight: 700;
}
.blue-text {
  color: var(--brand-blue);
}
.correct-text {
  color: var(--el-color-success);
}
.wrong-text {
  color: var(--el-color-danger);
}
.muted {
  color: var(--text-secondary);
}
.hit-points {
  color: var(--text-regular);
}
.analysis-box {
  padding: 12px 16px;
  margin-top: 14px;
  font-size: 14px;
  line-height: 1.8;
  background: #fff8e6;
  border-radius: 12px;
}
.analysis-title {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 6px;
  font-weight: 800;
  color: #b88230;
}
.review-remark {
  margin-top: 12px;
  font-size: 14px;
  color: #b88230;
}
</style>
