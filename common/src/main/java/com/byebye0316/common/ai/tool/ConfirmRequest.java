package com.byebye0316.common.ai.tool;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 工具二次确认（HITL）配置：{@code ai.confirm.tools} 列出需要人工批准的工具编码。
 * <p>命中列表的工具在模型决定调用后先中断，用户批准/拒绝后才真正执行；
 * 未列出的工具照常直接执行。列表为空时该功能关闭。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai.confirm")
public class ConfirmRequest {

    /** 需要二次确认的工具编码（对应 sys_tool.code / @Tool name） */
    private List<String> tools = new ArrayList<>();
}
