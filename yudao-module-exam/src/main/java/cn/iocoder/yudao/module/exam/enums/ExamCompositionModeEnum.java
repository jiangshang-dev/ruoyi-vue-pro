package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 组卷方式枚举
 *
 * 对应字典 exam_composition_mode
 */
@Getter
@AllArgsConstructor
public enum ExamCompositionModeEnum implements ArrayValuable<Integer> {

    MANUAL(1, "手动组卷"),
    RULE(2, "规则组卷");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamCompositionModeEnum::getMode).toArray(Integer[]::new);

    private final Integer mode;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
