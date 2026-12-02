package fit.iuh.smartphone.config.hethong;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Controller;

import java.util.ArrayList;

/**
 * Tài liệu API (springdoc-openapi). Swagger UI: /swagger-ui.html
 * <ul>
 *   <li>Nhóm "1-api-json": các endpoint trả JSON (chat trợ lý AI, tracking, AJAX admin).</li>
 *   <li>Nhóm "2-web-mvc": toàn bộ endpoint trang Thymeleaf (form POST -> redirect, GET -> HTML).</li>
 * </ul>
 * Xác thực bằng JWT trong cookie HttpOnly ACCESS_TOKEN (lấy sau khi POST /login).
 * Mọi request POST/PUT/DELETE cần thêm CSRF token (_csrf) do Spring Security bật CSRF.
 */
@Configuration
public class OpenApiConfig {

    private static final String JWT_COOKIE = "jwtCookie";
    private static final String CONTROLLER_PACKAGE = "fit.iuh.smartphone.controller";

    /**
     * Mặc định springdoc chỉ quét @RestController / @ResponseBody. Dự án chủ yếu là @Controller trả view Thymeleaf,
     * nên đăng ký thêm mọi @Controller trong package controller để nhóm "2-web-mvc" liệt kê đủ endpoint.
     */
    public OpenApiConfig() throws ClassNotFoundException {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
        var controllers = new ArrayList<Class<?>>();
        for (var bd : scanner.findCandidateComponents(CONTROLLER_PACKAGE)) {
            controllers.add(Class.forName(bd.getBeanClassName()));
        }
        SpringDocUtils.getConfig().addRestControllers(controllers.toArray(new Class<?>[0]));
    }

    @Bean
    public OpenAPI smartphoneOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AT Mobile - Website bán điện thoại")
                        .version("1.0")
                        .description("""
                                Spring Boot MVC + Thymeleaf. Actor: Guest, Customer, Admin.
                                Đăng nhập: POST /login (khách) hoặc POST /admin/login (quản trị) → server trả cookie ACCESS_TOKEN (JWT, HttpOnly).
                                Mọi request ghi (POST) cần CSRF token `_csrf` lấy từ form trên trang."""))
                .components(new Components().addSecuritySchemes(JWT_COOKIE, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("ACCESS_TOKEN")
                        .description("JWT nhận được sau khi đăng nhập")))
                .addSecurityItem(new SecurityRequirement().addList(JWT_COOKIE));
    }

    @Bean
    public GroupedOpenApi apiJson() {
        return GroupedOpenApi.builder()
                .group("1-api-json")
                .displayName("API JSON (chat, tracking, AJAX)")
                .pathsToMatch("/chat/**", "/tracking/**", "/admin/san-pham/*/noi-dung/ajax")
                .build();
    }

    @Bean
    public GroupedOpenApi webMvc() {
        return GroupedOpenApi.builder()
                .group("2-web-mvc")
                .displayName("Trang web MVC (Thymeleaf)")
                .pathsToMatch("/**")
                .build();
    }
}
