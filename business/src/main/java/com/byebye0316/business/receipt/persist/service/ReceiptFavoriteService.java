package com.byebye0316.business.receipt.persist.service;

import com.byebye0316.business.receipt.dto.ReceiptFavoriteDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.ReceiptFavorite;

/**
* @author byebye0316
* @description 针对表【receipt_favorite(菜谱收藏表)】的数据库操作Service
* @createDate 2026-11-24 21:22:12
*/
public interface ReceiptFavoriteService extends IService<ReceiptFavorite> {

    IPage<ReceiptFavoriteDto.VO> page(PageRequest page, ReceiptFavoriteDto.Query query);

    ReceiptFavoriteDto.VO detail(String id);

    String create(ReceiptFavoriteDto.CreateRequest request);

    boolean update(String id, ReceiptFavoriteDto.UpdateRequest request);

    boolean delete(String id);
}
