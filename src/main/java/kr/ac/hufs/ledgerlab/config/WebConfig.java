package kr.ac.hufs.ledgerlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC 설정. 로그인 인터셉터 등록.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * 첫 화면, 로그인, 가입, 정적 파일을 제외한 모든 경로에 로그인 검사 적용.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("./**")
                .excludePathPatterns("/", "/login", "/signup", "/error", "/css/**", "/js/**", "/favicon.ico");
    }
}
