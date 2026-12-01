package com.byebye0316.business.receipt.persist.service;

import com.byebye0316.business.receipt.dto.AppReceiptDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.AppReceipt;

/**
 * @author byebye0316
 * @description 针对表【app_receipt(菜谱信息表)】的数据库操作Service
 * @createDate 2026-11-24 21:22:12
 */
public interface AppReceiptService extends IService<AppReceipt> {

    IPage<AppReceiptDto.VO> page(PageRequest page, AppReceiptDto.Query query);

    AppReceiptDto.VO detail(String id);

    String create(AppReceiptDto.CreateRequest request);

    boolean update(String id, AppReceiptDto.UpdateRequest request);

    boolean delete(String id);

    /** 兼容旧入口：当前用户菜谱分页。 */
    IPage<AppReceiptDto.VO> getAllReceipt(PageRequest page);
}
