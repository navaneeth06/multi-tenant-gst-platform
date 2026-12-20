package com.navaneeth.multitenantgstplatform.feature.authorization;

import com.navaneeth.multitenantgstplatform.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoutePermissionTest extends IntegrationTest {

    private static final List<String> OPEN_CONTROLLERS = List.of("AuthController", "StateController");
    private static final List<String> SHARED_LISTS =
            List.of("GSTRateController", "HsnCodeController", "UnitController");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @Test
    void everyRouteHasAPermissionCheck() {
        List<String> unprotected = new ArrayList<>();

        for (HandlerMethod route : routes.getHandlerMethods().values()) {
            if (isOurs(route) && !isProtected(route) && !isMeantToBeOpen(route)) {
                unprotected.add(route.toString());
            }
        }

        assertThat(unprotected).isEmpty();
    }

    private boolean isOurs(HandlerMethod route) {
        return route.getBeanType().getName().startsWith("com.navaneeth.multitenantgstplatform");
    }

    private boolean isProtected(HandlerMethod route) {
        return route.hasMethodAnnotation(PreAuthorize.class)
                || route.getBeanType().isAnnotationPresent(PreAuthorize.class);
    }

    private boolean isMeantToBeOpen(HandlerMethod route) {
        String controller = route.getBeanType().getSimpleName();
        boolean isRead = route.getMethod().getName().startsWith("get");

        return OPEN_CONTROLLERS.contains(controller) || (SHARED_LISTS.contains(controller) && isRead);
    }
}
