package com.medimeal.backend.domain.community.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.community.dto.PostDetail;
import com.medimeal.backend.domain.community.dto.PostInsert;
import com.medimeal.backend.domain.community.dto.PostSummary;

@Mapper
public interface PostDao {

	void insertPost(PostInsert post);

	PostDetail findPostById(@Param("postId") Long postId);

	List<PostSummary> findPosts(@Param("category") String category, @Param("userId") Long userId,
			@Param("isAdmin") boolean isAdmin, @Param("offset") int offset, @Param("size") int size);

	long countPosts(@Param("category") String category, @Param("userId") Long userId,
			@Param("isAdmin") boolean isAdmin);

	void increaseViewCount(@Param("postId") Long postId);

	int updatePost(@Param("postId") Long postId, @Param("category") String category, @Param("title") String title,
			@Param("content") String content);

	int deletePost(@Param("postId") Long postId);
}
