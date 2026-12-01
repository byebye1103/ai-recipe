package com.byebye0316.business.ai.persist.convert;

import com.byebye0316.business.ai.dto.AiChatSessionDto;
import com.byebye0316.business.ai.persist.entity.AiChatSession;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AiChatSessionConvert {

    AiChatSessionDto.VO toVO(AiChatSession entity);

    List<AiChatSessionDto.VO> toVOs(List<AiChatSession> entities);

    AiChatSession fromCreate(AiChatSessionDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(AiChatSessionDto.UpdateRequest request, @MappingTarget AiChatSession entity);
}
