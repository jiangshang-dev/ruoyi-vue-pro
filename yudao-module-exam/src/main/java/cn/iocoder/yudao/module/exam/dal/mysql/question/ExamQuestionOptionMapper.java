package cn.iocoder.yudao.module.exam.dal.mysql.question;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionOptionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface ExamQuestionOptionMapper extends BaseMapperX<ExamQuestionOptionDO> {

    /**
     * 按题目编号集合查询选项列表，按 sort 升序
     *
     * @param questionIds 题目编号集合
     * @return 选项列表
     */
    default List<ExamQuestionOptionDO> selectListByQuestionIds(Collection<Long> questionIds) {
        if (CollUtil.isEmpty(questionIds)) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<ExamQuestionOptionDO>()
                .in(ExamQuestionOptionDO::getQuestionId, questionIds)
                .orderByAsc(ExamQuestionOptionDO::getSort));
    }

    /**
     * 按题目编号查询选项列表，按 sort 升序
     *
     * @param questionId 题目编号
     * @return 选项列表
     */
    default List<ExamQuestionOptionDO> selectListByQuestionId(Long questionId) {
        return selectList(new LambdaQueryWrapperX<ExamQuestionOptionDO>()
                .eq(ExamQuestionOptionDO::getQuestionId, questionId)
                .orderByAsc(ExamQuestionOptionDO::getSort));
    }

}
