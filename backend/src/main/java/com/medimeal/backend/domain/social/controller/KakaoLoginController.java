package com.medimeal.backend.domain.social.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.social.service.EmailAlreadyExistsException;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.global.jwt.JwtUtil;

@Controller
public class KakaoLoginController {

	private static final String PROVIDER = "KAKAO";

	private final RestClient restClient = RestClient.create();
	private final SocialAccountService socialAccountService;
	private final JwtUtil jwtUtil;
	private final UserDao userDao;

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

	public KakaoLoginController(SocialAccountService socialAccountService, JwtUtil jwtUtil, UserDao userDao) {
		this.socialAccountService = socialAccountService;
		this.jwtUtil = jwtUtil;
		this.userDao = userDao;
	}

	@GetMapping("/oauth2/authorization/kakao")
	public String kakaoLogin(@RequestParam(defaultValue = "login") String flow) {
		String kakaoAuthorizeUri = "https://kauth.kakao.com/oauth/authorize"
			+ "?response_type=code"
			+ "&client_id=" + encode(clientId)
			+ "&redirect_uri=" + encode(redirectUri)
			+ "&state=" + encode("medimeal-" + flow)
			+ "&prompt=login"
			+ "&lang=ko";

		return "redirect:" + kakaoAuthorizeUri;
	}

	@Transactional
	@GetMapping("/login/oauth2/code/kakao")
	public String kakaoCallback(
		@RequestParam(required = false) String code,
		@RequestParam(required = false) String error,
		@RequestParam(defaultValue = "medimeal-login") String state
	) {
		if (error != null || code == null || code.isBlank()) {
			return redirectWithMessage("카카오 로그인 요청이 취소되었거나 실패했습니다.");
		}

		try {
			KakaoTokenResponse token = requestToken(code);
			KakaoUserResponse kakaoUser = requestUser(token.accessToken());
			String providerUserId = String.valueOf(kakaoUser.id());
			String email = kakaoUser.email();
			String nickname = kakaoUser.nickname();
			String profileImageUrl = kakaoUser.profileImageUrl();
			SocialUserProfile profile = new SocialUserProfile(providerUserId, email, nickname, profileImageUrl);
			boolean signupFlow = state.contains("signup");
			boolean alreadyJoined = socialAccountService.socialAccountExists(PROVIDER, providerUserId);

			if (signupFlow && alreadyJoined) {
				return redirectWithMessage("이미 가입된 카카오 계정입니다. 로그인 탭에서 로그인해주세요.");
			}

			if (!signupFlow && !alreadyJoined) {
				return redirectWithMessage("가입되지 않은 카카오 계정입니다. 회원가입을 먼저 진행해주세요.");
			}

			long userId = socialAccountService.findOrCreateUser(PROVIDER, profile);

			socialAccountService.upsertSocialAccount(PROVIDER, userId, profile);

			if (signupFlow) {
				return redirectWithSignupComplete("카카오");
			}

			return redirectWithLogin(nickname, email, userId);
		} catch (EmailAlreadyExistsException exception) {
			return redirectWithMessage("이미 사이트 계정으로 가입된 이메일입니다. 사이트 로그인을 이용해주세요.");
		} catch (RestClientException exception) {
			exception.printStackTrace();
			return redirectWithMessage("카카오 서버와 통신하는 중 문제가 발생했습니다. REST API 키와 리다이렉트 URI를 확인해주세요.");
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			return redirectWithMessage("DB 저장 중 문제가 발생했습니다. users와 social_accounts 테이블을 확인해주세요.");
		} catch (Exception exception) {
			exception.printStackTrace();
			return redirectWithMessage("카카오 로그인 처리 중 알 수 없는 문제가 발생했습니다.");
		}
	}

	private KakaoTokenResponse requestToken(String code) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("redirect_uri", redirectUri);
		form.add("code", code);

		if (clientSecret != null && !clientSecret.isBlank()) {
			form.add("client_secret", clientSecret);
		}

		return restClient.post()
			.uri("https://kauth.kakao.com/oauth/token")
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.body(KakaoTokenResponse.class);
	}

	private KakaoUserResponse requestUser(String accessToken) {
		return restClient.get()
			.uri("https://kapi.kakao.com/v2/user/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
			.retrieve()
			.body(KakaoUserResponse.class);
	}

	private String redirectWithMessage(String message) {
		return "redirect:" + frontendLoginUri + "?kakao=" + encode(message);
	}

	private String redirectWithSignupComplete(String providerName) {
		return "redirect:" + frontendLoginUri + "?signupComplete=" + encode(providerName);
	}

	private String redirectWithLogin(String name, String email, long userId) {
		String message = name + "님, 카카오 로그인이 완료되었습니다.";

		// JWT 발급: 사이트 로그인과 동일하게 access/refresh 발급 + refresh 는 DB에 저장
		String accessToken = jwtUtil.createAccessToken(userId, email, name);
		String refreshToken = jwtUtil.createRefreshToken(userId);
		userDao.updateRefreshTokenById(userId, refreshToken);

		String redirectUri = frontendHomeUri
			+ "?login=success"
			+ "&provider=KAKAO"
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

	public record KakaoTokenResponse(@JsonProperty("access_token") String accessToken) {
	}

	public record KakaoUserResponse(Long id, @JsonProperty("kakao_account") KakaoAccount kakaoAccount, KakaoProperties properties) {

		public String email() {
			return kakaoAccount != null ? kakaoAccount.email() : null;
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
			if (kakaoAccount != null && kakaoAccount.profile() != null && kakaoAccount.profile().profileImageUrl() != null) {
				return kakaoAccount.profile().profileImageUrl();
			}

			if (properties != null && properties.profileImageUrl() != null) {
				return properties.profileImageUrl();
			}

			return null;
		}
	}

	public record KakaoAccount(String email, KakaoProfile profile) {
	}

	public record KakaoProfile(String nickname, @JsonProperty("profile_image_url") String profileImageUrl) {
	}

	public record KakaoProperties(String nickname, @JsonProperty("profile_image") String profileImageUrl) {
	}
}
