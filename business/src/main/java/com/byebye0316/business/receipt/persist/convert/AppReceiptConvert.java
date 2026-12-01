package com.byebye0316.business.receipt.persist.convert;

import com.byebye0316.business.receipt.dto.AppReceiptDto;
import com.byebye0316.business.receipt.persist.entity.AppReceipt;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AppReceiptConvert {

    AppReceiptDto.VO toVO(AppReceipt entity);

    List<AppReceiptDto.VO> toVOs(List<AppReceipt> entities);

    AppReceipt fromCreate(AppReceiptDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(AppReceiptDto.UpdateRequest request, @MappingTarget AppReceipt entity);
}
