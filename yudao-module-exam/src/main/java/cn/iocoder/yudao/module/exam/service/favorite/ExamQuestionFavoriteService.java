package cn.iocoder.yudao.module.exam.service.favorite;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoritePageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoriteRespVO;

/**
 * 题目收藏 Service 接口
 */
public interface ExamQuestionFavoriteService {

    /**
     * 获得当前登录用户的收藏分页
     *
     * @param pageReqVO 分页查询
     * @return 收藏分页
     */
    PageResult<ExamQuestionFavoriteRespVO> getFavoritePage(ExamQuestionFavoritePageReqVO pageReqVO);

    /**
     * 切换收藏状态：已收藏则取消，未收藏则收藏
     *
     * @param questionId 题目编号
     * @return 切换后是否已收藏
     */
    Boolean toggleFavorite(Long questionId);

    /**
     * 取消收藏
     *
     * @param id 收藏编号
     */
    void deleteFavorite(Long id);

    /**
     * 判断当前登录用户是否已收藏某题
     *
     * @param questionId 题目编号
     * @return 是否已收藏
     */
    Boolean isFavorite(Long questionId);

}
