package com.blog.dto;

import com.blog.entity.CommentEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentDTO {
    private Long id;
    private Long postId;
    private String authorName;
    private String content;
    private Long createdAt;
    private boolean approved;

    public static CommentDTO fromEntity(CommentEntity entity) {
        return CommentDTO.builder()
                .id(entity.getId())
                .postId(entity.getPost().getId())
                .authorName(entity.getAuthorName())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt().toEpochMilli())
                .approved(entity.isApproved())
                .build();
    }
}
