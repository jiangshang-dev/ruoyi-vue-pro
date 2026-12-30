package cn.iocoder.yudao.module.exam.service.record;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.exam.controller.admin.record.vo.*;
import cn.iocoder.yudao.module.exam.dal.dataobject.favorite.ExamQuestionFavoriteDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionOptionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionPointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamAnswerDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.wrongquestion.ExamWrongQuestionDO;
import cn.iocoder.yudao.module.exam.dal.mysql.favorite.ExamQuestionFavoriteMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.paper.ExamPaperMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.paper.ExamPaperQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionOptionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionPointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.record.ExamAnswerMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.record.ExamRecordMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.wrongquestion.ExamWrongQuestionMapper;
import cn.iocoder.yudao.module.exam.enums.*;
import cn.iocoder.yudao.module.exam.service.point.ExamPointService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 作答记录 Service 实现类
 *
 * 核心逻辑：交卷判分（客观题比对 + 主观题关键词自动评分）、成绩汇总、错题本记录
 */
@Slf4j
@Service
@Validated
public class ExamRecordServiceImpl implements ExamRecordService {

    /**
     * 填空题多空分隔符
     */
    private static final String BLANK_SEPARATOR = "\\|\\|";

    @Resource
    private ExamRecordMapper recordMapper;
    @Resource
    private ExamAnswerMapper answerMapper;
    @Resource
    private ExamPaperMapper paperMapper;
    @Resource
    private ExamPaperQuestionMapper paperQuestionMapper;
    @Resource
    private ExamQuestionMapper questionMapper;
    @Resource
    private ExamQuestionOptionMapper questionOptionMapper;
    @Resource
    private ExamQuestionPointMapper questionPointMapper;
    @Resource
    private ExamWrongQuestionMapper wrongQuestionMapper;
    @Resource
    private ExamQuestionFavoriteMapper favoriteMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamKnowledgePointMapper knowledgePointMapper;
    /**
     * 积分服务：字段名统一加 exam 前缀，避免与 bizlog-sdk 同名 Bean 冲突
     */
    @Resource
    private ExamPointService examPointService;

    // ========== 开始考试 / 练习 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createExamRecord(ExamRecordCreateReqVO createReqVO) {
        // 1.1 校验试卷
        ExamPaperDO paper = paperMapper.selectById(createReqVO.getPaperId());
        if (paper == null) {
            throw exception(PAPER_NOT_EXISTS);
        }
        if (!CommonStatusEnum.ENABLE.getStatus().equals(paper.getStatus())) {
            throw exception(PAPER_DISABLED, paper.getName());
        }
        // 1.2 校验试卷题目
        List<ExamPaperQuestionDO> paperQuestions = paperQuestionMapper.selectListByPaperId(paper.getId());
        if (CollUtil.isEmpty(paperQuestions)) {
            throw exception(PAPER_QUESTION_EMPTY);
        }
        List<ExamQuestionDO> questions = questionMapper.selectByIds(
                paperQuestions.stream().map(ExamPaperQuestionDO::getQuestionId).collect(Collectors.toSet()));
        Map<Long, ExamQuestionDO> questionMap = convertMap(questions, ExamQuestionDO::getId);

        // 2. 创建作答记录
        LocalDateTime now = LocalDateTime.now();
        ExamRecordDO record = new ExamRecordDO();
        record.setType(ExamRecordTypeEnum.EXAM.getType());
        record.setSubjectId(paper.getSubjectId());
        record.setPaperId(paper.getId());
        record.setPaperName(paper.getName());
        record.setUserId(SecurityFrameworkUtils.getLoginUserId());
        record.setUserNickname(SecurityFrameworkUtils.getLoginUserNickname());
        record.setStatus(ExamRecordStatusEnum.ANSWERING.getStatus());
        record.setReviewStatus(ExamReviewStatusEnum.NO_NEED.getStatus());
        record.setBeginTime(now);
        record.setDeadlineTime(paper.getDuration() != null && paper.getDuration() > 0
                ? now.plusMinutes(paper.getDuration()) : null);
        record.setQuestionCount(paperQuestions.size());
        record.setAnswerCount(0);
        record.setCorrectCount(0);
        record.setWrongCount(0);
        record.setObjectiveScore(BigDecimal.ZERO);
        record.setSubjectiveAutoScore(BigDecimal.ZERO);
        record.setSubjectiveScore(BigDecimal.ZERO);
        record.setTotalScore(BigDecimal.ZERO);
        BigDecimal fullScore = paper.getFullScore() != null && paper.getFullScore().compareTo(BigDecimal.ZERO) > 0
                ? paper.getFullScore() : sumScore(paperQuestions);
        record.setFullScore(fullScore);
        record.setPassScore(paper.getPassScore() != null && paper.getPassScore().compareTo(BigDecimal.ZERO) > 0
                ? paper.getPassScore() : fullScore.multiply(new BigDecimal("0.6")).setScale(2, RoundingMode.HALF_UP));
        record.setDuration(0L);
        record.setPassed(false);
        recordMapper.insert(record);

