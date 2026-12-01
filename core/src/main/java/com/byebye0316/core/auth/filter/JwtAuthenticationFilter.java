package com.byebye0316.core.auth.filter;

import com.byebye0316.common.context.TenantContextHolder;
import com.byebye0316.core.user.entity.AppUser;
import com.byebye0316.core.user.service.AppUserService;
import com.byebye0316.core.role.service.SysRoleService;
import com.byebye0316.core.tenant.service.SysTenantService;
import com.byebye0316.common.utils.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final AppUserService appUserService;
    private final SysTenantService sysTenantService;
    private final SysRoleService sysRoleService;

    public JwtAuthenticationFilter(
            JwtUtil jwtUtil,
            AppUserService appUserService,
            SysTenantService sysTenantService,
            SysRoleService sysRoleService) {
        this.jwtUtil = jwtUtil;
        this.appUserService = appUserService;
        this.sysTenantService = sysTenantService;
        this.sysRoleService = sysRoleService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws
            ServletException,
            IOException {

        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(
                    request,
                    response
                                );
            return;
        }

        String token = header.substring(BEARER_PREFIX.length());
        try {
            String userId = jwtUtil.getUserIdFromToken(token);
            AppUser user = appUserService.lambdaQuery()
                                         .eq(
                                                 AppUser::getId,
                                                 userId
                                            )
                                         .one();
            if (user == null || !Integer.valueOf(1)
                                        .equals(user.getStatus()) || Integer.valueOf(1)
                                                                            .equals(user.getIsDeleted())) {
                // 令牌对应的用户不存在/被禁用：按匿名继续，受保护接口由安全链返回 401
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }
            // 所属租户被停用：视同账号禁用
            if (StringUtils.hasText(user.getTenantId())
                    && !sysTenantService.isEnabled(user.getTenantId())) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }
            // 写入租户上下文：租户拦截器据此隔离数据；平台用户（无租户）保持为空=全量可见
            TenantContextHolder.set(user.getTenantId());
            // 角色编码转 ROLE_<code> authorities；权限标识原样放入 authorities，供接口校验
            List<SimpleGrantedAuthority> authorities = new java.util.ArrayList<>(sysRoleService
                    .roleCodesOfUser(user.getId())
                    .stream()
                    .map(code -> new SimpleGrantedAuthority("ROLE_" + code))
                    .toList());
            sysRoleService.permsOfUser(user.getId())
                          .forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    user,
                    null,
                    authorities
            );
            SecurityContextHolder.getContext()
                                 .setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException exception) {
            // 令牌无效/过期：按匿名继续，匿名可访问的接口（如图片上传/读取）不被误杀；
            // 受保护接口由安全链的入口点返回 401
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        try {
            filterChain.doFilter(
                    request,
                    response
                                );
        } finally {
            TenantContextHolder.clear();
        }
    }
}
