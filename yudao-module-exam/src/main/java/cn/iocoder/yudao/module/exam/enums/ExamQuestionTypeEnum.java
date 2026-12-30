package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 题目类型枚举
 *
 * 对应字典 exam_question_type
 */
@Getter
@AllArgsConstructor
public enum ExamQuestionTypeEnum implements ArrayValuable<Integer> {

    SINGLE_CHOICE(1, "单选题"),
    MULTIPLE_CHOICE(2, "多选题"),
    TRUE_FALSE(3, "判断题"),
    FILL_BLANK(4, "填空题"),
    CASE_MATERIAL(5, "案例材料"),
    CASE_QUESTION(6, "案例小问"),
    ESSAY(7, "论文题");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamQuestionTypeEnum::getType).toArray(Integer[]::new);

    /**
     * 题目类型
     */
    private final Integer type;
    /**
     * 类型名称
     */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

    public static ExamQuestionTypeEnum valueOf(Integer type) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.type, type))
                .findFirst().orElse(null);
    }

    /**
     * 是否客观题：单选、多选、判断、填空，交卷时可直接判分
     */
    public static boolean isObjective(Integer type) {
        return Objects.equals(SINGLE_CHOICE.type, type) || Objects.equals(MULTIPLE_CHOICE.type, type)
                || Objects.equals(TRUE_FALSE.type, type) || Objects.equals(FILL_BLANK.type, type);
    }

    /**
     * 是否为主观题：案例小问、论文题，需要关键词自动评分 + 人工复核
     */
    public static boolean isSubjective(Integer type) {
        return Objects.equals(CASE_QUESTION.type, type) || Objects.equals(ESSAY.type, type);
    }

}
