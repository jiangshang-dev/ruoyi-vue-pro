package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 题目来源枚举
 *
 * 对应字典 exam_question_source
 */
@Getter
@AllArgsConstructor
public enum ExamQuestionSourceEnum implements ArrayValuable<Integer> {

    REAL_EXAM(1, "历年真题"),
    MOCK_EXAM(2, "模拟试题"),
    TEXTBOOK(3, "教材习题"),
    SELF_MADE(4, "自编题目");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamQuestionSourceEnum::getSource).toArray(Integer[]::new);

    private final Integer source;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
