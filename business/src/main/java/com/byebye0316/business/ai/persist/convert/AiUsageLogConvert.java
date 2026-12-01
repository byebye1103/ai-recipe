package com.byebye0316.business.ai.persist.convert;

import com.byebye0316.business.ai.dto.AiUsageLogDto;
import com.byebye0316.business.ai.persist.entity.AiUsageLog;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AiUsageLogConvert {

    AiUsageLogDto.VO toVO(AiUsageLog entity);

    List<AiUsageLogDto.VO> toVOs(List<AiUsageLog> entities);

    AiUsageLog fromCreate(AiUsageLogDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(AiUsageLogDto.UpdateRequest request, @MappingTarget AiUsageLog entity);
}
