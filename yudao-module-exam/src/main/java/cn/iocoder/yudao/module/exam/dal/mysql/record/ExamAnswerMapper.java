package cn.iocoder.yudao.module.exam.dal.mysql.record;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewPageReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamAnswerDO;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface ExamAnswerMapper extends BaseMapperX<ExamAnswerDO> {

    /**
     * 按记录编号查询答题明细列表，按 sort 升序、id 升序
     *
     * @param recordId 记录编号
     * @return 答题明细列表
     */
    default List<ExamAnswerDO> selectListByRecordId(Long recordId) {
        return selectList(new LambdaQueryWrapperX<ExamAnswerDO>()
                .eq(ExamAnswerDO::getRecordId, recordId)
                .orderByAsc(ExamAnswerDO::getSort)
                .orderByAsc(ExamAnswerDO::getId));
    }

    /**
     * 按记录编号集合查询答题明细列表，按 sort 升序、id 升序
     *
     * @param recordIds 记录编号集合
     * @return 答题明细列表
     */
    default List<ExamAnswerDO> selectListByRecordIds(Collection<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<ExamAnswerDO>()
                .in(ExamAnswerDO::getRecordId, recordIds)
                .orderByAsc(ExamAnswerDO::getSort)
                .orderByAsc(ExamAnswerDO::getId));
    }

    /**
     * 分页查询待阅卷 / 已阅卷的答题明细，按记录编号升序、题目顺序升序
     *
     * @param reqVO 分页查询条件
     * @return 答题明细分页
     */
    default PageResult<ExamAnswerDO> selectReviewPage(ExamReviewPageReqVO reqVO) {
        LambdaQueryWrapperX<ExamAnswerDO> wrapper = new LambdaQueryWrapperX<ExamAnswerDO>()
                .eqIfPresent(ExamAnswerDO::getRecordId, reqVO.getRecordId())
                .eqIfPresent(ExamAnswerDO::getSubjectId, reqVO.getSubjectId())
                .eqIfPresent(ExamAnswerDO::getQuestionType, reqVO.getQuestionType())
                .eqIfPresent(ExamAnswerDO::getReviewStatus, reqVO.getReviewStatus());
        // 未指定题型时，默认只查询主观题（案例小问、论文题）
        if (reqVO.getQuestionType() == null) {
            wrapper.in(ExamAnswerDO::getQuestionType, ExamQuestionTypeEnum.CASE_QUESTION.getType(),
                    ExamQuestionTypeEnum.ESSAY.getType());
        }
        // 考生、交卷时间属于作答记录（exam_record），通过子查询过滤
        if (reqVO.getUserId() != null) {
            wrapper.apply("EXISTS (SELECT 1 FROM exam_record r WHERE r.id = exam_answer.record_id"
                    + " AND r.deleted = 0 AND r.user_id = {0})", reqVO.getUserId());
        }
        LocalDateTime[] submitTime = reqVO.getSubmitTime();
        if (ArrayUtil.isNotEmpty(submitTime) && submitTime.length > 1) {
            wrapper.apply("EXISTS (SELECT 1 FROM exam_record r WHERE r.id = exam_answer.record_id"
                            + " AND r.deleted = 0 AND r.submit_time >= {0} AND r.submit_time <= {1})",
                    submitTime[0], submitTime[1]);
        }
        wrapper.orderByAsc(ExamAnswerDO::getRecordId)
                .orderByAsc(ExamAnswerDO::getSort);
        return selectPage(reqVO, wrapper);
    }

    /**
     * 按记录编号 + 题目编号查询答题明细
     *
     * @param recordId   记录编号
     * @param questionId 题目编号
     * @return 答题明细
     */
    default ExamAnswerDO selectByRecordIdAndQuestionId(Long recordId, Long questionId) {
        return selectOne(new LambdaQueryWrapperX<ExamAnswerDO>()
                .eq(ExamAnswerDO::getRecordId, recordId)
                .eq(ExamAnswerDO::getQuestionId, questionId));
    }

    /**
     * 按记录编号删除答题明细
     *
     * @param recordId 记录编号
     * @return 删除条数
     */
    default int deleteByRecordId(Long recordId) {
        return delete(new LambdaQueryWrapperX<ExamAnswerDO>()
                .eq(ExamAnswerDO::getRecordId, recordId));
    }

}
