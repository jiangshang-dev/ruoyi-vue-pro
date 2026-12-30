package cn.iocoder.yudao.module.exam.dal.mysql.favorite;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.favorite.ExamQuestionFavoriteDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExamQuestionFavoriteMapper extends BaseMapperX<ExamQuestionFavoriteDO> {

    /**
     * 按用户 + 题目查询收藏
     *
     * @param userId     用户编号
     * @param questionId 题目编号
     * @return 收藏
     */
    default ExamQuestionFavoriteDO selectByUserIdAndQuestionId(Long userId, Long questionId) {
        return selectOne(new LambdaQueryWrapperX<ExamQuestionFavoriteDO>()
                .eq(ExamQuestionFavoriteDO::getUserId, userId)
                .eq(ExamQuestionFavoriteDO::getQuestionId, questionId));
    }

}
