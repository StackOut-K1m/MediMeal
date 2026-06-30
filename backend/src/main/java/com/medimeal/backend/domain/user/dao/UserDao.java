package com.medimeal.backend.domain.user.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.user.dto.UserInsert;
import com.medimeal.backend.domain.user.dto.UserProfileResponse;

@Mapper
public interface UserDao {

	boolean existsByEmail(@Param("email") String email);

	void insertLocalUser(UserInsert user);

	String findNameByEmail(@Param("email") String email);

	String findPasswordByEmail(@Param("email") String email);

	String findPasswordById(@Param("id") Long id);

	Long findIdByEmail(@Param("email") String email);

	String findEmailById(@Param("id") Long id);

	String findNameById(@Param("id") Long id);

	String findProfileImageUrlById(@Param("id") Long id);

	void deleteById(@Param("id") Long id);

	String findRoleByEmail(@Param("email") String email);

	String findRoleById(@Param("id") Long id);

	void updateSocialUser(@Param("userId") long userId, @Param("email") String email, @Param("name") String name,
			@Param("profileImageUrl") String profileImageUrl);

	void updateNameById(@Param("id") Long id, @Param("name") String name);

	int updateProfileImageById(@Param("id") Long id, @Param("profileImageUrl") String profileImageUrl);

	UserProfileResponse findProfileById(@Param("id") Long id);

	void insertSocialUser(UserInsert user);

	boolean existsByEmailAndNameLocal(@Param("name") String name, @Param("email") String email);

	void updatePasswordByEmail(@Param("email") String email, @Param("password") String password);
}
