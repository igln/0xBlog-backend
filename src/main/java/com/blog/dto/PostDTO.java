package com.blog.dto;

import com.blog.entity.PostEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostDTO {
    private Long id;
    private String content;
    private Long createdAt;
    private boolean published;
    private int commentCount;

    public static PostDTO fromEntity(PostEntity entity) {
        return PostDTO.builder()
                .id(entity.getId())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt().toEpochMilli())
                .published(entity.isPublished())
                .commentCount(entity.getCommentCount())
                .build();
    }
}
