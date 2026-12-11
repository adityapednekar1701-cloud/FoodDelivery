package com.FoodDelivery.api_gateway.Filter;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

	private static final Pattern SAFE_PATH = Pattern.compile("^/[A-Za-z0-9_/-]*$");
	private static final String RAZORPAY_WEBHOOK = "/api/payments/razorpay/webhook";
	private static final List<String> PUBLIC_PATHS = List.of("/auth/", "/actuator/health");
	private final SecretKey key;

	public JwtAuthFilter(@Value("${app.security.jwt.secret-key}") String secret) {
		this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		// 0. reject path parameter tricks (;), encoded characters (%), dots,
		// double/trailing slashes
		String rawPath = exchange.getRequest().getURI().getRawPath();
		if (rawPath == null || !SAFE_PATH.matcher(rawPath).matches() || rawPath.contains("//")
				|| (rawPath.length() > 1 && rawPath.endsWith("/"))) {
			return error(exchange, HttpStatus.BAD_REQUEST, "Invalid request path");
		}

		// 1. never trust identity headers coming from outside
		ServerHttpRequest.Builder builder = exchange.getRequest().mutate().headers(h -> {
			h.remove("X-User-Id");
			h.remove("X-User-Role");
		});

		String path = exchange.getRequest().getURI().getPath();
		HttpMethod method = exchange.getRequest().getMethod();

		if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)
				|| (RAZORPAY_WEBHOOK.equals(path) && HttpMethod.POST.equals(method))) {
			return chain.filter(exchange.mutate().request(builder.build()).build());
		}

		// 2. internal-only endpoints are never reachable from outside
		if (internalOnly(path, method)) {
			return error(exchange, HttpStatus.NOT_FOUND, "Not found");
		}

		// 3. require a Bearer token
		String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
		if (auth == null || !auth.startsWith("Bearer ")) {
			return error(exchange, HttpStatus.UNAUTHORIZED, "Missing or malformed Authorization header");
		}

		try {
			Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(auth.substring(7)).getPayload();
			Number userId = claims.get("userId", Number.class);
			String role = claims.get("role", String.class);
			if (userId == null || role == null) {
				return error(exchange, HttpStatus.UNAUTHORIZED, "Token is missing required claims");
			}

			// 4. role rules
			if (adminOnly(path, method) && !"ADMIN".equals(role)) {
				return error(exchange, HttpStatus.FORBIDDEN, "Admin access required");
			}

			// 5. pass identity downstream
			builder.header("X-User-Id", String.valueOf(userId.longValue())).header("X-User-Role", role);
			return chain.filter(exchange.mutate().request(builder.build()).build());
		} catch (JwtException | IllegalArgumentException e) {
			return error(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
		}
	}

	// called only by other services (order -> restaurant, order -> payment)
	private boolean internalOnly(String path, HttpMethod method) {
		return path.equals("/api/menu-items/validate")
				|| (path.startsWith("/api/payments") && !HttpMethod.GET.equals(method));
	}

	private boolean adminOnly(String path, HttpMethod method) {
		boolean write = !HttpMethod.GET.equals(method);
		return (write && (path.startsWith("/api/restaurants") || path.startsWith("/api/menu-items")))
				|| path.matches("/api/orders/[^/]+/status");
	}

	private Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
		exchange.getResponse().setStatusCode(status);
		exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
		String body = "{\"status\":" + status.value() + ",\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\""
				+ message + "\"}";
		DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
		return exchange.getResponse().writeWith(Mono.just(buffer));
	}

	@Override
	public int getOrder() {
		return -1;
	}
}
