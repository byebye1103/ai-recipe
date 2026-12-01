package com.byebye0316.business.receipt.persist.service.impl;
import lombok.RequiredArgsConstructor;

import com.byebye0316.business.receipt.persist.convert.AppReceiptConvert;
import com.byebye0316.business.receipt.persist.convert.SetupConvert;

import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.business.receipt.dto.AppReceiptDto;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.business.receipt.persist.entity.AppReceipt;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.business.receipt.persist.entity.Setup;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.core.notification.event.NotificationEvent;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.business.receipt.persist.mapper.AppReceiptMapper;
import com.byebye0316.business.receipt.persist.service.AppReceiptService;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.business.receipt.persist.service.SetupService;
import com.byebye0316.core.auth.util.CurrentUser;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * @author byebye0316
 * @description 针对表【app_receipt(菜谱信息表)】的数据库操作Service实现
 * @createDate 2026-11-24 21:22:12
 */
@Service
@RequiredArgsConstructor
public class AppReceiptServiceImpl
        extends ServiceImpl<AppReceiptMapper, AppReceipt>
        implements AppReceiptService {
    private final AppReceiptConvert appReceiptConvert;
    private final SetupConvert setupConvert;
    private final SetupService setupService;
    private final AppUserService appUserService;
    private final ApplicationEventPublisher eventPublisher;


    @Override
    public IPage<AppReceiptDto.VO> page(
            PageRequest page, AppReceiptDto.Query query) {
        return lambdaQuery()
                // userId 为空时查全量（管理台视角），传入时按用户过滤
                .eq(query.userId() != null, AppReceipt::getUserId, query.userId())
                .like(StringUtils.hasText(query.title()), AppReceipt::getTitle, query.title())
                .eq(StringUtils.hasText(query.category()), AppReceipt::getCategory, query.category())
                .eq(query.status() != null, AppReceipt::getStatus, query.status())
                .page(new Page<>(page.currentPage(), page.pageSize()))
                .convert(appReceiptConvert::toVO);
    }

    @Override
    public AppReceiptDto.VO detail(String id) {
        AppReceipt entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "菜谱不存在");
        }
        return appReceiptConvert.toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(AppReceiptDto.CreateRequest request) {
        AppReceipt entity = appReceiptConvert.fromCreate(request);
        entity.setUserId(CurrentUser.getUserId());
        // difficulty/servings/sourceType/status/isDeleted 为空时由数据库默认值兜底
        save(entity);
        saveSteps(entity.getId(), request.children());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(String id, AppReceiptDto.UpdateRequest request) {
        AppReceipt entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "菜谱不存在");
        }
        Integer previousStatus = entity.getStatus();
        appReceiptConvert.update(request, entity);
        updateById(entity);
        // 步骤整体替换：逻辑删除旧步骤，再按 children 链重建
        setupService.lambdaUpdate()
                    .eq(Setup::getReceiptId, id)
                    .remove();
        saveSteps(id, request.children());
        // 通知触发：菜谱首次发布时通知租户内全部启用用户（事件异步落库+推送）
        if (Integer.valueOf(1).equals(entity.getStatus())
                && !Integer.valueOf(1).equals(previousStatus)) {
            publishReceiptPublished(entity);
        }
        return true;
    }

    /** 菜谱发布通知：接收人为当前上下文租户内的启用用户（平台上下文则全员）。 */
    private void publishReceiptPublished(AppReceipt receipt) {
        String publisher = CurrentUser.get().getNickname();
        List<String> userIds = appUserService.lambdaQuery()
                                             .eq(AppUser::getStatus, 1)
                                             .list()
                                             .stream()
                                             .map(AppUser::getId)
                                             .toList();
        if (userIds.isEmpty()) {
            return;
        }
        eventPublisher.publishEvent(NotificationEvent.success(
                TenantContextHolder.get(),
                userIds,
                "菜谱已发布：" + receipt.getTitle(),
                publisher + " 发布了菜谱《" + receipt.getTitle() + "》，快去看看吧。",
                "RECEIPT",
                receipt.getId()
        ));
    }

    /** 沿嵌套 children 链落库步骤，自动维护序号与前置步骤 */
    private void saveSteps(String receiptId, AppReceiptDto.StepNode root) {
        String preId = null;
        int stepNo = 1;
        AppReceiptDto.StepNode node = root;
        while (node != null) {
            Setup step = setupConvert.fromStepNode(node);
            step.setReceiptId(receiptId);
            step.setPreId(preId);
            step.setStepNo(node.stepNo() == null ? stepNo : node.stepNo());
            setupService.save(step);
            preId = step.getId();
            node = node.children();
            stepNo++;
        }
    }

    @Override
    public boolean delete(String id) {
        return removeById(id);
    }

    @Override
    public IPage<AppReceiptDto.VO> getAllReceipt(PageRequest page) {
        return page(page, new AppReceiptDto.Query(null, null, null, null));
    }
}
