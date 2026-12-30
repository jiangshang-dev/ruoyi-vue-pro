package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 作答记录类型枚举
 *
 * 对应字典 exam_record_type
 */
@Getter
@AllArgsConstructor
public enum ExamRecordTypeEnum implements ArrayValuable<Integer> {

    EXAM(1, "考试"),
    PRACTICE(2, "练习");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamRecordTypeEnum::getType).toArray(Integer[]::new);

    /**
     * 类型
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

    public static ExamRecordTypeEnum valueOf(Integer type) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.type, type))
                .findFirst().orElse(null);
    }

}
