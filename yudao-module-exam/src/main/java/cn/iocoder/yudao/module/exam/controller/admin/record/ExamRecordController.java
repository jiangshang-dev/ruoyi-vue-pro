package cn.iocoder.yudao.module.exam.controller.admin.record;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.record.vo.*;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamAnswerDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import cn.iocoder.yudao.module.exam.service.record.ExamRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 刷题考试记录")
@RestController
@RequestMapping("/exam/record")
@Validated
public class ExamRecordController {

    @Resource
    private ExamRecordService examRecordService;

    @PostMapping("/create-exam")
    @Operation(summary = "开始考试", description = "按试卷生成作答记录与答题明细快照")
    public CommonResult<Long> createExamRecord(@Valid @RequestBody ExamRecordCreateReqVO createReqVO) {
        return success(examRecordService.createExamRecord(createReqVO));
    }

    @PostMapping("/create-practice")
    @Operation(summary = "开始练习", description = "按科目 / 知识点 / 题型 / 难度抽题并生成作答记录")
    public CommonResult<Long> createPracticeRecord(@Valid @RequestBody ExamPracticeCreateReqVO createReqVO) {
        return success(examRecordService.createPracticeRecord(createReqVO));
    }

    @PutMapping("/save-answer")
    @Operation(summary = "保存单题作答", description = "自动保存，不判分")
    public CommonResult<Boolean> saveAnswer(@Valid @RequestBody ExamAnswerSaveReqVO saveReqVO) {
        examRecordService.saveAnswer(saveReqVO);
        return success(true);
    }

    @PostMapping("/submit")
    @Operation(summary = "交卷判分", description = "客观题自动判分，主观题关键词自动评分后进入待阅卷")
    public CommonResult<ExamRecordSubmitRespVO> submitRecord(@Valid @RequestBody ExamRecordSubmitReqVO submitReqVO) {
        return success(examRecordService.submitRecord(submitReqVO));
    }

    @GetMapping("/detail")
    @Operation(summary = "获得作答详情", description = "含答题明细、选项与答案解析，仅本人可查看")
    @Parameter(name = "id", description = "作答记录编号", required = true, example = "1")
    public CommonResult<ExamRecordDetailRespVO> getRecordDetail(@RequestParam("id") Long id) {
        return success(examRecordService.getRecordDetail(id));
    }

    @GetMapping("/practice-detail")
    @Operation(summary = "获得练习/背题模式详情", description = "练习记录在作答过程中返回答案与解析，仅本人可查看；考试记录不提前泄题")
    @Parameter(name = "id", description = "作答记录编号", required = true, example = "1")
    public CommonResult<ExamRecordDetailRespVO> getPracticeRecordDetail(@RequestParam("id") Long id) {
        return success(examRecordService.getPracticeRecordDetail(id));
    }

    @GetMapping("/get")
    @Operation(summary = "获得作答记录")
    @Parameter(name = "id", description = "作答记录编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:record:query')")
    public CommonResult<ExamRecordRespVO> getRecord(@RequestParam("id") Long id) {
        ExamRecordDO record = examRecordService.getRecord(id);
        return success(BeanUtils.toBean(record, ExamRecordRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得作答记录分页")
    @PreAuthorize("@ss.hasPermission('exam:record:query')")
    public CommonResult<PageResult<ExamRecordRespVO>> getRecordPage(@Valid ExamRecordPageReqVO pageReqVO) {
        return success(examRecordService.getRecordPage(pageReqVO));
    }

    @GetMapping("/answer-list")
    @Operation(summary = "获得答题明细列表", description = "按作答记录查询全部答题明细")
    @Parameter(name = "recordId", description = "作答记录编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:record:query')")
    public CommonResult<List<ExamAnswerRespVO>> getAnswerList(@RequestParam("recordId") Long recordId) {
        List<ExamAnswerDO> list = examRecordService.getAnswerList(recordId);
        return success(BeanUtils.toBean(list, ExamAnswerRespVO.class));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除作答记录")
    @Parameter(name = "id", description = "作答记录编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:record:delete')")
    public CommonResult<Boolean> deleteRecord(@RequestParam("id") Long id) {
        examRecordService.deleteRecord(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除作答记录")
    @Parameter(name = "ids", description = "作答记录编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:record:delete')")
    public CommonResult<Boolean> deleteRecordList(@RequestParam("ids") List<Long> ids) {
        examRecordService.deleteRecordList(ids);
        return success(true);
    }

}
