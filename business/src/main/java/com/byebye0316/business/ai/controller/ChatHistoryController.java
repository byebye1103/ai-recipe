package com.byebye0316.business.ai.controller;

import com.byebye0316.business.ai.dto.ChatHistoryDto;
import com.byebye0316.common.result.Result;
import com.byebye0316.common.utils.JwtUtil;
import com.byebye0316.business.ai.service.ChatHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "AI 对话历史", description = "聊天业务专用只读历史")
@RestController
@RequestMapping("/ai/history")
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;
    private final JwtUtil jwtUtil;

    @Operation(summary = "最近对话历史", description = "返回当前用户最近会话及其消息")
    @GetMapping("/last")
    public Result<ChatHistoryDto> last(
            HttpServletRequest request) {
        return Result.ok(chatHistoryService.latest(
                userId(request),
                64
        ));
    }

    @Operation(summary = "会话列表", description = "当前用户全部会话，按最后消息时间倒序")
    @GetMapping("/sessions")
    public Result<List<ChatHistoryDto.SessionVO>> sessions(
            HttpServletRequest request) {
        return Result.ok(chatHistoryService.sessions(
                userId(request),
                50
        ));
    }

    @Operation(summary = "指定会话历史", description = "按会话编码返回该会话的消息，用于切换历史会话")
    @GetMapping("/session")
    public Result<ChatHistoryDto> session(
            @RequestParam("sessionCode")
            String sessionCode,
            HttpServletRequest request) {
        return Result.ok(chatHistoryService.bySessionCode(
                userId(request),
                sessionCode,
                64
        ));
    }

    @Operation(summary = "删除会话", description = "删除指定会话及其全部消息，会话走逻辑删除")
    @DeleteMapping("/session")
    public Result<Boolean> deleteSession(
            @RequestParam("sessionCode")
            String sessionCode,
            HttpServletRequest request) {
        return Result.ok(chatHistoryService.deleteSession(
                userId(request),
                sessionCode
        ));
    }

    private String userId(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            return "0";
        }
        return jwtUtil.getUserIdFromToken(header.substring("Bearer ".length()));
    }
}
