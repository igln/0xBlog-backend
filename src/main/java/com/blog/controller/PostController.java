package com.blog.controller;

import com.blog.dto.CreatePostRequest;
import com.blog.dto.PostDTO;
import com.blog.entity.PostEntity;
import com.blog.repository.PostRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
@CrossOrigin(origins = "*")
public class PostController {

    private final PostRepository postRepository;

    @Value("${blog.api-key}")
    private String validApiKey;

    public PostController(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getPosts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        
        Page<PostEntity> postsPage = postRepository.findByPublishedTrueOrderByCreatedAtDesc(
                PageRequest.of(Math.max(0, page - 1), limit, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        List<PostDTO> posts = postsPage.getContent().stream()
                .map(PostDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(Map.of(
                "posts", posts,
                "totalCount", postsPage.getTotalElements()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostDTO> getPost(@PathVariable Long id) {
        PostEntity entity = postRepository.findByIdWithComments(id);
        
        if (entity == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(PostDTO.fromEntity(entity));
    }

    @PostMapping
    public ResponseEntity<?> createPost(
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey,
            @Valid @RequestBody CreatePostRequest request) {
        
        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or missing API key"));
        }

        PostEntity entity = PostEntity.builder()
                .content(request.getContent())
                .published(true)
                .build();

        PostEntity saved = postRepository.save(entity);

        return ResponseEntity.ok(PostDTO.fromEntity(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePost(
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey,
            @PathVariable Long id) {
        
        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or missing API key"));
        }

        if (!postRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        postRepository.deleteById(id);

        return ResponseEntity.ok(Map.of("success", true));
    }

    private boolean isValidApiKey(String apiKey) {
        return apiKey != null && !apiKey.isBlank() && validApiKey.equals(apiKey);
    }
}
