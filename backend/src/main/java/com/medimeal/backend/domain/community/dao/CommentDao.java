package com.medimeal.backend.domain.community.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.medimeal.backend.domain.community.dto.CommentInsert;
import com.medimeal.backend.domain.community.dto.CommentResponse;

@Mapper
public interface CommentDao {

	void insertComment(CommentInsert comment);

	CommentResponse findCommentById(@Param("commentId") Long commentId);

	List<CommentResponse> findCommentsByPostId(@Param("postId") Long postId);

	Long findCommentAuthorId(@Param("commentId") Long commentId);

	int deleteComment(@Param("commentId") Long commentId);
}
