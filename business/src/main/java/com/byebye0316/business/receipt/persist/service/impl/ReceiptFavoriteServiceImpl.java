package com.byebye0316.business.receipt.persist.service.impl;
import lombok.RequiredArgsConstructor;

import com.byebye0316.business.receipt.persist.convert.ReceiptFavoriteConvert;

import com.byebye0316.business.receipt.dto.ReceiptFavoriteDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.ReceiptFavorite;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.business.receipt.persist.mapper.ReceiptFavoriteMapper;
import com.byebye0316.business.receipt.persist.service.ReceiptFavoriteService;
import com.byebye0316.core.auth.util.CurrentUser;
import org.springframework.stereotype.Service;

/**
* @author byebye0316
* @description 针对表【receipt_favorite(菜谱收藏表)】的数据库操作Service实现
* @createDate 2026-11-24 21:22:12
*/
@Service
@RequiredArgsConstructor
public class ReceiptFavoriteServiceImpl extends ServiceImpl<ReceiptFavoriteMapper, ReceiptFavorite>
        implements ReceiptFavoriteService {
    private final ReceiptFavoriteConvert receiptFavoriteConvert;


    @Override
    public IPage<ReceiptFavoriteDto.VO> page(
            PageRequest page, ReceiptFavoriteDto.Query query) {
        return lambdaQuery()
                // userId 为空时查全量（管理台视角），传入时按用户过滤
                .eq(query.userId() != null, ReceiptFavorite::getUserId, query.userId())
                .eq(query.receiptId() != null, ReceiptFavorite::getReceiptId, query.receiptId())
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(receiptFavoriteConvert::toVO);
    }

    @Override
    public ReceiptFavoriteDto.VO detail(String id) {
        ReceiptFavorite entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "收藏不存在");
        }
        return receiptFavoriteConvert.toVO(entity);
    }

    @Override
    public String create(ReceiptFavoriteDto.CreateRequest request) {
        ReceiptFavorite entity = receiptFavoriteConvert.fromCreate(request);
        entity.setUserId(CurrentUser.getUserId());
        save(entity);
        return entity.getId();
    }

    @Override
    public boolean update(String id, ReceiptFavoriteDto.UpdateRequest request) {
        ReceiptFavorite entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "收藏不存在");
        }
        receiptFavoriteConvert.update(request, entity);
        return updateById(entity);
    }

    @Override
    public boolean delete(String id) {
        return removeById(id);
    }
}