        // 3. 生成答题明细快照：案例材料题展开为「材料容器 + 各小问」
        Map<Long, List<ExamQuestionDO>> childMap = loadChildQuestionMap(paperQuestions.stream()
                .map(ExamPaperQuestionDO::getQuestionId).collect(Collectors.toList()), questionMap);
        List<ExamAnswerDO> answers = new ArrayList<>(paperQuestions.size());
        int sort = 0;
        for (ExamPaperQuestionDO paperQuestion : paperQuestions) {
            ExamQuestionDO question = questionMap.get(paperQuestion.getQuestionId());
            if (question == null) {
                continue;
            }
            if (ExamQuestionTypeEnum.CASE_MATERIAL.getType().equals(question.getType())) {
                // 案例材料：材料本身不判分，其小问逐个生成答题明细
                answers.add(buildAnswer(record, question, BigDecimal.ZERO, ++sort));
                for (ExamQuestionDO child : childMap.getOrDefault(question.getId(), Collections.emptyList())) {
                    answers.add(buildAnswer(record, child,
                            child.getScore() == null ? BigDecimal.ZERO : child.getScore(), ++sort));
                }
                continue;
            }
            ExamAnswerDO answer = buildAnswer(record, question, paperQuestion.getScore(), ++sort);
            answer.setPaperQuestionId(paperQuestion.getId());
            answers.add(answer);
        }
        answerMapper.insertBatch(answers);
        // 题量以实际生成的答题明细为准（案例材料题会展开为多道小问）
        if (answers.size() != record.getQuestionCount()) {
            ExamRecordDO countUpdate = new ExamRecordDO();
            countUpdate.setId(record.getId());
            countUpdate.setQuestionCount(answers.size());
            recordMapper.updateById(countUpdate);
        }

        // 4. 试卷参考次数 +1
        ExamPaperDO updateObj = new ExamPaperDO();
        updateObj.setId(paper.getId());
        updateObj.setExamCount((paper.getExamCount() == null ? 0 : paper.getExamCount()) + 1);
        paperMapper.updateById(updateObj);
        return record.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPracticeRecord(ExamPracticeCreateReqVO createReqVO) {
        // 1. 校验科目
        ExamSubjectDO subject = subjectMapper.selectById(createReqVO.getSubjectId());
        if (subject == null) {
            throw exception(SUBJECT_NOT_EXISTS);
        }
        if (!CommonStatusEnum.ENABLE.getStatus().equals(subject.getStatus())) {
            throw exception(SUBJECT_DISABLED, subject.getName());
        }

        // 2. 抽题：错题重做 / 收藏练习从对应题库取题，其它模式按科目条件抽题
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        Collection<Long> knowledgePointIds = expandKnowledgePointIds(subject.getId(), createReqVO.getKnowledgePointIds());
        List<Integer> typeFilter = createReqVO.getTypes();
        Integer difficulty = createReqVO.getDifficulty();
        List<ExamQuestionDO> questions;
        if (ExamPracticeModeEnum.WRONG_REDO.getMode().equals(createReqVO.getPracticeMode())
                || ExamPracticeModeEnum.FAVORITE.getMode().equals(createReqVO.getPracticeMode())) {
            Set<Long> questionIds = ExamPracticeModeEnum.WRONG_REDO.getMode().equals(createReqVO.getPracticeMode())
                    ? loadWrongQuestionIds(userId, subject.getId())
                    : loadFavoriteQuestionIds(userId, subject.getId());
            questions = CollUtil.isEmpty(questionIds) ? Collections.emptyList()
                    : questionMapper.selectByIds(questionIds);
        } else {
            questions = questionMapper.selectList(new LambdaQueryWrapperX<ExamQuestionDO>()
                    .eq(ExamQuestionDO::getSubjectId, subject.getId())
                    .inIfPresent(ExamQuestionDO::getKnowledgePointId, knowledgePointIds)
                    .inIfPresent(ExamQuestionDO::getType, typeFilter)
                    .eqIfPresent(ExamQuestionDO::getDifficulty, difficulty)
                    .eq(ExamQuestionDO::getStatus, CommonStatusEnum.ENABLE.getStatus()));
        }
        // 统一过滤：开启状态、排除案例材料题（容器题）、题型、难度、知识点范围
        questions = questions.stream()
                .filter(question -> CommonStatusEnum.ENABLE.getStatus().equals(question.getStatus()))
                .filter(question -> !ExamQuestionTypeEnum.CASE_MATERIAL.getType().equals(question.getType()))
                .filter(question -> CollUtil.isEmpty(typeFilter) || typeFilter.contains(question.getType()))
                .filter(question -> difficulty == null || difficulty.equals(question.getDifficulty()))
                .filter(question -> CollUtil.isEmpty(knowledgePointIds)
                        || knowledgePointIds.contains(question.getKnowledgePointId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(questions)) {
            throw exception(RECORD_NO_QUESTION);
        }
        // 随机抽题
        Collections.shuffle(questions);
        if (questions.size() > createReqVO.getQuestionCount()) {
            questions = questions.subList(0, createReqVO.getQuestionCount());
        }

        // 3. 创建作答记录
        LocalDateTime now = LocalDateTime.now();
        ExamRecordDO record = new ExamRecordDO();
        record.setType(ExamRecordTypeEnum.PRACTICE.getType());
        record.setSubjectId(subject.getId());
        record.setPaperName(subject.getName() + " - " + (ExamPracticeModeEnum.valueOf(createReqVO.getPracticeMode()) == null
                ? "练习" : ExamPracticeModeEnum.valueOf(createReqVO.getPracticeMode()).getName()));
        record.setPracticeMode(createReqVO.getPracticeMode());
        record.setKnowledgePointIds(CollUtil.isEmpty(knowledgePointIds) ? null
                : CollUtil.join(knowledgePointIds, ","));
        record.setUserId(SecurityFrameworkUtils.getLoginUserId());
        record.setUserNickname(SecurityFrameworkUtils.getLoginUserNickname());
        record.setStatus(ExamRecordStatusEnum.ANSWERING.getStatus());
        record.setReviewStatus(ExamReviewStatusEnum.NO_NEED.getStatus());
        record.setBeginTime(now);
        record.setQuestionCount(questions.size());
        record.setAnswerCount(0);
        record.setCorrectCount(0);
        record.setWrongCount(0);
        record.setObjectiveScore(BigDecimal.ZERO);
        record.setSubjectiveAutoScore(BigDecimal.ZERO);
        record.setSubjectiveScore(BigDecimal.ZERO);
        record.setTotalScore(BigDecimal.ZERO);
        BigDecimal fullScore = questions.stream().map(ExamQuestionDO::getScore)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        record.setFullScore(fullScore);
        record.setPassScore(fullScore.multiply(new BigDecimal("0.6")).setScale(2, RoundingMode.HALF_UP));
        record.setDuration(0L);
        record.setPassed(false);
        recordMapper.insert(record);

        // 4. 生成答题明细快照：案例小问需带上所属案例材料
        Map<Long, ExamQuestionDO> parentMap = loadParentQuestionMap(questions);
        Set<Long> emittedParentIds = new HashSet<>();
        List<ExamAnswerDO> answers = new ArrayList<>(questions.size());
        int sort = 0;
        for (ExamQuestionDO question : questions) {
            ExamQuestionDO parent = question.getParentId() == null ? null : parentMap.get(question.getParentId());
            if (parent != null && emittedParentIds.add(parent.getId())) {
                // 材料本身不判分，仅用于展示背景材料
                answers.add(buildAnswer(record, parent, BigDecimal.ZERO, ++sort));
            }
            answers.add(buildAnswer(record, question, question.getScore(), ++sort));
        }
        answerMapper.insertBatch(answers);
        // 题量以实际生成的答题明细为准（案例小问会带上所属材料）
        if (answers.size() != record.getQuestionCount()) {
            ExamRecordDO countUpdate = new ExamRecordDO();
            countUpdate.setId(record.getId());
            countUpdate.setQuestionCount(answers.size());
            recordMapper.updateById(countUpdate);
        }
        return record.getId();
    }

    /**
     * 加载未掌握的错题编号（错题重做）
     */
    private Set<Long> loadWrongQuestionIds(Long userId, Long subjectId) {
        return wrongQuestionMapper.selectList(new LambdaQueryWrapperX<ExamWrongQuestionDO>()
                        .eq(ExamWrongQuestionDO::getUserId, userId)
                        .eq(ExamWrongQuestionDO::getSubjectId, subjectId)
                        .eq(ExamWrongQuestionDO::getMastered, false))
                .stream().map(ExamWrongQuestionDO::getQuestionId).collect(Collectors.toSet());
    }

    /**
     * 加载收藏的题目编号（收藏练习）
     */
    private Set<Long> loadFavoriteQuestionIds(Long userId, Long subjectId) {
        return favoriteMapper.selectList(new LambdaQueryWrapperX<ExamQuestionFavoriteDO>()
                        .eq(ExamQuestionFavoriteDO::getUserId, userId)
                        .eq(ExamQuestionFavoriteDO::getSubjectId, subjectId))
                .stream().map(ExamQuestionFavoriteDO::getQuestionId).collect(Collectors.toSet());
    }

    /**
     * 加载案例小问所属的案例材料题
     */
    private Map<Long, ExamQuestionDO> loadParentQuestionMap(List<ExamQuestionDO> questions) {
        Set<Long> parentIds = questions.stream()
                .filter(question -> ExamQuestionTypeEnum.CASE_QUESTION.getType().equals(question.getType()))
                .map(ExamQuestionDO::getParentId).filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(parentIds)) {
            return Collections.emptyMap();
        }
        return convertMap(questionMapper.selectByIds(parentIds), ExamQuestionDO::getId);
    }

