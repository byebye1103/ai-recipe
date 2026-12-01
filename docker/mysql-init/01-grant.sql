-- MySQL 首次初始化时执行（仅空数据卷首次建库时运行）
-- Flyway 连接后会查 performance_schema.user_variables_by_thread 探测用户变量重置支持，
-- 业务用户默认无系统库权限，需单独授权，否则首次迁移报 1142 且 Druid 视为致命错误
GRANT SELECT ON performance_schema.user_variables_by_thread TO 'saas'@'%';
