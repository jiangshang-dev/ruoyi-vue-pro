package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 得分点关键词匹配方式枚举
 *
 * 对应字典 exam_keyword_mode
 */
@Getter
@AllArgsConstructor
public enum ExamKeywordModeEnum implements ArrayValuable<Integer> {

    ANY(1, "任一命中"),
    ALL(2, "全部命中"),
    REGEX(3, "正则匹配");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamKeywordModeEnum::getMode).toArray(Integer[]::new);

    /**
     * 匹配方式
     */
    private final Integer mode;
    /**
     * 匹配方式名称
     */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

    public static ExamKeywordModeEnum valueOf(Integer mode) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.mode, mode))
                .findFirst().orElse(null);
    }

}
