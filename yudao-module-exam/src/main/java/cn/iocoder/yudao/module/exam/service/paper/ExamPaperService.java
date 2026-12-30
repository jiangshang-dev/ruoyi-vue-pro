package cn.iocoder.yudao.module.exam.service.paper;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSimpleRespVO;

import java.util.List;

/**
 * 试卷 Service 接口
 */
public interface ExamPaperService {

    /**
     * 创建试卷（含试卷题目）
     *
     * @param createReqVO 创建信息
     * @return 试卷编号
     */
    Long createPaper(ExamPaperSaveReqVO createReqVO);

    /**
     * 更新试卷（含试卷题目，先删后插）
     *
     * @param updateReqVO 更新信息
     */
    void updatePaper(ExamPaperSaveReqVO updateReqVO);

    /**
     * 删除试卷（含试卷题目）
     *
     * @param id 试卷编号
     */
    void deletePaper(Long id);

    /**
     * 批量删除试卷（含试卷题目）
     *
     * @param ids 试卷编号数组
     */
    void deletePaperList(List<Long> ids);

    /**
     * 获得试卷详情（含题目明细）
     *
     * @param id 试卷编号
     * @return 试卷详情
     */
    ExamPaperRespVO getPaper(Long id);

    /**
     * 获得试卷分页
     *
     * @param pageReqVO 分页查询条件
     * @return 试卷分页
     */
    PageResult<ExamPaperRespVO> getPaperPage(ExamPaperPageReqVO pageReqVO);

    /**
     * 获得指定科目下已开启的试卷列表，按 sort 升序
     *
     * @param subjectId 科目编号，为空表示全部
     * @return 试卷精简列表
     */
    List<ExamPaperSimpleRespVO> getSimplePaperList(Long subjectId);

    /**
     * 发布试卷：置发布时间为当前时间，并开启试卷
     *
     * @param id 试卷编号
     */
    void publishPaper(Long id);

}
