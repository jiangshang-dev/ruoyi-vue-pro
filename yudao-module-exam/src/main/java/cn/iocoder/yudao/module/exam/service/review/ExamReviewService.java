package cn.iocoder.yudao.module.exam.service.review;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewBatchReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewRespVO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 阅卷 Service 接口
 *
 * 负责：待阅卷分页查询、主观题打分、批量阅卷
 */
public interface ExamReviewService {

    /**
     * 获得阅卷分页（默认只查询主观题）
     *
     * @param pageReqVO 分页查询
     * @return 阅卷分页
     */
    PageResult<ExamReviewRespVO> getReviewPage(ExamReviewPageReqVO pageReqVO);

    /**
     * 获得指定作答记录的阅卷明细（含客观题，便于整体复盘）
     *
     * @param recordId 作答记录编号
     * @return 阅卷明细列表
     */
    List<ExamReviewRespVO> getReviewListByRecordId(Long recordId);

    /**
     * 单题阅卷打分
     *
     * @param reviewReqVO 阅卷参数
     */
    void reviewAnswer(@Valid ExamReviewReqVO reviewReqVO);

    /**
     * 批量阅卷打分
     *
     * @param batchReqVO 批量阅卷参数
     */
    void reviewAnswerBatch(@Valid ExamReviewBatchReqVO batchReqVO);

}
