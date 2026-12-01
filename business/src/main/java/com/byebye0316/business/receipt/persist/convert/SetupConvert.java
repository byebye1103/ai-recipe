package com.byebye0316.business.receipt.persist.convert;

import com.byebye0316.business.receipt.dto.AppReceiptDto;
import com.byebye0316.business.receipt.dto.SetupDto;
import com.byebye0316.business.receipt.persist.entity.Setup;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SetupConvert {

    SetupDto.VO toVO(Setup entity);

    List<SetupDto.VO> toVOs(List<Setup> entities);

    Setup fromCreate(SetupDto.CreateRequest request);

    /** 菜谱新增时的嵌套步骤节点 -> 步骤实体（receiptId/preId/stepNo 由服务层按链顺序维护） */
    Setup fromStepNode(AppReceiptDto.StepNode node);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(SetupDto.UpdateRequest request, @MappingTarget Setup entity);
}
