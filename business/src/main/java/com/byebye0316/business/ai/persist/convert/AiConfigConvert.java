package com.byebye0316.business.ai.persist.convert;

import com.byebye0316.business.ai.dto.AiConfigDto;
import com.byebye0316.business.ai.persist.entity.AiConfig;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AiConfigConvert {

    AiConfigDto.VO toVO(AiConfig entity);

    List<AiConfigDto.VO> toVOs(List<AiConfig> entities);

    AiConfig fromCreate(AiConfigDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(AiConfigDto.UpdateRequest request, @MappingTarget AiConfig entity);
}
