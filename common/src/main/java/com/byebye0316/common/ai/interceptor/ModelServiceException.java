package com.byebye0316.common.ai.interceptor;

/**
 * 模型服务异常：code 用于 AG-UI RUN_ERROR 细分，message 为面向用户的友好文案，
 * 原始上游错误保留在 cause 中只进服务端日志。
 */
public class ModelServiceException extends RuntimeException {

    public static final String NETWORK = "MODEL_NETWORK_ERROR";
    public static final String RATE_LIMITED = "MODEL_RATE_LIMITED";
    public static final String CONFIG = "MODEL_CONFIG_ERROR";
    public static final String UNKNOWN = "MODEL_ERROR";

    private final String code;

    public ModelServiceException(String code, String friendlyMessage, Throwable cause) {
        super(friendlyMessage, cause);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
