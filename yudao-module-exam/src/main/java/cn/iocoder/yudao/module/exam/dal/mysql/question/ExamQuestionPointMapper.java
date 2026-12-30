package cn.iocoder.yudao.module.exam.dal.mysql.question;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionPointDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface ExamQuestionPointMapper extends BaseMapperX<ExamQuestionPointDO> {

    /**
     * 按题目编号查询得分点列表，按 sort 升序
     *
     * @param questionId 题目编号
     * @return 得分点列表
     */
    default List<ExamQuestionPointDO> selectListByQuestionId(Long questionId) {
        return selectList(new LambdaQueryWrapperX<ExamQuestionPointDO>()
                .eq(ExamQuestionPointDO::getQuestionId, questionId)
                .orderByAsc(ExamQuestionPointDO::getSort));
    }

    /**
     * 按题目编号集合查询得分点列表，按 sort 升序
     *
     * @param questionIds 题目编号集合
     * @return 得分点列表
     */
    default List<ExamQuestionPointDO> selectListByQuestionIds(Collection<Long> questionIds) {
        if (CollUtil.isEmpty(questionIds)) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<ExamQuestionPointDO>()
                .in(ExamQuestionPointDO::getQuestionId, questionIds)
                .orderByAsc(ExamQuestionPointDO::getSort));
    }

}
