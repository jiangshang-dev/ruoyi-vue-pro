package cn.iocoder.yudao.module.exam.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Exam 错误码枚举类
 *
 * exam 刷题考试，使用 1-050-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 考试大类 1-050-000-000 ==========
    ErrorCode CATEGORY_NOT_EXISTS = new ErrorCode(1_050_000_000, "考试大类不存在");
    ErrorCode CATEGORY_CODE_DUPLICATE = new ErrorCode(1_050_000_001, "考试大类编码已存在");
    ErrorCode CATEGORY_HAS_SUBJECT = new ErrorCode(1_050_000_002, "该大类下存在科目，无法删除");
    ErrorCode CATEGORY_HAS_KNOWLEDGE_POINT = new ErrorCode(1_050_000_003, "该大类下存在知识点，无法删除");

    // ========== 考试科目 1-050-001-000 ==========
    ErrorCode SUBJECT_NOT_EXISTS = new ErrorCode(1_050_001_000, "考试科目不存在");
    ErrorCode SUBJECT_CODE_DUPLICATE = new ErrorCode(1_050_001_001, "考试科目编码已存在");
    ErrorCode SUBJECT_HAS_QUESTION = new ErrorCode(1_050_001_002, "该科目下存在题目，无法删除");
    ErrorCode SUBJECT_DISABLED = new ErrorCode(1_050_001_003, "考试科目【{}】已关闭，不能作答");

    // ========== 知识点 1-050-002-000 ==========
    ErrorCode KNOWLEDGE_POINT_NOT_EXISTS = new ErrorCode(1_050_002_000, "知识点不存在");
    ErrorCode KNOWLEDGE_POINT_NAME_DUPLICATE = new ErrorCode(1_050_002_001, "同一父节点下已存在同名知识点");
    ErrorCode KNOWLEDGE_POINT_EXISTS_CHILDREN = new ErrorCode(1_050_002_002, "存在子知识点，无法删除");
    ErrorCode KNOWLEDGE_POINT_PARENT_NOT_EXISTS = new ErrorCode(1_050_002_003, "父知识点不存在");
    ErrorCode KNOWLEDGE_POINT_PARENT_ERROR = new ErrorCode(1_050_002_004, "不能设置自己为父知识点");
    ErrorCode KNOWLEDGE_POINT_HAS_QUESTION = new ErrorCode(1_050_002_005, "该知识点下存在题目，无法删除");

    // ========== 题目 1-050-003-000 ==========
    ErrorCode QUESTION_NOT_EXISTS = new ErrorCode(1_050_003_000, "题目不存在");
    ErrorCode QUESTION_OPTION_EMPTY = new ErrorCode(1_050_003_001, "选择题至少需要配置两个选项");
    ErrorCode QUESTION_ANSWER_EMPTY = new ErrorCode(1_050_003_002, "客观题必须填写标准答案");
    ErrorCode QUESTION_SUB_QUESTION_EMPTY = new ErrorCode(1_050_003_003, "案例材料题至少需要一个小问");
    ErrorCode QUESTION_TYPE_INVALID = new ErrorCode(1_050_003_004, "题目类型不合法");
    ErrorCode QUESTION_SUB_QUESTION_NOT_EXISTS = new ErrorCode(1_050_003_005, "案例小问不存在");
    ErrorCode QUESTION_HAS_PARENT = new ErrorCode(1_050_003_006, "案例小问不能单独设置父题目");

    // ========== 试卷 1-050-004-000 ==========
    ErrorCode PAPER_NOT_EXISTS = new ErrorCode(1_050_004_000, "试卷不存在");
    ErrorCode PAPER_QUESTION_EMPTY = new ErrorCode(1_050_004_001, "试卷至少需要一道题目");
    ErrorCode PAPER_DISABLED = new ErrorCode(1_050_004_002, "试卷【{}】已关闭，不能作答");
    ErrorCode PAPER_NOT_PUBLISHED = new ErrorCode(1_050_004_003, "试卷尚未发布，不能作答");

    // ========== 考试记录 1-050-005-000 ==========
    ErrorCode RECORD_NOT_EXISTS = new ErrorCode(1_050_005_000, "作答记录不存在");
    ErrorCode RECORD_NOT_BELONG_TO_YOU = new ErrorCode(1_050_005_001, "无权访问该作答记录");
    ErrorCode RECORD_NOT_ANSWERING = new ErrorCode(1_050_005_002, "该作答记录不是作答中状态，不能操作");
    ErrorCode RECORD_ALREADY_SUBMITTED = new ErrorCode(1_050_005_003, "该作答记录已交卷");
    ErrorCode RECORD_DEADLINE_EXCEEDED = new ErrorCode(1_050_005_004, "已超过截止时间，无法继续作答");
    ErrorCode RECORD_ANSWER_NOT_EXISTS = new ErrorCode(1_050_005_005, "答题明细不存在");
    ErrorCode RECORD_NO_QUESTION = new ErrorCode(1_050_005_006, "该范围下没有可练习的题目");

    // ========== 阅卷 1-050-006-000 ==========
    ErrorCode REVIEW_ANSWER_NOT_SUBJECTIVE = new ErrorCode(1_050_006_000, "该题不是主观题，无需阅卷");
    ErrorCode REVIEW_ANSWER_REVIEWED = new ErrorCode(1_050_006_001, "该题已阅卷，不能重复阅卷");
    ErrorCode REVIEW_SCORE_EXCEED = new ErrorCode(1_050_006_002, "得分不能超过该题满分");

    // ========== 错题本 / 收藏 1-050-007-000 ==========
    ErrorCode WRONG_QUESTION_NOT_EXISTS = new ErrorCode(1_050_007_000, "错题不存在");
    ErrorCode FAVORITE_NOT_EXISTS = new ErrorCode(1_050_007_001, "收藏记录不存在");

    // ========== 邮箱认证 / 学员资料 / 积分体系 1-050-008-000 ==========
    ErrorCode AUTH_EMAIL_CODE_SEND_TOO_FREQUENT = new ErrorCode(1_050_008_000, "验证码发送过于频繁，请稍后再试");
    ErrorCode AUTH_EMAIL_CODE_ERROR = new ErrorCode(1_050_008_001, "验证码错误或已过期");
    ErrorCode AUTH_EMAIL_SEND_FAIL = new ErrorCode(1_050_008_002, "邮件发送失败，请稍后重试或联系管理员");
    ErrorCode LEARNER_USER_NOT_EXISTS = new ErrorCode(1_050_008_003, "学员用户不存在");
    ErrorCode AUTH_USER_CREATE_FAIL = new ErrorCode(1_050_008_004, "学员账号创建失败，请稍后重试");

}
