package com.byebye0316.core.dict.convert;

import com.byebye0316.core.dict.entity.SysDict;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysDictConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    @Mapping(target = "tagType", expression = "java(org.springframework.util.StringUtils.hasText(body.getTagType()) ? body.getTagType() : \"info\")")
    @Mapping(target = "sortNo", expression = "java(body.getSortNo() == null ? 0 : body.getSortNo())")
    @Mapping(target = "status", expression = "java(body.getStatus() == null ? 1 : body.getStatus())")
    SysDict fromCreate(SysDict body);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    @Mapping(target = "tagType", expression = "java(org.springframework.util.StringUtils.hasText(body.getTagType()) ? body.getTagType() : \"info\")")
    @Mapping(target = "sortNo", expression = "java(body.getSortNo() == null ? 0 : body.getSortNo())")
    @Mapping(target = "status", expression = "java(body.getStatus() == null ? 1 : body.getStatus())")
    void update(SysDict body, @MappingTarget SysDict entity);
}
