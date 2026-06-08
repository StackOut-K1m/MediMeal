package com.medimeal.backend.domain.social.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.social.service.EmailAlreadyExistsException;
import com.medimeal.backend.domain.social.service.NaverPendingSignupService;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.global.jwt.JwtUtil;

@Controller
public class NaverLoginController {

	private static final String PROVIDER = "NAVER";

	private final RestClient restClient = RestClient.create();
	private final SocialAccountService socialAccountService;
	private final NaverPendingSignupService pendingSignupService;
	private final UserProfilesDao userProfilesDao;
	private final JwtUtil jwtUtil;
	private final UserDao userDao;

	@Value("${naver.client-id:}")
	private String clientId;
	@Value("${naver.client-secret:}")
	private String clientSecret;
	@Value("${naver.redirect-uri}")
	private String redirectUri;
	@Value("${frontend.login-uri}")
	private String frontendLoginUri;
	@Value("${frontend.home-uri}")
	private String frontendHomeUri;

	public NaverLoginController(SocialAccountService socialAccountService,
			NaverPendingSignupService pendingSignupService, UserProfilesDao userProfilesDao,
			JwtUtil jwtUtil, UserDao userDao) {
		this.socialAccountService = socialAccountService;
		this.pendingSignupService = pendingSignupService;
		this.userProfilesDao = userProfilesDao;
		this.jwtUtil = jwtUtil;
		this.userDao = userDao;
	}

	@GetMapping("/oauth2/authorization/naver")
	public String naverLogin(@RequestParam(defaultValue = "login") String flow) {
		if (clientId.isBlank() || clientSecret.isBlank()) {
			return redirectWithMessage("네이버 Client ID와 Client Secret을 먼저 설정해주세요.");
		}

		String naverAuthorizeUri = "https://nid.naver.com/oauth2.0/authorize"
			+ "?response_type=code"
			+ "&client_id=" + encode(clientId)
			+ "&redirect_uri=" + encode(redirectUri)
			+ "&state=" + encode("medimeal-" + flow)
			+ "&auth_type=reauthenticate"
			+ "&locale=ko_KR"
			+ "&lang=ko";

		return "redirect:" + naverAuthorizeUri;
	}

	@Transactional
	@GetMapping("/login/oauth2/code/naver")
	public String naverCallback(
		@RequestParam(required = false) String code,
		@RequestParam(required = false) String error,
		@RequestParam(defaultValue = "medimeal-login") String state
	) {
		if (error != null || code == null || code.isBlank()) {
			return redirectWithMessage("네이버 로그인 요청이 취소되었거나 실패했습니다.");
		}

		try {
			NaverTokenResponse token = requestToken(code, state);
			NaverUserResponse naverUser = requestUser(token.accessToken());
			NaverProfile profile = naverUser.response();
			String providerUserId = profile.id();
			String email = profile.email();
			String nickname = profile.nickname();
			String profileImageUrl = profile.profileImage();
			SocialUserProfile socialProfile = new SocialUserProfile(providerUserId, email, nickname, profileImageUrl);
			boolean signupFlow = state.contains("signup");
			boolean alreadyJoined = socialAccountService.socialAccountExists(PROVIDER, providerUserId);

			if (signupFlow && alreadyJoined) {
				return redirectWithMessage("이미 가입된 네이버 계정입니다. 로그인 탭에서 로그인해주세요.");
			}

			if (!signupFlow && !alreadyJoined) {
				return redirectWithMessage("가입되지 않은 네이버 계정입니다. 회원가입을 먼저 진행해주세요.");
			}

			long userId = socialAccountService.findOrCreateUser(PROVIDER, socialProfile);
			socialAccountService.upsertSocialAccount(PROVIDER, userId, socialProfile);

			if (signupFlow) {
				if (email != null && !email.isBlank()) {
					userProfilesDao.initContactEmail(userId, email);
				}
				return redirectWithSignupComplete();
			}

			return redirectWithLogin(nickname, email, userId);
		} catch (EmailAlreadyExistsException exception) {
			return redirectWithMessage("이미 사이트 계정으로 가입된 이메일입니다. 사이트 로그인을 이용해주세요.");
		} catch (RestClientException exception) {
			exception.printStackTrace();
			return redirectWithMessage("네이버 서버와 통신하는 중 문제가 발생했습니다. Client ID, Client Secret, Callback URL을 확인해주세요.");
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			return redirectWithMessage("DB 저장 중 문제가 발생했습니다. users와 social_accounts 테이블을 확인해주세요.");
		} catch (Exception exception) {
			exception.printStackTrace();
			return redirectWithMessage("네이버 로그인 처리 중 알 수 없는 문제가 발생했습니다.");
		}
	}

