package com.byebye0316.business.receipt.persist.service.impl;
import lombok.RequiredArgsConstructor;

import com.byebye0316.business.receipt.persist.convert.SetupConvert;

import com.byebye0316.business.receipt.dto.SetupDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.Setup;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.business.receipt.persist.mapper.SetupMapper;
import com.byebye0316.business.receipt.persist.service.SetupService;
import org.springframework.stereotype.Service;

/**
* @author byebye0316
* @description 针对表【setup(菜谱具体步骤表)】的数据库操作Service实现
* @createDate 2026-11-24 21:22:12
*/
@Service
@RequiredArgsConstructor
public class SetupServiceImpl extends ServiceImpl<SetupMapper, Setup>
        implements SetupService {
    private final SetupConvert setupConvert;


    @Override
    public IPage<SetupDto.VO> page(
            PageRequest page, SetupDto.Query query) {
        return lambdaQuery()
                .eq(query.receiptId() != null, Setup::getReceiptId, query.receiptId())
                .orderByAsc(Setup::getStepNo)
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(setupConvert::toVO);
    }

    @Override
    public SetupDto.VO detail(String id) {
        Setup entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "步骤不存在");
        }
        return setupConvert.toVO(entity);
    }

    @Override
    public String create(SetupDto.CreateRequest request) {
        Setup entity = setupConvert.fromCreate(request);
        save(entity);
        return entity.getId();
    }

    @Override
    public boolean update(String id, SetupDto.UpdateRequest request) {
        Setup entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "步骤不存在");
        }
        setupConvert.update(request, entity);
        return updateById(entity);
    }

    @Override
    public boolean delete(String id) {
        return removeById(id);
    }
}
