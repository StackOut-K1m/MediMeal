package com.medimeal.backend.domain.auth.service;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

import com.medimeal.backend.domain.auth.dto.AuthenticatedUser;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class SessionAuthenticationService {

	public void establishSession(Long userId, String principal, String requestedRole, HttpServletRequest httpRequest) {
		String role = "ADMIN".equals(requestedRole) ? "ADMIN" : "USER";
		AuthenticatedUser authenticatedUser = new AuthenticatedUser(userId, principal, role);
		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(authenticatedUser, null,
				List.of(new SimpleGrantedAuthority("ROLE_" + role)));
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);

		HttpSession session = httpRequest.getSession(false);
		if (session == null) {
			session = httpRequest.getSession(true);
		} else {
			httpRequest.changeSessionId();
		}
		session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
	}
}
