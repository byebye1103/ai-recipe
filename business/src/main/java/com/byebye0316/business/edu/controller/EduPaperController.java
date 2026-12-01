package com.byebye0316.business.edu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.business.edu.dto.EduPaperDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.common.result.Result;
import com.byebye0316.business.edu.persist.service.EduPaperService;
import com.byebye0316.common.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Tag(name = "试卷分析", description = "上传试卷、AI 解析并逐题入库")
@RequestMapping("/edu/paper")
@RequiredArgsConstructor
public class EduPaperController {

    private final EduPaperService eduPaperService;

    @Operation(summary = "上传并解析试卷", description = "支持 PNG/JPG/WEBP 图片与 TXT/Markdown 文本")
    @PostMapping("/parse")
    public Result<String> parse(@RequestParam("file") MultipartFile file) {
        SecurityUtil.requirePerms("edu:paper:parse");
        return Result.ok(eduPaperService.upload(file));
    }

    @Operation(summary = "试卷分页", description = "按条件查询试卷解析记录")
    @GetMapping
    public Result<IPage<EduPaperDto.VO>> page(
            @ParameterObject @Valid @ModelAttribute PageRequest page,
            @ParameterObject @Valid @ModelAttribute EduPaperDto.Query query) {
        return Result.ok(eduPaperService.page(page, query));
    }

    @Operation(summary = "试卷详情", description = "含全部题目、答案、解题思路与知识点")
    @GetMapping("/{id}")
    public Result<EduPaperDto.Detail> detail(@Parameter(description = "试卷ID") @PathVariable String id) {
        return Result.ok(eduPaperService.detail(id));
    }

    @Operation(summary = "重新解析", description = "AI 解析失败后可重试")
    @PostMapping("/{id}/retry")
    public Result<Boolean> retry(@Parameter(description = "试卷ID") @PathVariable String id) {
        SecurityUtil.requirePerms("edu:paper:parse");
        return Result.ok(eduPaperService.retry(id));
    }

    @Operation(summary = "删除试卷", description = "同时删除该试卷下全部题目")
    @DeleteMapping("/{id}")
    public Result<Boolean> remove(@Parameter(description = "试卷ID") @PathVariable String id) {
        SecurityUtil.requirePerms("edu:paper:parse");
        return Result.ok(eduPaperService.remove(id));
    }
}
