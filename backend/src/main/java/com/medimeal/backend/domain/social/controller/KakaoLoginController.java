package com.medimeal.backend.domain.social.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.medimeal.backend.domain.auth.service.SessionAuthenticationService;
import com.medimeal.backend.domain.auth.service.UserAuthorizationService;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.social.service.EmailAlreadyExistsException;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.social.service.OAuthAuthorizationRequestService;
import com.medimeal.backend.domain.social.service.SocialPendingSignupService;
import com.medimeal.backend.domain.user.dao.UserDao;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;

@Controller
public class KakaoLoginController {

	private static final Logger log = LoggerFactory.getLogger(KakaoLoginController.class);
	private static final String PROVIDER = "KAKAO";

	private final RestClient restClient;
	private final SocialAccountService socialAccountService;
	private final SessionAuthenticationService sessionAuthenticationService;
	private final UserDao userDao;
	private final OAuthAuthorizationRequestService authorizationRequestService;
	private final SocialPendingSignupService pendingSignupService;
	private final UserAuthorizationService userAuthorizationService;

	@Value("${kakao.client-id}")
	private String clientId;
	@Value("${kakao.client-secret:}")
	private String clientSecret;
	@Value("${kakao.redirect-uri}")
	private String redirectUri;
	@Value("${frontend.login-uri}")
	private String frontendLoginUri;
	@Value("${frontend.home-uri}")
	private String frontendHomeUri;

	public KakaoLoginController(SocialAccountService socialAccountService,
			SessionAuthenticationService sessionAuthenticationService, UserDao userDao,
			OAuthAuthorizationRequestService authorizationRequestService,
			SocialPendingSignupService pendingSignupService, UserAuthorizationService userAuthorizationService,
			RestClient oauthRestClient) {
		this.socialAccountService = socialAccountService;
		this.sessionAuthenticationService = sessionAuthenticationService;
		this.userDao = userDao;
		this.authorizationRequestService = authorizationRequestService;
		this.pendingSignupService = pendingSignupService;
		this.userAuthorizationService = userAuthorizationService;
		this.restClient = oauthRestClient;
	}

	@GetMapping("/oauth2/authorization/kakao")
	public String kakaoLogin(@RequestParam(defaultValue = "login") String flow, Authentication authentication,
			HttpServletRequest request) {
		Long linkingUserId = "link".equals(flow) ? userAuthorizationService.requireCurrentUser(authentication) : null;
		OAuthAuthorizationRequestService.OAuthRequest oauth = authorizationRequestService.begin(PROVIDER, flow,
				linkingUserId, request);
		String kakaoAuthorizeUri = "https://kauth.kakao.com/oauth/authorize" + "?response_type=code" + "&client_id="
				+ encode(clientId) + "&redirect_uri=" + encode(redirectUri) + "&state=" + encode(oauth.state())
				+ "&code_challenge=" + encode(authorizationRequestService.codeChallenge(oauth.codeVerifier()))
				+ "&code_challenge_method=S256"
				+ "&prompt=login" + "&lang=ko";

		return "redirect:" + kakaoAuthorizeUri;
	}

	@Transactional
	@GetMapping("/login/oauth2/code/kakao")
	public String kakaoCallback(@RequestParam(required = false) String code,
			@RequestParam(required = false) String error, @RequestParam String state,
			HttpServletRequest httpRequest) {
		OAuthAuthorizationRequestService.OAuthRequest oauth = authorizationRequestService.consume(PROVIDER, state,
				httpRequest);
		if (error != null || code == null || code.isBlank()) {
			return redirectWithMessage("카카오 로그인 요청이 취소되었거나 실패했습니다.");
		}

		try {
			KakaoTokenResponse token = requestToken(code, oauth.codeVerifier());
			KakaoUserResponse kakaoUser = requestUser(token.accessToken());
			String providerUserId = String.valueOf(kakaoUser.id());
			String email = kakaoUser.email();
			if (email != null && !kakaoUser.emailVerified()) {
				return redirectWithMessage("카카오에서 인증된 이메일을 제공받지 못했습니다.");
			}
			String nickname = kakaoUser.nickname();
			String profileImageUrl = kakaoUser.profileImageUrl();
			SocialUserProfile profile = new SocialUserProfile(providerUserId, email, nickname, profileImageUrl);
			boolean signupFlow = "signup".equals(oauth.flow());
			boolean alreadyJoined = socialAccountService.socialAccountExists(PROVIDER, providerUserId);

			if (signupFlow && alreadyJoined) {
				return redirectWithMessage("이미 가입된 카카오 계정입니다. 로그인 탭에서 로그인해 주세요.");
			}

			if ("login".equals(oauth.flow()) && !alreadyJoined) {
				return redirectWithMessage("가입되지 않은 카카오 계정입니다. 회원가입을 먼저 진행해 주세요.");
			}

			if (signupFlow) {
				String signupToken = pendingSignupService.save(PROVIDER, profile);
				return redirectWithPendingSignup(signupToken, email == null || email.isBlank());
			}
			if ("link".equals(oauth.flow())) {
				socialAccountService.linkAccount(PROVIDER, oauth.linkingUserId(), profile);
				return redirectWithLinkResult();
			}

			long userId = socialAccountService.findOrCreateUser(PROVIDER, profile);
			socialAccountService.upsertSocialAccount(PROVIDER, userId, profile);

			String role = findRole(userId);
			sessionAuthenticationService.establishSession(userId, resolvePrincipal(email, userId), role, httpRequest);
			return redirectWithLogin();
		} catch (EmailAlreadyExistsException exception) {
			return redirectWithMessage("이미 사이트 계정으로 가입된 이메일입니다. 사이트 로그인을 이용해 주세요.");
		} catch (RestClientException exception) {
			log.warn("Kakao OAuth provider request failed.", exception);
			return redirectWithMessage("카카오 로그인 서버와 통신하는 중 문제가 발생했습니다. 잠시 후 다시 시도해 주세요.");
		} catch (DataAccessException exception) {
			log.error("Kakao OAuth account persistence failed.", exception);
			return redirectWithMessage("로그인 정보를 저장하는 중 문제가 발생했습니다. 잠시 후 다시 시도해 주세요.");
		} catch (Exception exception) {
			log.error("Unexpected Kakao OAuth callback failure.", exception);
			return redirectWithMessage("카카오 로그인 처리 중 문제가 발생했습니다. 잠시 후 다시 시도해 주세요.");
		}
	}