    /**
     * 加载案例材料题下的小问，按 sort 排序
     */
    private Map<Long, List<ExamQuestionDO>> loadChildQuestionMap(Collection<Long> questionIds,
                                                                Map<Long, ExamQuestionDO> questionMap) {
        Set<Long> materialIds = questionIds.stream().map(questionMap::get).filter(Objects::nonNull)
                .filter(question -> ExamQuestionTypeEnum.CASE_MATERIAL.getType().equals(question.getType()))
                .map(ExamQuestionDO::getId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(materialIds)) {
            return Collections.emptyMap();
        }
        return questionMapper.selectList(new LambdaQueryWrapperX<ExamQuestionDO>()
                        .in(ExamQuestionDO::getParentId, materialIds)
                        .orderByAsc(ExamQuestionDO::getSort))
                .stream().collect(Collectors.groupingBy(ExamQuestionDO::getParentId));
    }

    /**
     * 展开知识点：包含所选知识点的所有子孙知识点
     */
    private Collection<Long> expandKnowledgePointIds(Long subjectId, List<Long> knowledgePointIds) {
        if (CollUtil.isEmpty(knowledgePointIds)) {
            return null;
        }
        List<ExamKnowledgePointDO> all = knowledgePointMapper.selectListBySubjectId(subjectId);
        if (CollUtil.isEmpty(all)) {
            return knowledgePointIds;
        }
        Set<Long> result = new HashSet<>(knowledgePointIds);
        Map<Long, List<ExamKnowledgePointDO>> parentMap = all.stream()
                .collect(Collectors.groupingBy(ExamKnowledgePointDO::getParentId));
        Deque<Long> queue = new ArrayDeque<>(knowledgePointIds);
        while (!queue.isEmpty()) {
            Long parentId = queue.poll();
            for (ExamKnowledgePointDO child : parentMap.getOrDefault(parentId, Collections.emptyList())) {
                if (result.add(child.getId())) {
                    queue.add(child.getId());
                }
            }
        }
        return result;
    }

    private ExamAnswerDO buildAnswer(ExamRecordDO record, ExamQuestionDO question, BigDecimal fullScore, int sort) {
        ExamAnswerDO answer = new ExamAnswerDO();
        answer.setRecordId(record.getId());
        answer.setType(record.getType());
        answer.setSubjectId(record.getSubjectId());
        answer.setQuestionId(question.getId());
        answer.setParentQuestionId(question.getParentId() == null ? 0L : question.getParentId());
        answer.setQuestionType(question.getType());
        answer.setQuestionContent(question.getContent());
        answer.setQuestionAnswer(question.getAnswer());
        answer.setFullScore(fullScore == null ? BigDecimal.ZERO : fullScore);
        answer.setAutoScore(BigDecimal.ZERO);
        answer.setScore(BigDecimal.ZERO);
        answer.setIsCorrect(false);
        answer.setMarked(false);
        answer.setReviewStatus(ExamReviewStatusEnum.NO_NEED.getStatus());
        answer.setSort(sort);
        answer.setDuration(0L);
        return answer;
    }

