package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 作答记录状态枚举
 *
 * 对应字典 exam_record_status
 */
@Getter
@AllArgsConstructor
public enum ExamRecordStatusEnum implements ArrayValuable<Integer> {

    ANSWERING(0, "作答中"),
    PENDING_REVIEW(10, "待阅卷"),
    FINISHED(20, "已完成"),
    EXPIRED(30, "已过期");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamRecordStatusEnum::getStatus).toArray(Integer[]::new);

    /**
     * 状态
     */
    private final Integer status;
    /**
     * 状态名称
     */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

    public static ExamRecordStatusEnum valueOf(Integer status) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.status, status))
                .findFirst().orElse(null);
    }

}