	@ResponseBody
	@Transactional
	@PostMapping("/api/auth/naver/signup/confirm")
	public Map<String, String> confirmSignup(@RequestParam String token) {
		SocialUserProfile pendingSignup = pendingSignupService.remove(token);

		if (pendingSignup == null) {
			return Map.of("message", "네이버 회원가입 인증 정보가 만료되었습니다. 다시 진행해주세요.");
		}

		if (socialAccountService.socialAccountExists(PROVIDER, pendingSignup.getProviderUserId())) {
			return Map.of("message", "이미 가입된 네이버 계정입니다. 로그인 탭에서 로그인해주세요.");
		}

		long userId = socialAccountService.findOrCreateUser(PROVIDER, pendingSignup);
		socialAccountService.upsertSocialAccount(PROVIDER, userId, pendingSignup);

		if (pendingSignup.getEmail() != null && !pendingSignup.getEmail().isBlank()) {
			userProfilesDao.initContactEmail(userId, pendingSignup.getEmail());
		}

		return Map.of("message", "네이버로 회원가입이 성공적으로 이루어졌습니다.");
	}

	private NaverTokenResponse requestToken(String code, String state) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("redirect_uri", redirectUri);
		form.add("code", code);
		form.add("state", state);

		return restClient.post()
			.uri("https://nid.naver.com/oauth2.0/token")
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.body(NaverTokenResponse.class);
	}

	private NaverUserResponse requestUser(String accessToken) {
		return restClient.get()
			.uri("https://openapi.naver.com/v1/nid/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
			.retrieve()
			.body(NaverUserResponse.class);
	}

	private String redirectWithMessage(String message) {
		return "redirect:" + frontendLoginUri + "?naver=" + encode(message);
	}

	private String redirectWithSignupComplete() {
		return "redirect:" + frontendLoginUri + "?signupComplete=" + encode("네이버");
	}

	private String redirectWithLogin(String name, String email, long userId) {
		String message = name + "님, 네이버 로그인이 완료되었습니다.";

		// JWT 발급: 사이트 로그인과 동일하게 access/refresh 발급 + refresh 는 DB에 저장
		String accessToken = jwtUtil.createAccessToken(userId, email, name);
		String refreshToken = jwtUtil.createRefreshToken(userId);
		userDao.updateRefreshTokenById(userId, refreshToken);

		String redirectUri = frontendHomeUri
			+ "?login=success"
			+ "&provider=NAVER"
			+ "&name=" + encode(name)
			+ "&userId=" + userId
			+ "&accessToken=" + encode(accessToken)
			+ "&refreshToken=" + encode(refreshToken)
			+ "&message=" + encode(message);

		if (email != null && !email.isBlank()) {
			redirectUri += "&email=" + encode(email);
		}

		return "redirect:" + redirectUri;
	}

	private String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	public record NaverTokenResponse(@JsonProperty("access_token") String accessToken) {
	}

	public record NaverUserResponse(NaverProfile response) {
	}

	public record NaverProfile(String id, String email, String nickname, @JsonProperty("profile_image") String profileImage) {
	}

}
