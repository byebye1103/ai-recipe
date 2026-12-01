package com.byebye0316.common.utils;

import com.byebye0316.common.enums.ResultCode;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 直接向 Servlet 响应写入统一 Result JSON（供 Security 过滤器/入口点使用）。
 */
public class ResultWriter {

    private ResultWriter() {
    }

    public static void write(HttpServletResponse response, ResultCode resultCode) throws IOException {
        response.setStatus(resultCode.getHttpStatus().value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter()
                .write("{\"code\":" + resultCode.getCode()
                       + ",\"message\":\"" + resultCode.getMessage()
                       + "\",\"data\":null}");
    }
}
