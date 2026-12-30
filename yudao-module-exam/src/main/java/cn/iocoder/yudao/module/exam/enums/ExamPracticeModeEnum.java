package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 练习模式枚举
 *
 * 对应字典 exam_practice_mode
 */
@Getter
@AllArgsConstructor
public enum ExamPracticeModeEnum implements ArrayValuable<Integer> {

    CHAPTER(1, "章节练习"),
    RANDOM(2, "随机练习"),
    REAL_PAPER(3, "真题练习"),
    WRONG_REDO(4, "错题重做"),
    FAVORITE(5, "收藏练习");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamPracticeModeEnum::getMode).toArray(Integer[]::new);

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

    public static ExamPracticeModeEnum valueOf(Integer mode) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.mode, mode))
                .findFirst().orElse(null);
    }

}
