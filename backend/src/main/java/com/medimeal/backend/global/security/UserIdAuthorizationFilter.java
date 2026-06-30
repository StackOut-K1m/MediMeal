package com.medimeal.backend.global.security;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.medimeal.backend.domain.auth.dto.AuthenticatedUser;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class UserIdAuthorizationFilter extends OncePerRequestFilter {

	private static final Pattern USER_PATH = Pattern.compile("^/api/(?:users|diets)/(\\d+)(?:/|$)");
	private static final Pattern CALENDAR_PATH = Pattern.compile("^/api/(?:foods|medications)/(\\d+)/calendar$");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
			Long requestedUserId = pathUserId(request.getRequestURI());
			if (requestedUserId == null && request.getRequestURI().startsWith("/api/user/")) {
				requestedUserId = parseLong(request.getParameter("userId"));
			}
			if (requestedUserId != null && !requestedUserId.equals(user.userId())) {
				response.sendError(HttpStatus.FORBIDDEN.value(), "다른 사용자의 정보에는 접근할 수 없습니다.");
				return;
			}
		}
		chain.doFilter(request, response);
	}

	private Long pathUserId(String path) {
		Matcher userMatcher = USER_PATH.matcher(path);
		if (userMatcher.find()) return parseLong(userMatcher.group(1));
		Matcher calendarMatcher = CALENDAR_PATH.matcher(path);
		return calendarMatcher.find() ? parseLong(calendarMatcher.group(1)) : null;
	}

	private Long parseLong(String value) {
		try {
			return value == null ? null : Long.valueOf(value);
		} catch (NumberFormatException ignored) {
			return null;
		}
	}
}
