package com.academic.system.enrollment.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignClientConfig {

    private static final String HEADER_USER_EMAIL = "X-User-Email";
    private static final String HEADER_USER_ROLE = "X-User-Role";

    @Bean
    public RequestInterceptor authHeaderPropagationInterceptor() {
        return requestTemplate -> {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

            if (attributes != null) {
                HttpServletRequest currentRequest = attributes.getRequest();
                String email = currentRequest.getHeader(HEADER_USER_EMAIL);
                String role = currentRequest.getHeader(HEADER_USER_ROLE);

                if (email != null && !email.isBlank()) {
                    requestTemplate.header(HEADER_USER_EMAIL, email.trim());
                }

                if (role != null && !role.isBlank()) {
                    requestTemplate.header(HEADER_USER_ROLE, role.trim());
                }
            }
        };
    }
}
