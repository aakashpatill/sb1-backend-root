package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WebMvcIdentityConfig implements WebMvcConfigurer {

    static {
        // @CurrentUser parameters come from the access token, not from the request: keep them out of the spec
        SpringDocUtils.getConfig()
                .addAnnotationsToIgnore(CurrentUser.class)
                .addRequestWrapperToIgnore(AuthenticatedUser.class);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserArgumentResolver());
    }
}
