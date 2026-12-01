package com.byebye0316.core.dict.convert;

import com.byebye0316.core.dict.entity.SysDictType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysDictTypeConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    @Mapping(target = "itemCount", ignore = true)
    @Mapping(target = "sortNo", expression = "java(body.getSortNo() == null ? 0 : body.getSortNo())")
    @Mapping(target = "status", expression = "java(body.getStatus() == null ? 1 : body.getStatus())")
    SysDictType fromCreate(SysDictType body);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gmtCreate", ignore = true)
    @Mapping(target = "gmtModified", ignore = true)
    @Mapping(target = "itemCount", ignore = true)
    @Mapping(target = "sortNo", expression = "java(body.getSortNo() == null ? 0 : body.getSortNo())")
    @Mapping(target = "status", expression = "java(body.getStatus() == null ? 1 : body.getStatus())")
    void update(SysDictType body, @MappingTarget SysDictType entity);
}
