package com.djz.mealody.config;

import com.djz.mealody.auth.AdminAuthInterceptor;
import com.djz.mealody.auth.MpAuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AdminAuthInterceptor adminAuthInterceptor;
    private final MpAuthInterceptor mpAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 后台：除登录外都要后台 Session（09 §5.2）
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**")
                .excludePathPatterns("/api/admin/login");

        // 小程序：除微信登录外都要小程序 token（09 §5.1）
        registry.addInterceptor(mpAuthInterceptor)
                .addPathPatterns("/api/mp/**")
                .excludePathPatterns("/api/mp/auth/wechat");
    }
}
