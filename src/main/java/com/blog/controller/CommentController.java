package com.blog.controller;

import com.blog.dto.CommentDTO;
import com.blog.dto.CreateCommentRequest;
import com.blog.dto.ModerateCommentRequest;
import com.blog.entity.CommentEntity;
import com.blog.entity.PostEntity;
import com.blog.repository.CommentRepository;
import com.blog.repository.PostRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
@CrossOrigin(origins = "*")
public class CommentController {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;

    @Value("${blog.api-key}")
    private String validApiKey;

    public CommentController(CommentRepository commentRepository, PostRepository postRepository) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
    }

    @GetMapping("/post/{postId}")
    public ResponseEntity<Map<String, Object>> getComments(@PathVariable Long postId) {
        List<CommentEntity> comments = commentRepository
                .findByPostIdAndApprovedTrueOrderByCreatedAtDesc(postId);

        List<CommentDTO> commentDTOs = comments.stream()
                .map(CommentDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(Map.of("comments", commentDTOs));
    }

    @GetMapping("/pending")
    public ResponseEntity<?> getPendingComments(
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey) {
        
        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or missing API key"));
        }

        List<CommentEntity> comments = commentRepository.findByApprovedFalseOrderByCreatedAtDesc();

        List<CommentDTO> commentDTOs = comments.stream()
                .map(CommentDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(Map.of("comments", commentDTOs));
    }

    @PostMapping("/post/{postId}")
    public ResponseEntity<?> createComment(
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest request) {
        
        PostEntity post = postRepository.findById(postId).orElse(null);
        if (post == null) {
            return ResponseEntity.notFound().build();
        }

        CommentEntity entity = CommentEntity.builder()
                .post(post)
                .authorName(request.getAuthorName())
                .content(request.getContent())
                .approved(false)
                .build();

        CommentEntity saved = commentRepository.save(entity);

        return ResponseEntity.ok(CommentDTO.fromEntity(saved));
    }

    @PutMapping("/{id}/moderate")
    public ResponseEntity<?> moderateComment(
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey,
            @PathVariable Long id,
            @RequestBody ModerateCommentRequest request) {
        
        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or missing API key"));
        }

        CommentEntity entity = commentRepository.findById(id).orElse(null);
        if (entity == null) {
            return ResponseEntity.notFound().build();
        }

        entity.setApproved(request.isApprove());
        CommentEntity saved = commentRepository.save(entity);

        return ResponseEntity.ok(CommentDTO.fromEntity(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteComment(
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey,
            @PathVariable Long id) {
        
        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or missing API key"));
        }

        if (!commentRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        commentRepository.deleteById(id);

        return ResponseEntity.ok(Map.of("success", true));
    }

    private boolean isValidApiKey(String apiKey) {
        return apiKey != null && !apiKey.isBlank() && validApiKey.equals(apiKey);
    }
}
