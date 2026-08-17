package com.example.backend.session.dto;

import java.util.Map;
import java.util.Set;

public record SessionRouteResponse(
        Set<String> roles,
        String recommendedRoute,
        Map<String, String> roleRoutes
) {
}
