package com.byebye0316.core.tool.convert;

import com.byebye0316.core.tool.dto.Tool;
import com.byebye0316.core.tool.entity.SysTool;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysToolConvert {

    Tool.VO toVO(SysTool entity);

    List<Tool.VO> toVOs(List<SysTool> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    @Mapping(target = "code", expression = "java(request.code() == null ? null : request.code().trim())")
    SysTool fromCreate(Tool.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    void update(Tool.UpdateRequest request, @MappingTarget SysTool entity);
}
