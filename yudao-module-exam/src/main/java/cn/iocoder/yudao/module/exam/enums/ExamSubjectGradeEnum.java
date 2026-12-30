package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考试科目级别枚举
 *
 * 对应字典 exam_subject_grade
 */
@Getter
@AllArgsConstructor
public enum ExamSubjectGradeEnum implements ArrayValuable<Integer> {

    NONE(0, "不区分"),
    PRIMARY(1, "初级"),
    INTERMEDIATE(2, "中级"),
    SENIOR(3, "高级");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ExamSubjectGradeEnum::getGrade).toArray(Integer[]::new);

    private final Integer grade;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
