package com.blog.grpc;

import com.blog.entity.PostEntity;
import com.blog.repository.PostRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@GrpcService
public class PostGrpcService extends PostServiceGrpc.PostServiceImplBase {

    private final PostRepository postRepository;

    public PostGrpcService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    public void getPosts(GetPostsRequest request, StreamObserver<GetPostsResponse> responseObserver) {
        int page = request.getPage() > 0 ? request.getPage() - 1 : 0;
        int limit = request.getLimit() > 0 ? request.getLimit() : 20;

        Page<PostEntity> postsPage = postRepository.findByPublishedTrueOrderByCreatedAtDesc(
                PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        GetPostsResponse.Builder responseBuilder = GetPostsResponse.newBuilder()
                .setTotalCount((int) postsPage.getTotalElements());

        postsPage.getContent().forEach(entity -> responseBuilder.addPosts(toProto(entity)));

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void getPost(GetPostRequest request, StreamObserver<Post> responseObserver) {
        PostEntity entity = postRepository.findByIdWithComments(request.getId());

        if (entity == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Post not found with id: " + request.getId())
                    .asRuntimeException());
            return;
        }

        responseObserver.onNext(toProto(entity));
        responseObserver.onCompleted();
    }

    @Override
    public void createPost(CreatePostRequest request, StreamObserver<Post> responseObserver) {
        if (request.getContent().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Content cannot be empty")
                    .asRuntimeException());
            return;
        }

        if (request.getContent().length() > 280) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Content exceeds 280 characters")
                    .asRuntimeException());
            return;
        }

        PostEntity entity = PostEntity.builder()
                .content(request.getContent())
                .published(true)
                .build();

        PostEntity saved = postRepository.save(entity);

        responseObserver.onNext(toProto(saved));
        responseObserver.onCompleted();
    }

    @Override
    public void deletePost(DeletePostRequest request, StreamObserver<Empty> responseObserver) {
        if (!postRepository.existsById(request.getId())) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Post not found with id: " + request.getId())
                    .asRuntimeException());
            return;
        }

        postRepository.deleteById(request.getId());

        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }

    private Post toProto(PostEntity entity) {
        return Post.newBuilder()
                .setId(entity.getId())
                .setContent(entity.getContent())
                .setCreatedAt(entity.getCreatedAt().toEpochMilli())
                .setPublished(entity.isPublished())
                .setCommentCount(entity.getCommentCount())
                .build();
    }
}
