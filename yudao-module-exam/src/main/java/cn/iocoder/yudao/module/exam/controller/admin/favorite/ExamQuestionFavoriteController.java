package cn.iocoder.yudao.module.exam.controller.admin.favorite;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoritePageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.favorite.vo.ExamQuestionFavoriteRespVO;
import cn.iocoder.yudao.module.exam.service.favorite.ExamQuestionFavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 题目收藏")
@RestController
@RequestMapping("/exam/favorite")
@Validated
public class ExamQuestionFavoriteController {

    @Resource
    private ExamQuestionFavoriteService examFavoriteService;

    @GetMapping("/page")
    @Operation(summary = "获得我的收藏分页")
    public CommonResult<PageResult<ExamQuestionFavoriteRespVO>> getFavoritePage(
            @Valid ExamQuestionFavoritePageReqVO pageReqVO) {
        return success(examFavoriteService.getFavoritePage(pageReqVO));
    }

    @GetMapping("/is-favorite")
    @Operation(summary = "判断当前用户是否已收藏某题")
    @Parameter(name = "questionId", description = "题目编号", required = true, example = "1")
    public CommonResult<Boolean> isFavorite(@RequestParam("questionId") Long questionId) {
        return success(examFavoriteService.isFavorite(questionId));
    }

    @PostMapping("/toggle")
    @Operation(summary = "切换收藏状态", description = "已收藏则取消，未收藏则收藏")
    @Parameter(name = "questionId", description = "题目编号", required = true, example = "1")
    public CommonResult<Boolean> toggleFavorite(@RequestParam("questionId") Long questionId) {
        return success(examFavoriteService.toggleFavorite(questionId));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "取消收藏")
    @Parameter(name = "id", description = "收藏编号", required = true, example = "1")
    public CommonResult<Boolean> deleteFavorite(@RequestParam("id") Long id) {
        examFavoriteService.deleteFavorite(id);
        return success(true);
    }

}
