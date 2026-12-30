package cn.iocoder.yudao.module.exam.service.favorite;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoritePageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoriteRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.favorite.ExamQuestionFavoriteDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.favorite.ExamQuestionFavoriteMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.FAVORITE_NOT_EXISTS;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.QUESTION_NOT_EXISTS;

/**
 * 题目收藏 Service 实现类
 */
@Service
@Validated
public class ExamQuestionFavoriteServiceImpl implements ExamQuestionFavoriteService {

    @Resource
    private ExamQuestionFavoriteMapper favoriteMapper;
    @Resource
    private ExamQuestionMapper questionMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;

    @Override
    public PageResult<ExamQuestionFavoriteRespVO> getFavoritePage(ExamQuestionFavoritePageReqVO pageReqVO) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        LambdaQueryWrapperX<ExamQuestionFavoriteDO> wrapper = new LambdaQueryWrapperX<ExamQuestionFavoriteDO>()
                .eq(ExamQuestionFavoriteDO::getUserId, userId)
                .eqIfPresent(ExamQuestionFavoriteDO::getSubjectId, pageReqVO.getSubjectId())
                .orderByDesc(ExamQuestionFavoriteDO::getId);
        // 题型属于题目表，通过子查询过滤
        if (pageReqVO.getQuestionType() != null) {
            wrapper.apply("EXISTS (SELECT 1 FROM exam_question q WHERE q.id = exam_question_favorite.question_id"
                            + " AND q.deleted = 0 AND q.type = {0})",
                    pageReqVO.getQuestionType());
        }
        PageResult<ExamQuestionFavoriteDO> pageResult = favoriteMapper.selectPage(pageReqVO, wrapper);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamQuestionFavoriteRespVO> list = BeanUtils.toBean(pageResult.getList(),
                ExamQuestionFavoriteRespVO.class);
        // 填充题目与科目信息
        Set<Long> questionIds = list.stream().map(ExamQuestionFavoriteRespVO::getQuestionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamQuestionDO> questionMap = CollUtil.isEmpty(questionIds) ? Collections.emptyMap()
                : convertMap(questionMapper.selectByIds(questionIds), ExamQuestionDO::getId);
        Set<Long> subjectIds = list.stream().map(ExamQuestionFavoriteRespVO::getSubjectId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamSubjectDO> subjectMap = CollUtil.isEmpty(subjectIds) ? Collections.emptyMap()
                : convertMap(subjectMapper.selectByIds(subjectIds), ExamSubjectDO::getId);
        list.forEach(item -> {
            ExamQuestionDO question = questionMap.get(item.getQuestionId());
            if (question != null) {
                item.setQuestionType(question.getType());
                item.setDifficulty(question.getDifficulty());
                item.setQuestionContent(question.getContent());
                item.setQuestionAnswer(question.getAnswer());
                item.setAnalysis(question.getAnalysis());
            }
            ExamSubjectDO subject = subjectMap.get(item.getSubjectId());
            if (subject != null) {
                item.setSubjectName(subject.getName());
            }
        });
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public Boolean toggleFavorite(Long questionId) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        ExamQuestionFavoriteDO favorite = favoriteMapper.selectByUserIdAndQuestionId(userId, questionId);
        if (favorite != null) {
            favoriteMapper.deleteById(favorite.getId());
            return false;
        }
        ExamQuestionDO question = questionMapper.selectById(questionId);
        if (question == null) {
            throw exception(QUESTION_NOT_EXISTS);
        }
        ExamQuestionFavoriteDO createObj = new ExamQuestionFavoriteDO();
        createObj.setUserId(userId);
        createObj.setSubjectId(question.getSubjectId());
        createObj.setQuestionId(questionId);
        favoriteMapper.insert(createObj);
        return true;
    }

    @Override
    public void deleteFavorite(Long id) {
        ExamQuestionFavoriteDO favorite = favoriteMapper.selectById(id);
        if (favorite == null
                || !Objects.equals(favorite.getUserId(), SecurityFrameworkUtils.getLoginUserId())) {
            throw exception(FAVORITE_NOT_EXISTS);
        }
        favoriteMapper.deleteById(id);
    }

    @Override
    public Boolean isFavorite(Long questionId) {
        return favoriteMapper.selectByUserIdAndQuestionId(SecurityFrameworkUtils.getLoginUserId(), questionId) != null;
    }

}
