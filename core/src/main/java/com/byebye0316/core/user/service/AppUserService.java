package com.byebye0316.core.user.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.user.dto.User;
import com.byebye0316.core.user.entity.AppUser;

/**
 * @author byebye0316
 * @description 针对表【app_user(用户基本信息表)】的数据库操作Service
 * @createDate 2026-11-24 21:22:12
 */
public interface AppUserService extends IService<AppUser> {

    IPage<User.VO> page(PageRequest page, User.Query query);

    User.VO detail(String id);

    String create(User.CreateRequest request);

    boolean update(String id, User.UpdateRequest request);

    boolean delete(String id);

    AppUser getUserInfoById(String id);
}
