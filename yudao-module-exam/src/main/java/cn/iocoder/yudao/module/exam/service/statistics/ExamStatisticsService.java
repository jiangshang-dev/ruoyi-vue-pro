package cn.iocoder.yudao.module.exam.service.statistics;

import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamQuestionTypeStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamSubjectQuestionStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamTrendRespVO;

import java.util.List;

/**
 * 考试数据看板统计 Service 接口
 */
public interface ExamStatisticsService {

    /**
     * 总览卡片数据
     *
     * @return 总览统计
     */
    ExamStatisticsOverviewRespVO getOverview();

    /**
     * 题目类型分布
     *
     * @return 各类型题量
     */
    List<ExamQuestionTypeStatRespVO> getQuestionTypeStatistics();

    /**
     * 科目题量分布（取题量前 15）
     *
     * @return 科目题量
     */
    List<ExamSubjectQuestionStatRespVO> getSubjectQuestionStatistics();

    /**
     * 近 N 天考试量 / 新增学员 / 发放积分趋势，按日期补零
     *
     * @param days 天数，只允许 7 或 30，其他值按 7 处理
     * @return 每日趋势
     */
    List<ExamTrendRespVO> getTrend(Integer days);

}
