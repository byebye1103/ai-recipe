package com.byebye0316.business.edu.persist.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.byebye0316.business.edu.dto.EduPaperDto;
import com.byebye0316.business.edu.dto.EduQuestionDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.edu.persist.entity.EduPaper;
import com.byebye0316.business.edu.persist.entity.EduQuestion;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.business.edu.persist.mapper.EduPaperMapper;
import com.byebye0316.business.edu.persist.mapper.EduQuestionMapper;
import com.byebye0316.business.edu.service.EduPaperParser;
import com.byebye0316.business.edu.persist.service.EduPaperService;
import com.byebye0316.core.upload.service.ImageStorageService;
import com.byebye0316.core.auth.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EduPaperServiceImpl
        extends ServiceImpl<EduPaperMapper, EduPaper>
        implements EduPaperService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private final EduQuestionMapper questionMapper;
    private final EduPaperParser paperParser;
    private final ImageStorageService imageStorageService;
    private final ObjectMapper objectMapper;

    @Override
    public IPage<EduPaperDto.VO> page(PageRequest page, EduPaperDto.Query query) {
        return lambdaQuery()
                .like(StringUtils.hasText(query.keyword()), EduPaper::getTitle, query.keyword())
                .eq(query.status() != null, EduPaper::getStatus, query.status())
                .orderByDesc(EduPaper::getGmtCreate)
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(this::toVO);
    }

    @Override
    public EduPaperDto.Detail detail(String id) {
        EduPaper paper = getById(id);
        if (paper == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "试卷不存在");
        }
        List<EduQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<EduQuestion>()
                        .eq(EduQuestion::getPaperId, id)
                        .orderByAsc(EduQuestion::getQuestionNo));
        return new EduPaperDto.Detail(
                paper.getId(), paper.getTitle(), paper.getFileName(), paper.getSourceUrl(),
                paper.getSourceText(), paper.getQuestionCount(), paper.getTotalScore(),
                paper.getStatus(), paper.getErrorMessage(), paper.getGmtCreate(),
                questions.stream().map(this::toQuestionVO).toList());
    }

    @Override
    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "请选择试卷文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "试卷文件不能超过 5MB");
        }
        String contentType = file.getContentType();
        boolean image = contentType != null && contentType.startsWith("image/");
        boolean text = isTextFile(file.getOriginalFilename(), contentType);
        if (!image && !text) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "仅支持图片（PNG/JPG/WEBP）或 TXT/Markdown 文本试卷");
        }

        String originalName = file.getOriginalFilename();
        EduPaper paper = new EduPaper();
        paper.setTitle(stripExtension(originalName));
        paper.setFileName(originalName);
        paper.setStatus(0);
        paper.setQuestionCount(0);
        paper.setCreateUserId(CurrentUser.getUserId());
        if (image) {
            paper.setSourceUrl(imageStorageService.store(file));
            paper.setSourceText(null);
        } else {
            paper.setSourceUrl(null);
            paper.setSourceText(new String(readBytes(file), StandardCharsets.UTF_8));
        }
        save(paper);

        byte[] bytes = image ? readBytes(file) : null;
        paperParser.parseAsync(paper.getId(), bytes, image ? contentType : null,
                image ? null : paper.getSourceText());
        return paper.getId();
    }

    @Override
    public boolean retry(String id) {
        EduPaper paper = getById(id);
        if (paper == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "试卷不存在");
        }
        byte[] bytes = null;
        String contentType = null;
        if (StringUtils.hasText(paper.getSourceUrl())) {
            Optional<ImageStorageService.StoredImage> stored = imageStorageService.load(paper.getSourceUrl());
            if (stored.isEmpty()) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "原卷图片已不存在，请重新上传");
            }
            bytes = stored.get().bytes();
            contentType = stored.get().contentType();
        }
        paper.setStatus(0);
        paper.setErrorMessage(null);
        updateById(paper);
        paperParser.parseAsync(id, bytes, contentType, paper.getSourceText());
        return true;
    }

    @Override
    public boolean remove(String id) {
        questionMapper.delete(new LambdaQueryWrapper<EduQuestion>()
                                      .eq(EduQuestion::getPaperId, id));
        return removeById(id);
    }

    private EduPaperDto.VO toVO(EduPaper paper) {
        return new EduPaperDto.VO(
                paper.getId(), paper.getTitle(), paper.getFileName(), paper.getSourceUrl(),
                paper.getQuestionCount(), paper.getTotalScore(), paper.getStatus(),
                paper.getErrorMessage(), paper.getGmtCreate());
    }

    private EduQuestionDto.VO toQuestionVO(EduQuestion question) {
        return new EduQuestionDto.VO(
                question.getId(), question.getQuestionNo(), question.getSection(),
                question.getQuestionType(), question.getScore(), question.getStem(),
                readJson(question.getOptionsJson(), new TypeReference<>() {
                }),
                question.getAnswer(), question.getAnalysis(),
                readJson(question.getKnowledgeJson(), new TypeReference<List<String>>() {
                }),
                question.getDifficulty());
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception exception) {
            return null;
        }
    }

    private boolean isTextFile(String filename, String contentType) {
        if (contentType != null && contentType.startsWith("text/")) {
            return true;
        }
        String name = filename == null ? "" : filename.toLowerCase();
        return name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".markdown");
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (Exception exception) {
            throw new CustomerExpection(ErrorCode.SYSTEM_ERROR, "读取试卷文件失败");
        }
    }

    private String stripExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "未命名试卷";
        }
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }
}
