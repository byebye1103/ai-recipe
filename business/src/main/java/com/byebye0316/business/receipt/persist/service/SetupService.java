package com.byebye0316.business.receipt.persist.service;

import com.byebye0316.business.receipt.dto.SetupDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.Setup;

/**
* @author byebye0316
* @description 针对表【setup(菜谱具体步骤表)】的数据库操作Service
* @createDate 2026-11-24 21:22:12
*/
public interface SetupService extends IService<Setup> {

    IPage<SetupDto.VO> page(PageRequest page, SetupDto.Query query);

    SetupDto.VO detail(String id);

    String create(SetupDto.CreateRequest request);

    boolean update(String id, SetupDto.UpdateRequest request);

    boolean delete(String id);
}
