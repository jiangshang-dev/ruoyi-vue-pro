package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 答案展示时机枚举
 *
 * 对应字典 exam_show_answer_mode
 */
@Getter
@AllArgsConstructor
public enum ExamShowAnswerModeEnum implements ArrayValuable<Integer> {

    AFTER_SUBMIT(1, "交卷后立即显示"),
    AFTER_EXAM(2, "考试结束后显示"),
    NEVER(3, "不显示答案");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamShowAnswerModeEnum::getMode).toArray(Integer[]::new);

    /**
     * 模式
     */
    private final Integer mode;
    /**
     * 模式名称
     */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

    public static ExamShowAnswerModeEnum valueOf(Integer mode) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.mode, mode))
                .findFirst().orElse(null);
    }

}
