package com.byebye0316.business.ai.persist.service;

import com.byebye0316.business.ai.dto.AiConfigDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.ai.persist.entity.AiConfig;

/**
 * @author byebye0316
 * @description 针对表【ai_config(AI模型配置表)】的数据库操作Service
 * @createDate 2026-11-24 21:22:12
 */
public interface AiConfigService extends IService<AiConfig> {

    IPage<AiConfigDto.VO> page(PageRequest page, AiConfigDto.Query query);

    AiConfigDto.VO detail(String id);

    String create(AiConfigDto.CreateRequest request);

    boolean update(String id, AiConfigDto.UpdateRequest request);

    boolean delete(String id);

    /** 兼容旧接口：当前用户配置分页。 */
    IPage<AiConfigDto.VO> getModelList(PageRequest page);
}
