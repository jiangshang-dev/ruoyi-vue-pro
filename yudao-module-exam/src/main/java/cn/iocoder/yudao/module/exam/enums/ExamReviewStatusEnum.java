package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 阅卷状态枚举
 *
 * 对应字典 exam_review_status
 */
@Getter
@AllArgsConstructor
public enum ExamReviewStatusEnum implements ArrayValuable<Integer> {

    NO_NEED(0, "无需阅卷"),
    PENDING(10, "待阅卷"),
    REVIEWED(20, "已阅卷");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamReviewStatusEnum::getStatus).toArray(Integer[]::new);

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

    public static ExamReviewStatusEnum valueOf(Integer status) {
        return Arrays.stream(values()).filter(item -> Objects.equals(item.status, status))
                .findFirst().orElse(null);
    }

}