    private BigDecimal sumScore(List<ExamPaperQuestionDO> paperQuestions) {
        return paperQuestions.stream().map(ExamPaperQuestionDO::getScore)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ========== 作答保存 ==========

    @Override
    public void saveAnswer(ExamAnswerSaveReqVO saveReqVO) {
        ExamRecordDO record = validateRecordAnswering(saveReqVO.getRecordId());
        saveAnswerInternal(record, saveReqVO);
    }

    private void saveAnswerInternal(ExamRecordDO record, ExamAnswerSaveReqVO saveReqVO) {
        ExamAnswerDO answer = answerMapper.selectByRecordIdAndQuestionId(record.getId(), saveReqVO.getQuestionId());
        if (answer == null) {
            throw exception(RECORD_ANSWER_NOT_EXISTS);
        }
        ExamAnswerDO updateObj = new ExamAnswerDO();
        updateObj.setId(answer.getId());
        updateObj.setUserAnswer(saveReqVO.getUserAnswer());
        updateObj.setMarked(Boolean.TRUE.equals(saveReqVO.getMarked()));
        updateObj.setAnswerTime(LocalDateTime.now());
        if (saveReqVO.getDuration() != null) {
            updateObj.setDuration(saveReqVO.getDuration());
        }
        answerMapper.updateById(updateObj);
    }

    // ========== 交卷判分 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamRecordSubmitRespVO submitRecord(ExamRecordSubmitReqVO submitReqVO) {
        // 1. 校验记录
        ExamRecordDO record = recordMapper.selectById(submitReqVO.getId());
        if (record == null) {
            throw exception(RECORD_NOT_EXISTS);
        }
        if (!Objects.equals(record.getUserId(), SecurityFrameworkUtils.getLoginUserId())) {
            throw exception(RECORD_NOT_BELONG_TO_YOU);
        }
        if (!ExamRecordStatusEnum.ANSWERING.getStatus().equals(record.getStatus())) {
            throw exception(RECORD_ALREADY_SUBMITTED);
        }

        // 2. 落库交卷时提交的作答内容
        if (CollUtil.isNotEmpty(submitReqVO.getAnswers())) {
            submitReqVO.getAnswers().forEach(item -> saveAnswerInternal(record, item));
        }

        // 3. 逐题判分
        List<ExamAnswerDO> answers = answerMapper.selectListByRecordId(record.getId());
        List<ExamQuestionDO> questions = questionMapper.selectByIds(
                answers.stream().map(ExamAnswerDO::getQuestionId).collect(Collectors.toSet()));
        Map<Long, ExamQuestionDO> questionMap = convertMap(questions, ExamQuestionDO::getId);
        Map<Long, List<ExamQuestionPointDO>> pointMap = getQuestionPointMap(answers);

        BigDecimal objectiveScore = BigDecimal.ZERO;
        BigDecimal subjectiveAutoScore = BigDecimal.ZERO;
        BigDecimal subjectiveScore = BigDecimal.ZERO;
        int correctCount = 0;
        int wrongCount = 0;
        int answerCount = 0;
        boolean hasPendingReview = false;
        for (ExamAnswerDO answer : answers) {
            ExamQuestionDO question = questionMap.get(answer.getQuestionId());
            if (StrUtil.isNotBlank(answer.getUserAnswer())) {
                answerCount++;
            }
            if (ExamQuestionTypeEnum.isObjective(answer.getQuestionType())) {
                // 3.1 客观题：比对标准答案
                BigDecimal score = calcObjectiveScore(answer.getQuestionType(), answer.getFullScore(),
                        question == null ? null : question.getAnswer(), answer.getUserAnswer());
                boolean correct = score.compareTo(answer.getFullScore()) >= 0
                        && answer.getFullScore().compareTo(BigDecimal.ZERO) > 0;
                answer.setAutoScore(score);
                answer.setScore(score);
                answer.setIsCorrect(correct);
                answer.setReviewStatus(ExamReviewStatusEnum.NO_NEED.getStatus());
                objectiveScore = objectiveScore.add(score);
                if (StrUtil.isNotBlank(answer.getUserAnswer())) {
                    if (correct) {
                        correctCount++;
                    } else {
                        wrongCount++;
                    }
                }
            } else if (ExamQuestionTypeEnum.isSubjective(answer.getQuestionType())) {
                // 3.2 主观题：按得分点关键词自动评分，等待人工复核
                List<Map<String, Object>> hitDetails = new ArrayList<>();
                BigDecimal autoScore = calcSubjectiveScore(question, pointMap.get(answer.getQuestionId()),
                        answer.getUserAnswer(), answer.getFullScore(), hitDetails);
                answer.setAutoScore(autoScore);
                answer.setScore(autoScore);
                answer.setHitPoints(JSONUtil.toJsonStr(hitDetails));
                answer.setReviewStatus(ExamReviewStatusEnum.PENDING.getStatus());
                subjectiveAutoScore = subjectiveAutoScore.add(autoScore);
                subjectiveScore = subjectiveScore.add(autoScore);
                hasPendingReview = true;
            }
        }
        answerMapper.updateBatch(answers);

        // 4. 更新记录汇总
        record.setAnswerCount(answerCount);
        record.setCorrectCount(correctCount);
        record.setWrongCount(wrongCount);
        record.setObjectiveScore(objectiveScore);
        record.setSubjectiveAutoScore(subjectiveAutoScore);
        record.setSubjectiveScore(subjectiveScore);
        record.setTotalScore(objectiveScore.add(subjectiveScore));
        record.setPassed(record.getTotalScore().compareTo(record.getPassScore()) >= 0);
        record.setSubmitTime(LocalDateTime.now());
        record.setDuration(calcDuration(record));
        record.setStatus(hasPendingReview ? ExamRecordStatusEnum.PENDING_REVIEW.getStatus()
                : ExamRecordStatusEnum.FINISHED.getStatus());
        record.setReviewStatus(hasPendingReview ? ExamReviewStatusEnum.PENDING.getStatus()
                : ExamReviewStatusEnum.NO_NEED.getStatus());
        recordMapper.updateById(record);

        // 5. 错题本 + 题目作答统计
        recordWrongQuestions(record, answers, questionMap);
        updateQuestionStatistics(answers, questionMap);

        // 6. 积分奖励：练习按作答 / 答对数发放，考试按交卷与是否及格发放。
        //    积分服务使用独立事务（REQUIRES_NEW），且此处 try/catch 兜底，积分异常绝不影响交卷主流程。
        grantSubmitPoints(record, answerCount, correctCount);

        return BeanUtils.toBean(record, ExamRecordSubmitRespVO.class);
    }

