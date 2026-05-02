package com.hotel.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends AbstractGatewayFilterFactory<JwtAuthenticationFilter.Config>
{
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ROLE_REQ_HDR  = "role";
    private static final String USER_NAME_HDR = "X-User-Name";
    private static final String USER_ROLE_HDR = "X-User-Role";

    @Value("${jwt.secret}")
    private String jwtSecret;

    public JwtAuthenticationFilter()
    {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config)
    {
        return (exchange, chain) ->
        {
            ServerHttpRequest request = exchange.getRequest();

            // Skip authentication for public endpoints
            String path = request.getURI().getPath();
            if (isPublicEndpoint(path))
            {
                return chain.filter(exchange);
            }

            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX))
            {
                return onError(exchange, "Missing or invalid authorization header", HttpStatus.UNAUTHORIZED);
            }

            try
            {
                String token = authHeader.substring(7);
                SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
                
                Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();

                String username = claims.getSubject();
                String role = claims.get(ROLE_REQ_HDR, String.class);

                // добавляем user-info в изменённый (mutated) реквест
                ServerHttpRequest mutatedRequest = request.mutate().header(USER_NAME_HDR, username)
                                                                   .header(USER_ROLE_HDR, role)
                                                          .build();

                return chain.filter(exchange.mutate().request(mutatedRequest).build());
            }
            catch (Exception e)
            {
                return onError(exchange, "Invalid JWT token", HttpStatus.UNAUTHORIZED);
            }
        };
    }

    private boolean isPublicEndpoint(String path)
    {
        List<String> publicEndpoints = List.of("/api/bookings/user/register", "/api/bookings/user/auth");
        return publicEndpoints.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status)
    {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");

        String body = String.format("{\"error\":\"%s\"}", message);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes())));
    }

    public static class Config
    {
    }
}
