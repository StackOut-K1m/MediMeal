package com.medimeal.backend.domain.social.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SocialAccountDao {

	Long findUserId(@Param("provider") String provider, @Param("providerUserId") String providerUserId);

	boolean exists(@Param("provider") String provider, @Param("providerUserId") String providerUserId);

	void updateEmail(@Param("provider") String provider, @Param("providerUserId") String providerUserId,
			@Param("email") String email);

	void insert(@Param("userId") long userId, @Param("provider") String provider,
			@Param("providerUserId") String providerUserId, @Param("email") String email);

	List<String> findProvidersByUserId(@Param("userId") Long userId);
}
