package com.byebye0316.common.ai.tool.builtin;

/**
 * 内置工具提供者标记接口：实现类中用 {@code @Tool} 注解定义工具方法，
 * {@link BuiltinToolRegistry} 会自动扫描并按 @Tool name（须与 sys_tool.code 一致）注册。
 * <p>新增内置工具：实现本接口 + 在方法上标 @Tool 即可，参数 Schema 由方法签名自动生成。
 */
public interface BuiltinToolProvider {
}
