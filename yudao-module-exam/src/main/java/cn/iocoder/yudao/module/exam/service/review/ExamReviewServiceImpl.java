package cn.iocoder.yudao.module.exam.service.review;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.*;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamAnswerDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.record.ExamAnswerMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.record.ExamRecordMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamReviewStatusEnum;
import cn.iocoder.yudao.module.exam.service.record.ExamRecordService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 阅卷 Service 实现类
 */
@Service
@Validated
public class ExamReviewServiceImpl implements ExamReviewService {

    @Resource
    private ExamAnswerMapper answerMapper;
    @Resource
    private ExamRecordMapper recordMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamRecordService examRecordService;

    @Override
    public PageResult<ExamReviewRespVO> getReviewPage(ExamReviewPageReqVO pageReqVO) {
        PageResult<ExamAnswerDO> pageResult = answerMapper.selectReviewPage(pageReqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamReviewRespVO> list = BeanUtils.toBean(pageResult.getList(), ExamReviewRespVO.class);
        fillRecordAndSubject(list);
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public List<ExamReviewRespVO> getReviewListByRecordId(Long recordId) {
        List<ExamAnswerDO> answers = answerMapper.selectListByRecordId(recordId);
        List<ExamReviewRespVO> list = BeanUtils.toBean(answers, ExamReviewRespVO.class);
        fillRecordAndSubject(list);
        return list;
    }

    /**
     * 填充作答记录信息（考生、试卷、交卷时间）与科目名称
     */
    private void fillRecordAndSubject(List<ExamReviewRespVO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        Set<Long> recordIds = list.stream().map(ExamReviewRespVO::getRecordId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamRecordDO> recordMap = CollUtil.isEmpty(recordIds) ? Collections.emptyMap()
                : convertMap(recordMapper.selectByIds(recordIds), ExamRecordDO::getId);
        Set<Long> subjectIds = list.stream().map(ExamReviewRespVO::getSubjectId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamSubjectDO> subjectMap = CollUtil.isEmpty(subjectIds) ? Collections.emptyMap()
                : convertMap(subjectMapper.selectByIds(subjectIds), ExamSubjectDO::getId);
        list.forEach(item -> {
            ExamRecordDO record = recordMap.get(item.getRecordId());
            if (record != null) {
                item.setRecordType(record.getType());
                item.setUserId(record.getUserId());
                item.setUserNickname(record.getUserNickname());
                item.setPaperName(record.getPaperName());
                item.setSubmitTime(record.getSubmitTime());
            }
            ExamSubjectDO subject = subjectMap.get(item.getSubjectId());
            if (subject != null) {
                item.setSubjectName(subject.getName());
            }
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewAnswer(ExamReviewReqVO reviewReqVO) {
        ExamAnswerDO answer = reviewAnswerInternal(reviewReqVO);
        examRecordService.refreshRecordSummary(answer.getRecordId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewAnswerBatch(ExamReviewBatchReqVO batchReqVO) {
        Set<Long> recordIds = new HashSet<>();
        for (ExamReviewReqVO item : batchReqVO.getItems()) {
            ExamAnswerDO answer = reviewAnswerInternal(item);
            recordIds.add(answer.getRecordId());
        }
        recordIds.forEach(examRecordService::refreshRecordSummary);
    }

    /**
     * 单题阅卷核心逻辑
     */
    private ExamAnswerDO reviewAnswerInternal(ExamReviewReqVO reviewReqVO) {
        ExamAnswerDO answer = answerMapper.selectById(reviewReqVO.getId());
        if (answer == null) {
            throw exception(RECORD_ANSWER_NOT_EXISTS);
        }
        if (!ExamQuestionTypeEnum.isSubjective(answer.getQuestionType())) {
            throw exception(REVIEW_ANSWER_NOT_SUBJECTIVE);
        }
        if (reviewReqVO.getScore().compareTo(answer.getFullScore() == null
                ? BigDecimal.ZERO : answer.getFullScore()) > 0) {
            throw exception(REVIEW_SCORE_EXCEED);
        }
        ExamAnswerDO updateObj = new ExamAnswerDO();
        updateObj.setId(answer.getId());
        updateObj.setScore(reviewReqVO.getScore());
        updateObj.setReviewStatus(ExamReviewStatusEnum.REVIEWED.getStatus());
        updateObj.setReviewUserId(SecurityFrameworkUtils.getLoginUserId());
        updateObj.setReviewTime(LocalDateTime.now());
        updateObj.setReviewRemark(reviewReqVO.getRemark());
        answerMapper.updateById(updateObj);
        return answer;
    }

}