    /**
     * 交卷后发放积分（练习 / 考试分别处理，内部按业务编号幂等）
     *
     * @param record       考试记录（已汇总判分结果）
     * @param answerCount  作答题数
     * @param correctCount 答对题数
     */
    private void grantSubmitPoints(ExamRecordDO record, int answerCount, int correctCount) {
        try {
            if (ExamRecordTypeEnum.PRACTICE.getType().equals(record.getType())) {
                examPointService.grantPracticeOnSubmit(record.getUserId(), record.getId(),
                        answerCount, correctCount);
            } else if (ExamRecordTypeEnum.EXAM.getType().equals(record.getType())) {
                examPointService.grantExamOnSubmit(record.getUserId(), record.getId(),
                        record.getPassed());
            }
        } catch (Exception e) {
            log.error("[grantSubmitPoints][recordId({}) userId({}) 发放积分失败]",
                    record.getId(), record.getUserId(), e);
        }
    }

    private Map<Long, List<ExamQuestionPointDO>> getQuestionPointMap(List<ExamAnswerDO> answers) {
        List<Long> subjectiveQuestionIds = answers.stream()
                .filter(answer -> ExamQuestionTypeEnum.isSubjective(answer.getQuestionType()))
                .map(ExamAnswerDO::getQuestionId).collect(Collectors.toList());
        if (CollUtil.isEmpty(subjectiveQuestionIds)) {
            return Collections.emptyMap();
        }
        return questionPointMapper.selectListByQuestionIds(subjectiveQuestionIds).stream()
                .collect(Collectors.groupingBy(ExamQuestionPointDO::getQuestionId));
    }

    private Long calcDuration(ExamRecordDO record) {
        if (record.getBeginTime() == null || record.getSubmitTime() == null) {
            return 0L;
        }
        return Duration.between(record.getBeginTime(), record.getSubmitTime()).getSeconds();
    }

