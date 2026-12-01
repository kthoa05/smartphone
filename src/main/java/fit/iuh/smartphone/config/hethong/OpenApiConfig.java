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
 * Tai lieu API (springdoc-openapi). Swagger UI: /swagger-ui.html
 * <ul>
 *   <li>Nhom "1-api-json": cac endpoint tra JSON (chat tro ly AI, tracking, AJAX admin).</li>
 *   <li>Nhom "2-web-mvc": toan bo endpoint trang Thymeleaf (form POST -> redirect, GET -> HTML).</li>
 * </ul>
 * Xac thuc bang JWT trong cookie HttpOnly ACCESS_TOKEN (lay sau khi POST /login).
 * Moi request POST/PUT/DELETE can them CSRF token (_csrf) do Spring Security bat CSRF.
 */
@Configuration
public class OpenApiConfig {

    private static final String JWT_COOKIE = "jwtCookie";
    private static final String CONTROLLER_PACKAGE = "fit.iuh.smartphone.controller";

    /**
     * Mac dinh springdoc chi quet @RestController / @ResponseBody. Du an chu yeu la @Controller tra view Thymeleaf,
     * nen dang ky them moi @Controller trong package controller de nhom "2-web-mvc" liet ke du endpoint.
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
