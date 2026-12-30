package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 题目 / 试卷难度枚举
 *
 * 对应字典 exam_difficulty
 */
@Getter
@AllArgsConstructor
public enum ExamDifficultyEnum implements ArrayValuable<Integer> {

    EASY(1, "容易"),
    MEDIUM(2, "中等"),
    HARD(3, "困难");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamDifficultyEnum::getDifficulty).toArray(Integer[]::new);

    private final Integer difficulty;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
