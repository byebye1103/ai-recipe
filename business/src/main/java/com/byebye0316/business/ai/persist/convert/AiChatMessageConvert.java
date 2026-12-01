package com.byebye0316.business.ai.persist.convert;

import com.byebye0316.business.ai.dto.AiChatMessageDto;
import com.byebye0316.business.ai.persist.entity.AiChatMessage;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AiChatMessageConvert {

    AiChatMessageDto.VO toVO(AiChatMessage entity);

    List<AiChatMessageDto.VO> toVOs(List<AiChatMessage> entities);

    AiChatMessage fromCreate(AiChatMessageDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(AiChatMessageDto.UpdateRequest request, @MappingTarget AiChatMessage entity);
}
