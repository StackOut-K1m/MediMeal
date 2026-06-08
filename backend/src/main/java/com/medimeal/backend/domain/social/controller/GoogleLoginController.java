package com.medimeal.backend.domain.social.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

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
import com.medimeal.backend.domain.social.dto.SocialUserProfile;
import com.medimeal.backend.domain.social.service.EmailAlreadyExistsException;
import com.medimeal.backend.domain.social.service.SocialAccountService;
import com.medimeal.backend.domain.user.dao.UserDao;
import com.medimeal.backend.domain.user.dao.UserProfilesDao;
import com.medimeal.backend.global.jwt.JwtUtil;

@Controller
public class GoogleLoginController {

	private static final String PROVIDER = "GOOGLE";

	private final RestClient restClient = RestClient.create();
	private final SocialAccountService socialAccountService;
	private final UserProfilesDao userProfilesDao;
	private final JwtUtil jwtUtil;
	private final UserDao userDao;

	@Value("${google.client-id:}")
	private String clientId;
	@Value("${google.client-secret:}")
	private String clientSecret;
	@Value("${google.redirect-uri}")
	private String redirectUri;
	@Value("${frontend.login-uri}")
	private String frontendLoginUri;
	@Value("${frontend.home-uri}")
	private String frontendHomeUri;

	public GoogleLoginController(SocialAccountService socialAccountService, UserProfilesDao userProfilesDao,
			JwtUtil jwtUtil, UserDao userDao) {
		this.socialAccountService = socialAccountService;
		this.userProfilesDao = userProfilesDao;
		this.jwtUtil = jwtUtil;
		this.userDao = userDao;
	}

	@GetMapping("/oauth2/authorization/google")
	public String googleLogin(@RequestParam(defaultValue = "login") String flow) {
		if (clientId.isBlank() || clientSecret.isBlank()) {
			return redirectWithMessage("구글 Client ID와 Client Secret을 먼저 설정해주세요.");
		}

		String googleAuthorizeUri = "https://accounts.google.com/o/oauth2/v2/auth"
			+ "?response_type=code"
			+ "&client_id=" + encode(clientId)
			+ "&redirect_uri=" + encode(redirectUri)
			+ "&scope=" + encode("openid email profile")
			+ "&state=" + encode("medimeal-" + flow)
			+ "&prompt=select_account"
			+ "&hl=ko";

		return "redirect:" + googleAuthorizeUri;
	}

	@Transactional
	@GetMapping("/login/oauth2/code/google")
	public String googleCallback(
		@RequestParam(required = false) String code,
		@RequestParam(required = false) String error,
		@RequestParam(defaultValue = "medimeal-login") String state
	) {
		if (error != null || code == null || code.isBlank()) {
			return redirectWithMessage("구글 로그인 요청이 취소되었거나 실패했습니다.");
		}

		try {
			GoogleTokenResponse token = requestToken(code);
			GoogleUserResponse googleUser = requestUser(token.accessToken());
			String providerUserId = googleUser.sub();
			String email = googleUser.email();
			String nickname = googleUser.name() != null && !googleUser.name().isBlank() ? googleUser.name() : "구글 사용자";
			String profileImageUrl = googleUser.picture();
			SocialUserProfile profile = new SocialUserProfile(providerUserId, email, nickname, profileImageUrl);
			boolean signupFlow = state.contains("signup");
			boolean alreadyJoined = socialAccountService.socialAccountExists(PROVIDER, providerUserId);

			if (signupFlow && alreadyJoined) {
				return redirectWithMessage("이미 가입된 구글 계정입니다. 로그인 탭에서 로그인해주세요.");
			}

			if (!signupFlow && !alreadyJoined) {
				return redirectWithMessage("가입되지 않은 구글 계정입니다. 회원가입을 먼저 진행해주세요.");
			}

			long userId = socialAccountService.findOrCreateUser(PROVIDER, profile);
			socialAccountService.upsertSocialAccount(PROVIDER, userId, profile);

			if (signupFlow) {
				if (email != null && !email.isBlank()) {
					userProfilesDao.initContactEmail(userId, email);
				}
				return redirectWithSignupComplete("구글");
			}

			return redirectWithLogin(nickname, email, userId);
		} catch (EmailAlreadyExistsException exception) {
			return redirectWithMessage("이미 사이트 계정으로 가입된 이메일입니다. 사이트 로그인을 이용해주세요.");
		} catch (RestClientException exception) {
			exception.printStackTrace();
			return redirectWithMessage("구글 서버와 통신하는 중 문제가 발생했습니다. Client ID, Client Secret, Callback URL을 확인해주세요.");
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			return redirectWithMessage("DB 저장 중 문제가 발생했습니다. users와 social_accounts 테이블을 확인해주세요.");
		} catch (Exception exception) {
			exception.printStackTrace();
			return redirectWithMessage("구글 로그인 처리 중 알 수 없는 문제가 발생했습니다.");
		}
	}

	private GoogleTokenResponse requestToken(String code) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("redirect_uri", redirectUri);
		form.add("code", code);

		return restClient.post()
			.uri("https://oauth2.googleapis.com/token")
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.body(GoogleTokenResponse.class);
	}

	private GoogleUserResponse requestUser(String accessToken) {
		return restClient.get()
			.uri("https://www.googleapis.com/oauth2/v3/userinfo")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
			.retrieve()
			.body(GoogleUserResponse.class);
	}

	private String redirectWithMessage(String message) {
		return "redirect:" + frontendLoginUri + "?google=" + encode(message);
	}

	private String redirectWithSignupComplete(String providerName) {
		return "redirect:" + frontendLoginUri + "?signupComplete=" + encode(providerName);
	}

	private String redirectWithLogin(String name, String email, long userId) {
		String message = name + "님, 구글 로그인이 완료되었습니다.";

		// JWT 발급: 사이트 로그인과 동일하게 access/refresh 발급 + refresh 는 DB에 저장
		String accessToken = jwtUtil.createAccessToken(userId, email, name);
		String refreshToken = jwtUtil.createRefreshToken(userId);
		userDao.updateRefreshTokenById(userId, refreshToken);

		String redirectUri = frontendHomeUri
			+ "?login=success"
			+ "&provider=GOOGLE"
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

	public record GoogleTokenResponse(@JsonProperty("access_token") String accessToken) {
	}

	public record GoogleUserResponse(String sub, String email, String name, String picture) {
	}
}
