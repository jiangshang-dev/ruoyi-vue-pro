package cn.iocoder.yudao.module.exam.service.paper;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperQuestionSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSimpleRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.PaperQuestionRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.paper.ExamPaperMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.paper.ExamPaperQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 试卷 Service 实现类
 */
@Service
@Validated
public class ExamPaperServiceImpl implements ExamPaperService {

    /**
     * 及格分默认占总分的比例
     */
    private static final BigDecimal PASS_SCORE_RATE = new BigDecimal("0.6");

    @Resource
    private ExamPaperMapper paperMapper;
    @Resource
    private ExamPaperQuestionMapper paperQuestionMapper;
    @Resource
    private ExamQuestionMapper questionMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPaper(ExamPaperSaveReqVO createReqVO) {
        // 1. 校验科目、题目
        validateSubjectExists(createReqVO.getSubjectId());
        List<ExamPaperQuestionDO> paperQuestions = buildPaperQuestions(createReqVO.getQuestions());

        // 2. 插入试卷
        ExamPaperDO paper = BeanUtils.toBean(createReqVO, ExamPaperDO.class);
        paper.setQuestionCount(paperQuestions.size());
        fillScore(paper, paperQuestions);
        paperMapper.insert(paper);

        // 3. 插入试卷题目
        insertPaperQuestions(paper.getId(), paperQuestions);
        // 4. 刷新科目试卷数量
        refreshPaperCount(paper.getSubjectId());
        return paper.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePaper(ExamPaperSaveReqVO updateReqVO) {
        // 1. 校验试卷、科目、题目
        ExamPaperDO oldPaper = validatePaperExists(updateReqVO.getId());
        validateSubjectExists(updateReqVO.getSubjectId());
        List<ExamPaperQuestionDO> paperQuestions = buildPaperQuestions(updateReqVO.getQuestions());

        // 2. 更新试卷：只拷贝业务字段，examCount 等统计字段不覆盖
        ExamPaperDO updateObj = BeanUtils.toBean(updateReqVO, ExamPaperDO.class);
        updateObj.setQuestionCount(paperQuestions.size());
        fillScore(updateObj, paperQuestions);
        paperMapper.updateById(updateObj);

        // 3. 先删后插，重建试卷题目
        paperQuestionMapper.deleteByPaperId(updateReqVO.getId());
        insertPaperQuestions(updateReqVO.getId(), paperQuestions);

        // 4. 刷新科目试卷数量（原归属与新归属）
        refreshPaperCount(oldPaper.getSubjectId());
        refreshPaperCount(updateReqVO.getSubjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePaper(Long id) {
        ExamPaperDO paper = validatePaperExists(id);
        paperMapper.deleteById(id);
        paperQuestionMapper.deleteByPaperId(id);
        refreshPaperCount(paper.getSubjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePaperList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        // 先取科目，便于删除后刷新统计
        List<ExamPaperDO> papers = paperMapper.selectByIds(ids);
        paperMapper.deleteByIds(ids);
        paperQuestionMapper.deleteByPaperIds(ids);
        papers.stream().map(ExamPaperDO::getSubjectId).filter(Objects::nonNull).distinct()
                .forEach(this::refreshPaperCount);
    }

    @Override
    public ExamPaperRespVO getPaper(Long id) {
        ExamPaperDO paper = paperMapper.selectById(id);
        if (paper == null) {
            throw exception(PAPER_NOT_EXISTS);
        }
        ExamPaperRespVO respVO = BeanUtils.toBean(paper, ExamPaperRespVO.class);
        // 填充科目名称
        ExamSubjectDO subject = subjectMapper.selectById(paper.getSubjectId());
        if (subject != null) {
            respVO.setSubjectName(subject.getName());
        }
        // 填充题目明细
        List<ExamPaperQuestionDO> paperQuestions = paperQuestionMapper.selectListByPaperId(id);
        if (CollUtil.isEmpty(paperQuestions)) {
            respVO.setQuestions(new ArrayList<>());
            return respVO;
        }
        Set<Long> questionIds = paperQuestions.stream().map(ExamPaperQuestionDO::getQuestionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamQuestionDO> questionMap = convertMap(questionMapper.selectListByIds(questionIds),
                ExamQuestionDO::getId);
        List<PaperQuestionRespVO> questions = new ArrayList<>(paperQuestions.size());
        for (ExamPaperQuestionDO paperQuestion : paperQuestions) {
            PaperQuestionRespVO questionRespVO = BeanUtils.toBean(paperQuestion, PaperQuestionRespVO.class);
            ExamQuestionDO question = questionMap.get(paperQuestion.getQuestionId());
            if (question != null) {
                questionRespVO.setQuestionContent(question.getContent());
                questionRespVO.setQuestionType(question.getType());
                questionRespVO.setDifficulty(question.getDifficulty());
                questionRespVO.setQuestionAnswer(question.getAnswer());
                questionRespVO.setAnalysis(question.getAnalysis());
            }
            questions.add(questionRespVO);
        }
        respVO.setQuestions(questions);
        return respVO;
    }

    @Override
    public PageResult<ExamPaperRespVO> getPaperPage(ExamPaperPageReqVO pageReqVO) {
        PageResult<ExamPaperDO> pageResult = paperMapper.selectPage(pageReqVO);
        PageResult<ExamPaperRespVO> result = BeanUtils.toBean(pageResult, ExamPaperRespVO.class);
        if (CollUtil.isEmpty(result.getList())) {
            return result;
        }
        // 批量填充科目名称
        Set<Long> subjectIds = result.getList().stream().map(ExamPaperRespVO::getSubjectId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamSubjectDO> subjectMap = convertMap(subjectMapper.selectByIds(subjectIds),
                ExamSubjectDO::getId);
        result.getList().forEach(item -> {
            ExamSubjectDO subject = subjectMap.get(item.getSubjectId());
            if (subject != null) {
                item.setSubjectName(subject.getName());
            }
        });
        return result;
    }

    @Override
    public List<ExamPaperSimpleRespVO> getSimplePaperList(Long subjectId) {
        List<ExamPaperDO> list = paperMapper.selectList(new LambdaQueryWrapperX<ExamPaperDO>()
                .eqIfPresent(ExamPaperDO::getSubjectId, subjectId)
                .eq(ExamPaperDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                .orderByAsc(ExamPaperDO::getSort)
                .orderByAsc(ExamPaperDO::getId));
        return BeanUtils.toBean(list, ExamPaperSimpleRespVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishPaper(Long id) {
        validatePaperExists(id);
        ExamPaperDO updateObj = new ExamPaperDO();
        updateObj.setId(id);
        updateObj.setPublishTime(LocalDateTime.now());
        updateObj.setStatus(CommonStatusEnum.ENABLE.getStatus());
        paperMapper.updateById(updateObj);
    }

    private ExamPaperDO validatePaperExists(Long id) {
        ExamPaperDO paper = id == null ? null : paperMapper.selectById(id);
        if (paper == null) {
            throw exception(PAPER_NOT_EXISTS);
        }
        return paper;
    }

    /**
     * 刷新科目的试卷数量（冗余统计，供列表展示）
     */
    private void refreshPaperCount(Long subjectId) {
        if (subjectId == null) {
            return;
        }
        Long count = paperMapper.selectCount(new LambdaQueryWrapperX<ExamPaperDO>()
                .eq(ExamPaperDO::getSubjectId, subjectId));
        ExamSubjectDO updateObj = new ExamSubjectDO();
        updateObj.setId(subjectId);
        updateObj.setPaperCount(count.intValue());
        subjectMapper.updateById(updateObj);
    }

    private void validateSubjectExists(Long subjectId) {
        if (subjectId == null || subjectMapper.selectById(subjectId) == null) {
            throw exception(SUBJECT_NOT_EXISTS);
        }
    }

    /**
     * 校验试卷题目，并转换为试卷题目 DO（sort 为空时按传入顺序递增）
     */
    private List<ExamPaperQuestionDO> buildPaperQuestions(List<ExamPaperQuestionSaveVO> questions) {
        if (CollUtil.isEmpty(questions)) {
            throw exception(PAPER_QUESTION_EMPTY);
        }
        // 校验题目都存在
        Set<Long> questionIds = questions.stream().map(ExamPaperQuestionSaveVO::getQuestionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ExamQuestionDO> questionMap = convertMap(questionMapper.selectListByIds(questionIds),
                ExamQuestionDO::getId);
        for (ExamPaperQuestionSaveVO question : questions) {
            if (!questionMap.containsKey(question.getQuestionId())) {
                throw exception(QUESTION_NOT_EXISTS);
            }
        }
        // 转换为试卷题目 DO
        List<ExamPaperQuestionDO> result = new ArrayList<>(questions.size());
        int index = 1;
        for (ExamPaperQuestionSaveVO question : questions) {
            ExamPaperQuestionDO paperQuestion = new ExamPaperQuestionDO();
            paperQuestion.setQuestionId(question.getQuestionId());
            paperQuestion.setScore(question.getScore());
            paperQuestion.setSection(question.getSection());
            paperQuestion.setSort(question.getSort() != null ? question.getSort() : index);
            result.add(paperQuestion);
            index++;
        }
        return result;
    }

    /**
     * 批量插入试卷题目
     */
    private void insertPaperQuestions(Long paperId, List<ExamPaperQuestionDO> paperQuestions) {
        if (CollUtil.isEmpty(paperQuestions)) {
            return;
        }
        paperQuestions.forEach(paperQuestion -> paperQuestion.setPaperId(paperId));
        paperQuestionMapper.insertBatch(paperQuestions);
    }

    /**
     * 总分、及格分为空或 0 时的兜底：总分汇总题目分值，及格分取总分 60%
     */
    private void fillScore(ExamPaperDO paper, List<ExamPaperQuestionDO> paperQuestions) {
        BigDecimal fullScore = paper.getFullScore();
        if (fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0) {
            fullScore = paperQuestions.stream().map(ExamPaperQuestionDO::getScore)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            paper.setFullScore(fullScore);
        }
        BigDecimal passScore = paper.getPassScore();
        if (passScore == null || passScore.compareTo(BigDecimal.ZERO) <= 0) {
            paper.setPassScore(fullScore.multiply(PASS_SCORE_RATE).setScale(2, RoundingMode.HALF_UP));
        }
    }

}