	private KakaoTokenResponse requestToken(String code, String codeVerifier) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("redirect_uri", redirectUri);
		form.add("code", code);
		form.add("code_verifier", codeVerifier);

		if (clientSecret != null && !clientSecret.isBlank()) {
			form.add("client_secret", clientSecret);
		}

		return restClient.post().uri("https://kauth.kakao.com/oauth/token")
				.contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve()
				.body(KakaoTokenResponse.class);
	}

	private KakaoUserResponse requestUser(String accessToken) {
		return restClient.get().uri("https://kapi.kakao.com/v2/user/me")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).retrieve().body(KakaoUserResponse.class);
	}

	private String redirectWithMessage(String message) {
		return "redirect:" + frontendLoginUri + "?kakao=" + encode(message);
	}

	private String redirectWithPendingSignup(String token, boolean contactEmailRequired) {
		return "redirect:" + frontendLoginUri + "?socialSignupToken=" + encode(token) + "&socialProvider=KAKAO"
				+ "&contactEmailRequired=" + contactEmailRequired;
	}

	private String redirectWithLogin() {
		return "redirect:" + frontendHomeUri + "?login=success";
	}

	private String redirectWithLinkResult() {
		return "redirect:" + frontendHomeUri + "profile/account?socialLink=success&provider=KAKAO";
	}

	private String findRole(long userId) {
		String role = userDao.findRoleById(userId);
		return role == null || role.isBlank() ? "USER" : role;
	}

	private String resolvePrincipal(String email, long userId) {
		return email != null && !email.isBlank() ? email : PROVIDER + ":" + userId;
	}

	private String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	public record KakaoTokenResponse(@JsonProperty("access_token") String accessToken) {
	}

	public record KakaoUserResponse(Long id, @JsonProperty("kakao_account") KakaoAccount kakaoAccount,
			KakaoProperties properties) {

		public String email() {
			return kakaoAccount != null ? kakaoAccount.email() : null;
		}

		public boolean emailVerified() {
			return kakaoAccount == null || (kakaoAccount.isEmailValid() != Boolean.FALSE
					&& kakaoAccount.isEmailVerified() != Boolean.FALSE);
		}

		public String nickname() {
			if (kakaoAccount != null && kakaoAccount.profile() != null && kakaoAccount.profile().nickname() != null) {
				return kakaoAccount.profile().nickname();
			}

			if (properties != null && properties.nickname() != null) {
				return properties.nickname();
			}

			return "카카오 사용자";
		}

		public String profileImageUrl() {
			if (kakaoAccount != null && kakaoAccount.profile() != null
					&& kakaoAccount.profile().profileImageUrl() != null) {
				return kakaoAccount.profile().profileImageUrl();
			}

			if (properties != null && properties.profileImageUrl() != null) {
				return properties.profileImageUrl();
			}

			return null;
		}
	}

	public record KakaoAccount(String email, KakaoProfile profile,
			@JsonProperty("is_email_valid") Boolean isEmailValid,
			@JsonProperty("is_email_verified") Boolean isEmailVerified) {
	}

	public record KakaoProfile(String nickname, @JsonProperty("profile_image_url") String profileImageUrl) {
	}

	public record KakaoProperties(String nickname, @JsonProperty("profile_image") String profileImageUrl) {
	}
}
