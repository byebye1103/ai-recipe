package com.byebye0316.core.user.convert;

import com.byebye0316.core.user.dto.User;
import com.byebye0316.core.user.entity.AppUser;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AppUserConvert {

    User.VO toVO(AppUser entity);

    List<User.VO> toVOs(List<AppUser> entities);

    AppUser fromCreate(User.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(User.UpdateRequest request, @MappingTarget AppUser entity);
}
