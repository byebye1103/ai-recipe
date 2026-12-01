package com.byebye0316.business.edu.persist.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.business.edu.dto.EduPaperDto;
import com.byebye0316.common.dto.PageRequest;
import org.springframework.web.multipart.MultipartFile;

public interface EduPaperService {

    IPage<EduPaperDto.VO> page(PageRequest page, EduPaperDto.Query query);

    EduPaperDto.Detail detail(String id);

    /** 上传试卷并异步 AI 解析，返回试卷ID */
    String upload(MultipartFile file);

    /** 重新解析已上传的试卷 */
    boolean retry(String id);

    boolean remove(String id);
}
