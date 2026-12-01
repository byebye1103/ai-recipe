package com.byebye0316.business.receipt.persist.convert;

import com.byebye0316.business.receipt.dto.ReceiptFavoriteDto;
import com.byebye0316.business.receipt.persist.entity.ReceiptFavorite;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ReceiptFavoriteConvert {

    ReceiptFavoriteDto.VO toVO(ReceiptFavorite entity);

    List<ReceiptFavoriteDto.VO> toVOs(List<ReceiptFavorite> entities);

    ReceiptFavorite fromCreate(ReceiptFavoriteDto.CreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ReceiptFavoriteDto.UpdateRequest request, @MappingTarget ReceiptFavorite entity);
}
