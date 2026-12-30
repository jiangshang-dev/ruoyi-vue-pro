package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 试卷类型枚举
 *
 * 对应字典 exam_paper_type
 */
@Getter
@AllArgsConstructor
public enum ExamPaperTypeEnum implements ArrayValuable<Integer> {

    REAL_PAPER(1, "历年真题"),
    MOCK_PAPER(2, "模拟试卷"),
    CHAPTER_PRACTICE(3, "章节练习"),
    SPECIAL_TRAINING(4, "专项训练"),
    DAILY_PRACTICE(5, "每日一练");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamPaperTypeEnum::getType).toArray(Integer[]::new);

    private final Integer type;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
