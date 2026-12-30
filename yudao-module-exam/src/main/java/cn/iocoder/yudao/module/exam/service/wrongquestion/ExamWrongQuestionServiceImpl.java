package cn.iocoder.yudao.module.exam.service.wrongquestion;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionUpdateReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.wrongquestion.ExamWrongQuestionDO;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.wrongquestion.ExamWrongQuestionMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.WRONG_QUESTION_NOT_EXISTS;

/**
 * 错题本 Service 实现类
 */
@Service
@Validated
public class ExamWrongQuestionServiceImpl implements ExamWrongQuestionService {

    @Resource
    private ExamWrongQuestionMapper wrongQuestionMapper;
    @Resource
    private ExamQuestionMapper questionMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamKnowledgePointMapper knowledgePointMapper;

    @Override
    public PageResult<ExamWrongQuestionRespVO> getWrongQuestionPage(ExamWrongQuestionPageReqVO pageReqVO) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        PageResult<ExamWrongQuestionDO> pageResult = wrongQuestionMapper.selectPage(pageReqVO,
                new LambdaQueryWrapperX<ExamWrongQuestionDO>()
                        .eq(ExamWrongQuestionDO::getUserId, userId)
                        .eqIfPresent(ExamWrongQuestionDO::getSubjectId, pageReqVO.getSubjectId())
                        .eqIfPresent(ExamWrongQuestionDO::getKnowledgePointId, pageReqVO.getKnowledgePointId())
                        .eqIfPresent(ExamWrongQuestionDO::getQuestionId, pageReqVO.getQuestionId())
                        .eqIfPresent(ExamWrongQuestionDO::getMastered, pageReqVO.getMastered())
                        .orderByDesc(ExamWrongQuestionDO::getLastWrongTime)
                        .orderByDesc(ExamWrongQuestionDO::getId));
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamWrongQuestionRespVO> list = BeanUtils.toBean(pageResult.getList(), ExamWrongQuestionRespVO.class);
        fillQuestionAndSubject(list);
        return new PageResult<>(list, pageResult.getTotal());
    }

    /**
     * 填充题目题干、标准答案、解析，以及科目 / 知识点名称
     */
    private void fillQuestionAndSubject(List<ExamWrongQuestionRespVO> list) {
        Set<Long> questionIds = list.stream().map(ExamWrongQuestionRespVO::getQuestionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamQuestionDO> questionMap = CollUtil.isEmpty(questionIds) ? Collections.emptyMap()
                : convertMap(questionMapper.selectByIds(questionIds), ExamQuestionDO::getId);
        Set<Long> subjectIds = list.stream().map(ExamWrongQuestionRespVO::getSubjectId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamSubjectDO> subjectMap = CollUtil.isEmpty(subjectIds) ? Collections.emptyMap()
                : convertMap(subjectMapper.selectByIds(subjectIds), ExamSubjectDO::getId);
        Set<Long> knowledgePointIds = list.stream().map(ExamWrongQuestionRespVO::getKnowledgePointId)
                .filter(id -> id != null && id > 0).collect(Collectors.toSet());
        Map<Long, ExamKnowledgePointDO> knowledgePointMap = CollUtil.isEmpty(knowledgePointIds) ? Collections.emptyMap()
                : convertMap(knowledgePointMapper.selectByIds(knowledgePointIds), ExamKnowledgePointDO::getId);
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
            ExamKnowledgePointDO knowledgePoint = knowledgePointMap.get(item.getKnowledgePointId());
            if (knowledgePoint != null) {
                item.setKnowledgePointName(knowledgePoint.getName());
            }
        });
    }

    @Override
    public void updateWrongQuestion(ExamWrongQuestionUpdateReqVO updateReqVO) {
        validateWrongQuestionExists(updateReqVO.getId());
        ExamWrongQuestionDO updateObj = new ExamWrongQuestionDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setMastered(updateReqVO.getMastered());
        updateObj.setRemark(updateReqVO.getRemark());
        wrongQuestionMapper.updateById(updateObj);
    }

    @Override
    public void deleteWrongQuestion(Long id) {
        validateWrongQuestionExists(id);
        wrongQuestionMapper.deleteById(id);
    }

    @Override
    public void deleteWrongQuestionList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        wrongQuestionMapper.deleteByIds(ids);
    }

    @Override
    public Long getUnmasteredCount(Long subjectId) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        return wrongQuestionMapper.selectCount(new LambdaQueryWrapperX<ExamWrongQuestionDO>()
                .eq(ExamWrongQuestionDO::getUserId, userId)
                .eqIfPresent(ExamWrongQuestionDO::getSubjectId, subjectId)
                .eq(ExamWrongQuestionDO::getMastered, false));
    }

    private void validateWrongQuestionExists(Long id) {
        ExamWrongQuestionDO wrongQuestion = wrongQuestionMapper.selectById(id);
        if (wrongQuestion == null) {
            throw exception(WRONG_QUESTION_NOT_EXISTS);
        }
        if (!Objects.equals(wrongQuestion.getUserId(), SecurityFrameworkUtils.getLoginUserId())) {
            throw exception(WRONG_QUESTION_NOT_EXISTS);
        }
    }

}
