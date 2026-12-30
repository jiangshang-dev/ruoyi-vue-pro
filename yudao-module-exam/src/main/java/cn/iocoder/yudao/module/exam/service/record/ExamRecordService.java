package cn.iocoder.yudao.module.exam.service.record;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.record.vo.*;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamAnswerDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import jakarta.validation.Valid;

import java.util.Collection;
import java.util.List;

/**
 * 作答记录 Service 接口
 *
 * 负责：开始考试 / 开始练习、作答保存、交卷判分、成绩汇总
 */
public interface ExamRecordService {

    /**
     * 开始考试：按试卷题目生成答题明细快照
     *
     * @param createReqVO 开始考试参数
     * @return 作答记录编号
     */
    Long createExamRecord(@Valid ExamRecordCreateReqVO createReqVO);

    /**
     * 开始练习：按科目 / 知识点 / 题型 / 难度抽题，并生成答题明细快照
     *
     * @param createReqVO 开始练习参数
     * @return 作答记录编号
     */
    Long createPracticeRecord(@Valid ExamPracticeCreateReqVO createReqVO);

    /**
     * 保存单题作答（自动保存，不判分）
     *
     * @param saveReqVO 保存参数
     */
    void saveAnswer(@Valid ExamAnswerSaveReqVO saveReqVO);

    /**
     * 交卷并判分
     *
     * @param submitReqVO 交卷参数
     * @return 判分结果
     */
    ExamRecordSubmitRespVO submitRecord(@Valid ExamRecordSubmitReqVO submitReqVO);

    /**
     * 获得作答详情（含答题明细、选项、答案解析），仅本人可查看
     *
     * @param id 作答记录编号
     * @return 作答详情
     */
    ExamRecordDetailRespVO getRecordDetail(Long id);

    /**
     * 获得练习/背题模式的作答详情（作答过程中即可看答案解析），仅本人练习记录可强制展示
     *
     * @param id 作答记录编号
     * @return 作答详情（showAnswer=true）
     */
    ExamRecordDetailRespVO getPracticeRecordDetail(Long id);

    /**
     * 获得作答记录
     *
     * @param id 编号
     * @return 作答记录
     */
    ExamRecordDO getRecord(Long id);

    /**
     * 获得作答记录分页
     *
     * @param pageReqVO 分页查询
     * @return 作答记录分页
     */
    PageResult<ExamRecordRespVO> getRecordPage(ExamRecordPageReqVO pageReqVO);

    /**
     * 获得指定作答记录的答题明细
     *
     * @param recordId 作答记录编号
     * @return 答题明细列表
     */
    List<ExamAnswerDO> getAnswerList(Long recordId);

    /**
     * 获得多个作答记录的答题明细
     *
     * @param recordIds 作答记录编号集合
     * @return 答题明细列表
     */
    List<ExamAnswerDO> getAnswerList(Collection<Long> recordIds);

    /**
     * 重新汇总作答记录的成绩（交卷判分、阅卷完成后调用）
     *
     * @param recordId 作答记录编号
     */
    void refreshRecordSummary(Long recordId);

    /**
     * 重新执行单题的关键词自动评分（主观题）
     *
     * @param answerId 答题编号
     */
    void autoScoreAnswer(Long answerId);

    /**
     * 删除作答记录（含答题明细）
     *
     * @param id 编号
     */
    void deleteRecord(Long id);

    /**
     * 批量删除作答记录（含答题明细）
     *
     * @param ids 编号数组
     */
    void deleteRecordList(List<Long> ids);

}