    /**
     * 客观题判分
     *
     * 1. 单选 / 判断：忽略大小写与首尾空格后比较
     * 2. 多选：忽略顺序、大小写后比较（少选 / 错选均不得分）
     * 3. 填空：按 || 分隔逐空比较，按答对空数占比给分
     */
    private BigDecimal calcObjectiveScore(Integer type, BigDecimal fullScore, String standard, String userAnswer) {
        if (StrUtil.isBlank(standard) || StrUtil.isBlank(userAnswer)
                || fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        // 填空题
        if (ExamQuestionTypeEnum.FILL_BLANK.getType().equals(type)) {
            String[] standards = standard.split(BLANK_SEPARATOR);
            String[] userAnswers = userAnswer.split(BLANK_SEPARATOR);
            int hit = 0;
            for (int i = 0; i < standards.length; i++) {
                String user = i < userAnswers.length ? userAnswers[i] : null;
                if (user != null && StrUtil.equalsIgnoreCase(StrUtil.trim(standards[i]), StrUtil.trim(user))) {
                    hit++;
                }
            }
            if (hit == 0) {
                return BigDecimal.ZERO;
            }
            return fullScore.multiply(BigDecimal.valueOf(hit))
                    .divide(BigDecimal.valueOf(standards.length), 2, RoundingMode.HALF_UP);
        }
        // 多选题
        if (ExamQuestionTypeEnum.MULTIPLE_CHOICE.getType().equals(type)) {
            return StrUtil.equals(normalizeChoice(standard), normalizeChoice(userAnswer)) ? fullScore : BigDecimal.ZERO;
        }
        // 单选题 / 判断题
        return StrUtil.equalsIgnoreCase(StrUtil.trim(standard), StrUtil.trim(userAnswer)) ? fullScore : BigDecimal.ZERO;
    }

    /**
     * 选项答案归一化：仅保留字母、转大写、按字母升序
     */
    private String normalizeChoice(String answer) {
        if (answer == null) {
            return "";
        }
        char[] chars = answer.replaceAll("[^A-Za-z]", "").toUpperCase().toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }

    /**
     * 主观题关键词自动评分：按得分点命中累加分值，封顶满分
     */
    private BigDecimal calcSubjectiveScore(ExamQuestionDO question, List<ExamQuestionPointDO> points, String userAnswer,
                                           BigDecimal fullScore, List<Map<String, Object>> hitDetails) {
        if (CollUtil.isEmpty(points) || StrUtil.isBlank(userAnswer)) {
            return BigDecimal.ZERO;
        }
        BigDecimal score = BigDecimal.ZERO;
        for (ExamQuestionPointDO point : points) {
            boolean hit = matchKeywords(point.getKeywords(), point.getKeywordMode(), userAnswer);
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("id", point.getId());
            detail.put("content", point.getContent());
            detail.put("score", point.getScore());
            detail.put("hit", hit);
            detail.put("mustHit", point.getMustHit());
            hitDetails.add(detail);
            if (hit) {
                score = score.add(point.getScore() == null ? BigDecimal.ZERO : point.getScore());
            }
        }
        return score.min(fullScore).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 关键词匹配
     *
     * @param keywords 关键词，英文逗号分隔
     * @param mode     匹配方式：1 任一命中 2 全部命中 3 正则匹配
     * @param answer   考生作答内容
     */
    private boolean matchKeywords(String keywords, Integer mode, String answer) {
        if (StrUtil.isBlank(keywords) || StrUtil.isBlank(answer)) {
            return false;
        }
        List<String> list = Arrays.stream(keywords.split(","))
                .map(String::trim).filter(StrUtil::isNotBlank).collect(Collectors.toList());
        if (CollUtil.isEmpty(list)) {
            return false;
        }
        if (ExamKeywordModeEnum.REGEX.getMode().equals(mode)) {
            return list.stream().anyMatch(keyword -> {
                try {
                    return Pattern.compile(keyword, Pattern.CASE_INSENSITIVE).matcher(answer).find();
                } catch (Exception ex) {
                    log.warn("[matchKeywords][得分点关键词({}) 正则不合法]", keyword, ex);
                    return false;
                }
            });
        }
        if (ExamKeywordModeEnum.ALL.getMode().equals(mode)) {
            return list.stream().allMatch(keyword -> StrUtil.containsIgnoreCase(answer, keyword));
        }
        return list.stream().anyMatch(keyword -> StrUtil.containsIgnoreCase(answer, keyword));
    }

    /**
     * 错题本记录：客观题答错累加、答对则标记已掌握
     */
    private void recordWrongQuestions(ExamRecordDO record, List<ExamAnswerDO> answers,
                                      Map<Long, ExamQuestionDO> questionMap) {
        LocalDateTime now = LocalDateTime.now();
        for (ExamAnswerDO answer : answers) {
            if (!ExamQuestionTypeEnum.isObjective(answer.getQuestionType())
                    || StrUtil.isBlank(answer.getUserAnswer())) {
                continue;
            }
            ExamWrongQuestionDO wrong = wrongQuestionMapper.selectByUserIdAndQuestionId(
                    record.getUserId(), answer.getQuestionId());
            if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                // 答对：已有错题则累加纠错次数并标记已掌握
                if (wrong != null && !Boolean.TRUE.equals(wrong.getMastered())) {
                    ExamWrongQuestionDO updateObj = new ExamWrongQuestionDO();
                    updateObj.setId(wrong.getId());
                    updateObj.setCorrectCount((wrong.getCorrectCount() == null ? 0 : wrong.getCorrectCount()) + 1);
                    updateObj.setMastered(true);
                    wrongQuestionMapper.updateById(updateObj);
                }
                continue;
            }
            ExamQuestionDO question = questionMap.get(answer.getQuestionId());
            if (wrong == null) {
                ExamWrongQuestionDO createObj = new ExamWrongQuestionDO();
                createObj.setUserId(record.getUserId());
                createObj.setSubjectId(answer.getSubjectId());
                createObj.setKnowledgePointId(question == null || question.getKnowledgePointId() == null
                        ? 0L : question.getKnowledgePointId());
                createObj.setQuestionId(answer.getQuestionId());
                createObj.setWrongCount(1);
                createObj.setCorrectCount(0);
                createObj.setLastWrongTime(now);
                createObj.setLastAnswer(answer.getUserAnswer());
                createObj.setMastered(false);
                wrongQuestionMapper.insert(createObj);
            } else {
                ExamWrongQuestionDO updateObj = new ExamWrongQuestionDO();
                updateObj.setId(wrong.getId());
                updateObj.setWrongCount((wrong.getWrongCount() == null ? 0 : wrong.getWrongCount()) + 1);
                updateObj.setLastWrongTime(now);
                updateObj.setLastAnswer(answer.getUserAnswer());
                updateObj.setMastered(false);
                wrongQuestionMapper.updateById(updateObj);
            }
        }
    }

    /**
     * 刷新题目的作答次数、答对次数、正确率
     */
    private void updateQuestionStatistics(List<ExamAnswerDO> answers, Map<Long, ExamQuestionDO> questionMap) {
        Map<Long, int[]> statMap = new HashMap<>();
        for (ExamAnswerDO answer : answers) {
            if (!ExamQuestionTypeEnum.isObjective(answer.getQuestionType())
                    || StrUtil.isBlank(answer.getUserAnswer())) {
                continue;
            }
            int[] stat = statMap.computeIfAbsent(answer.getQuestionId(), key -> new int[2]);
            stat[0]++;
            if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                stat[1]++;
            }
        }
        List<ExamQuestionDO> updateList = new ArrayList<>(statMap.size());
        statMap.forEach((questionId, stat) -> {
            ExamQuestionDO question = questionMap.get(questionId);
            if (question == null) {
                return;
            }
            ExamQuestionDO updateObj = new ExamQuestionDO();
            updateObj.setId(questionId);
            int answerCount = (question.getAnswerCount() == null ? 0 : question.getAnswerCount()) + stat[0];
            int correctCount = (question.getCorrectCount() == null ? 0 : question.getCorrectCount()) + stat[1];
            updateObj.setAnswerCount(answerCount);
            updateObj.setCorrectCount(correctCount);
            updateObj.setCorrectRate(BigDecimal.valueOf(correctCount)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(answerCount), 2, RoundingMode.HALF_UP));
            updateList.add(updateObj);
        });
        if (CollUtil.isNotEmpty(updateList)) {
            questionMapper.updateBatch(updateList);
        }
    }

    // ========== 成绩汇总 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshRecordSummary(Long recordId) {
        ExamRecordDO record = recordMapper.selectById(recordId);
        if (record == null) {
            throw exception(RECORD_NOT_EXISTS);
        }
        List<ExamAnswerDO> answers = answerMapper.selectListByRecordId(recordId);
        BigDecimal objectiveScore = BigDecimal.ZERO;
        BigDecimal subjectiveAutoScore = BigDecimal.ZERO;
        BigDecimal subjectiveScore = BigDecimal.ZERO;
        int answerCount = 0;
        int correctCount = 0;
        int wrongCount = 0;
        int subjectiveCount = 0;
        boolean hasPendingReview = false;
        for (ExamAnswerDO answer : answers) {
            if (StrUtil.isNotBlank(answer.getUserAnswer())) {
                answerCount++;
            }
            if (ExamQuestionTypeEnum.isObjective(answer.getQuestionType())) {
                objectiveScore = objectiveScore.add(answer.getScore() == null ? BigDecimal.ZERO : answer.getScore());
                if (StrUtil.isNotBlank(answer.getUserAnswer())) {
                    if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                        correctCount++;
                    } else {
                        wrongCount++;
                    }
                }
            } else if (ExamQuestionTypeEnum.isSubjective(answer.getQuestionType())) {
                subjectiveCount++;
                subjectiveAutoScore = subjectiveAutoScore.add(
                        answer.getAutoScore() == null ? BigDecimal.ZERO : answer.getAutoScore());
                subjectiveScore = subjectiveScore.add(answer.getScore() == null ? BigDecimal.ZERO : answer.getScore());
                if (ExamReviewStatusEnum.PENDING.getStatus().equals(answer.getReviewStatus())) {
                    hasPendingReview = true;
                }
            }
        }

        ExamRecordDO updateObj = new ExamRecordDO();
        updateObj.setId(recordId);
        updateObj.setAnswerCount(answerCount);
        updateObj.setCorrectCount(correctCount);
        updateObj.setWrongCount(wrongCount);
        updateObj.setObjectiveScore(objectiveScore);
        updateObj.setSubjectiveAutoScore(subjectiveAutoScore);
        updateObj.setSubjectiveScore(subjectiveScore);
        updateObj.setTotalScore(objectiveScore.add(subjectiveScore));
        boolean passed = updateObj.getTotalScore().compareTo(record.getPassScore() == null
                ? BigDecimal.ZERO : record.getPassScore()) >= 0;
        updateObj.setPassed(passed);
        updateObj.setStatus(hasPendingReview ? ExamRecordStatusEnum.PENDING_REVIEW.getStatus()
                : ExamRecordStatusEnum.FINISHED.getStatus());
        updateObj.setReviewStatus(subjectiveCount == 0 ? ExamReviewStatusEnum.NO_NEED.getStatus()
                : (hasPendingReview ? ExamReviewStatusEnum.PENDING.getStatus() : ExamReviewStatusEnum.REVIEWED.getStatus()));
        if (!hasPendingReview && subjectiveCount > 0) {
            updateObj.setReviewUserId(SecurityFrameworkUtils.getLoginUserId());
            updateObj.setReviewTime(LocalDateTime.now());
        }
        recordMapper.updateById(updateObj);
    }

    // ========== 查询 ==========

    @Override
    public ExamRecordDetailRespVO getRecordDetail(Long id) {
        return buildRecordDetail(id, false);
    }

    @Override
    public ExamRecordDetailRespVO getPracticeRecordDetail(Long id) {
        // 练习模式 / 背题模式在作答过程中就需要查看答案解析：
        // 仅对「练习类型」记录强制展示；考试类型记录仍严格遵守交卷/试卷答案展示设置，防止考前泄题
        return buildRecordDetail(id, true);
    }

    /**
     * 组装作答详情
     *
     * @param forceShowAnswer 是否强制展示答案与解析（仅练习/背题模式使用，且内部会再次校验记录类型）
     */
    private ExamRecordDetailRespVO buildRecordDetail(Long id, boolean forceShowAnswer) {
        ExamRecordDO record = recordMapper.selectById(id);
        if (record == null) {
            throw exception(RECORD_NOT_EXISTS);
        }
        if (!Objects.equals(record.getUserId(), SecurityFrameworkUtils.getLoginUserId())) {
            throw exception(RECORD_NOT_BELONG_TO_YOU);
        }
        // 强制答案仅对练习记录生效；考试记录即使调用练习详情接口也不提前泄露答案
        boolean force = forceShowAnswer
                && ExamRecordTypeEnum.PRACTICE.getType().equals(record.getType());
        // 1. 作答记录
        ExamRecordDetailRespVO detail = new ExamRecordDetailRespVO();
        detail.setRecord(BeanUtils.toBean(record, ExamRecordRespVO.class));
        fillSubjectName(Collections.singletonList(detail.getRecord()));

        // 2. 是否展示答案与解析
        boolean showAnswer = force
                || !ExamRecordStatusEnum.ANSWERING.getStatus().equals(record.getStatus());
        if (!force && record.getPaperId() != null) {
            ExamPaperDO paper = paperMapper.selectById(record.getPaperId());
            if (paper != null && ExamShowAnswerModeEnum.NEVER.getMode().equals(paper.getShowAnswerMode())) {
                showAnswer = false;
            }
        }
        detail.setShowAnswer(showAnswer);

        // 3. 答题明细
        List<ExamAnswerDO> answers = answerMapper.selectListByRecordId(id);
        List<ExamAnswerRespVO> answerVOs = BeanUtils.toBean(answers, ExamAnswerRespVO.class);
        fillAnswerOptionAndAnalysis(answerVOs, showAnswer);
        if (!showAnswer) {
            answerVOs.forEach(answerVO -> {
                answerVO.setQuestionAnswer(null);
                answerVO.setAnalysis(null);
                answerVO.setHitPoints(null);
            });
        }
        detail.setAnswers(answerVOs);
        return detail;
    }

    /**
     * 填充题目选项与解析
     */
    private void fillAnswerOptionAndAnalysis(List<ExamAnswerRespVO> answerVOs, boolean showAnswer) {
        if (CollUtil.isEmpty(answerVOs)) {
            return;
        }
        List<Long> questionIds = answerVOs.stream().map(ExamAnswerRespVO::getQuestionId)
                .distinct().collect(Collectors.toList());
        Map<Long, ExamQuestionDO> questionMap = convertMap(questionMapper.selectByIds(questionIds),
                ExamQuestionDO::getId);
        Map<Long, List<ExamQuestionOptionDO>> optionMap = questionOptionMapper.selectListByQuestionIds(questionIds)
                .stream().collect(Collectors.groupingBy(ExamQuestionOptionDO::getQuestionId));
        for (ExamAnswerRespVO answerVO : answerVOs) {
            ExamQuestionDO question = questionMap.get(answerVO.getQuestionId());
            if (question != null) {
                answerVO.setAnalysis(question.getAnalysis());
            }
            List<ExamQuestionOptionDO> options = optionMap.get(answerVO.getQuestionId());
            if (CollUtil.isEmpty(options)) {
                continue;
            }
            List<ExamAnswerRespVO.Option> optionVOs = new ArrayList<>(options.size());
            for (ExamQuestionOptionDO option : options) {
                ExamAnswerRespVO.Option optionVO = new ExamAnswerRespVO.Option();
                optionVO.setOptionKey(option.getOptionKey());
                optionVO.setContent(option.getContent());
                optionVO.setSort(option.getSort());
                // 未允许查看答案时，不返回选项正确性与解析
                if (showAnswer) {
                    optionVO.setIsCorrect(option.getIsCorrect());
                    optionVO.setAnalysis(option.getAnalysis());
                }
                optionVOs.add(optionVO);
            }
            answerVO.setOptions(optionVOs);
        }
    }

    @Override
    public ExamRecordDO getRecord(Long id) {
        return recordMapper.selectById(id);
    }

    @Override
    public PageResult<ExamRecordRespVO> getRecordPage(ExamRecordPageReqVO pageReqVO) {
        PageResult<ExamRecordDO> pageResult = recordMapper.selectPage(pageReqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamRecordRespVO> records = BeanUtils.toBean(pageResult.getList(), ExamRecordRespVO.class);
        fillSubjectName(records);
        return new PageResult<>(records, pageResult.getTotal());
    }

    /**
     * 填充科目名称（供前端列表展示）
     */
    private void fillSubjectName(List<ExamRecordRespVO> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Set<Long> subjectIds = records.stream().map(ExamRecordRespVO::getSubjectId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(subjectIds)) {
            return;
        }
        Map<Long, ExamSubjectDO> subjectMap = convertMap(subjectMapper.selectByIds(subjectIds),
                ExamSubjectDO::getId);
        records.forEach(record -> {
            ExamSubjectDO subject = subjectMap.get(record.getSubjectId());
            if (subject != null) {
                record.setSubjectName(subject.getName());
            }
        });
    }

    @Override
    public List<ExamAnswerDO> getAnswerList(Long recordId) {
        return answerMapper.selectListByRecordId(recordId);
    }

    @Override
    public List<ExamAnswerDO> getAnswerList(Collection<Long> recordIds) {
        return answerMapper.selectListByRecordIds(recordIds);
    }
    // ========== 校验 ==========

    private ExamRecordDO validateRecordAnswering(Long id) {
        ExamRecordDO record = recordMapper.selectById(id);
        if (record == null) {
            throw exception(RECORD_NOT_EXISTS);
        }
        if (!Objects.equals(record.getUserId(), SecurityFrameworkUtils.getLoginUserId())) {
            throw exception(RECORD_NOT_BELONG_TO_YOU);
        }
        if (!ExamRecordStatusEnum.ANSWERING.getStatus().equals(record.getStatus())) {
            throw exception(RECORD_NOT_ANSWERING);
        }
        if (record.getDeadlineTime() != null && LocalDateTime.now().isAfter(record.getDeadlineTime())) {
            throw exception(RECORD_DEADLINE_EXCEEDED);
        }
        return record;
    }

    // ========== 删除 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoScoreAnswer(Long answerId) {
        ExamAnswerDO answer = answerMapper.selectById(answerId);
        if (answer == null) {
            throw exception(RECORD_ANSWER_NOT_EXISTS);
        }
        if (!ExamQuestionTypeEnum.isSubjective(answer.getQuestionType())) {
            throw exception(REVIEW_ANSWER_NOT_SUBJECTIVE);
        }
        ExamQuestionDO question = questionMapper.selectById(answer.getQuestionId());
        List<ExamQuestionPointDO> points = questionPointMapper.selectListByQuestionId(answer.getQuestionId());
        List<Map<String, Object>> hitDetails = new ArrayList<>();
        BigDecimal autoScore = calcSubjectiveScore(question, points, answer.getUserAnswer(),
                answer.getFullScore(), hitDetails);
        ExamAnswerDO updateObj = new ExamAnswerDO();
        updateObj.setId(answerId);
        updateObj.setAutoScore(autoScore);
        updateObj.setScore(autoScore);
        updateObj.setHitPoints(JSONUtil.toJsonStr(hitDetails));
        updateObj.setReviewStatus(ExamReviewStatusEnum.PENDING.getStatus());
        answerMapper.updateById(updateObj);
        // 重新汇总成绩
        refreshRecordSummary(answer.getRecordId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecord(Long id) {
        if (recordMapper.selectById(id) == null) {
            throw exception(RECORD_NOT_EXISTS);
        }
        recordMapper.deleteById(id);
        answerMapper.deleteByRecordId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecordList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        recordMapper.deleteByIds(ids);
        ids.forEach(answerMapper::deleteByRecordId);
    }

}
