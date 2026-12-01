package com.byebye0316.business.ai.persist.service.impl;
import lombok.RequiredArgsConstructor;

import com.byebye0316.business.ai.persist.convert.AiConfigConvert;

import com.byebye0316.business.ai.dto.AiConfigDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.ai.persist.entity.AiConfig;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.business.ai.persist.mapper.AiConfigMapper;
import com.byebye0316.business.ai.persist.service.AiConfigService;
import com.byebye0316.core.auth.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * @author byebye0316
 * @description 针对表【ai_config(AI模型配置表)】的数据库操作Service实现
 * @createDate 2026-11-24 21:22:12
 */
@Service
@RequiredArgsConstructor
public class AiConfigServiceImpl
        extends ServiceImpl<AiConfigMapper, AiConfig>
        implements AiConfigService {
    private final AiConfigConvert aiConfigConvert;


    @Override
    public IPage<AiConfigDto.VO> page(
            PageRequest page, AiConfigDto.Query query) {
        return lambdaQuery()
                // userId 为空时查全量（管理台视角），传入时按用户过滤
                .eq(query.userId() != null, AiConfig::getUserId, query.userId())
                .like(StringUtils.hasText(query.configName()), AiConfig::getConfigName, query.configName())
                .eq(query.modelType() != null, AiConfig::getModelType, query.modelType())
                .eq(query.status() != null, AiConfig::getStatus, query.status())
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(aiConfigConvert::toVO);
    }

    @Override
    public AiConfigDto.VO detail(String id) {
        AiConfig entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "配置不存在");
        }
        return aiConfigConvert.toVO(entity);
    }

    @Override
    public String create(AiConfigDto.CreateRequest request) {
        AiConfig entity = aiConfigConvert.fromCreate(request);
        entity.setUserId(CurrentUser.getUserId());
        save(entity);
        return entity.getId();
    }

    @Override
    public boolean update(String id, AiConfigDto.UpdateRequest request) {
        AiConfig entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "配置不存在");
        }
        aiConfigConvert.update(request, entity);
        return updateById(entity);
    }

    @Override
    public boolean delete(String id) {
        return removeById(id);
    }

    @Override
    public IPage<AiConfigDto.VO> getModelList(PageRequest page) {
        return page(page, new AiConfigDto.Query(null, null, null, null));
    }
}
