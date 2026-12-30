package cn.iocoder.yudao.module.exam.dal.mysql.wrongquestion;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.wrongquestion.ExamWrongQuestionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamWrongQuestionMapper extends BaseMapperX<ExamWrongQuestionDO> {

    /**
     * 按用户 + 题目查询错题
     *
     * @param userId     用户编号
     * @param questionId 题目编号
     * @return 错题
     */
    default ExamWrongQuestionDO selectByUserIdAndQuestionId(Long userId, Long questionId) {
        return selectOne(new LambdaQueryWrapperX<ExamWrongQuestionDO>()
                .eq(ExamWrongQuestionDO::getUserId, userId)
                .eq(ExamWrongQuestionDO::getQuestionId, questionId));
    }

    /**
     * 按用户查询错题列表，按 id 倒序
     *
     * @param userId 用户编号
     * @return 错题列表
     */
    default List<ExamWrongQuestionDO> selectListByUserId(Long userId) {
        return selectList(new LambdaQueryWrapperX<ExamWrongQuestionDO>()
                .eq(ExamWrongQuestionDO::getUserId, userId)
                .orderByDesc(ExamWrongQuestionDO::getId));
    }

}
