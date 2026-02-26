package com.blog.grpc;

import com.blog.entity.CommentEntity;
import com.blog.entity.PostEntity;
import com.blog.repository.CommentRepository;
import com.blog.repository.PostRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
public class CommentGrpcService extends CommentServiceGrpc.CommentServiceImplBase {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;

    public CommentGrpcService(CommentRepository commentRepository, PostRepository postRepository) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
    }

    @Override
    public void getComments(GetCommentsRequest request, StreamObserver<GetCommentsResponse> responseObserver) {
        List<CommentEntity> comments = commentRepository
                .findByPostIdAndApprovedTrueOrderByCreatedAtDesc(request.getPostId());

        GetCommentsResponse.Builder responseBuilder = GetCommentsResponse.newBuilder();
        comments.forEach(entity -> responseBuilder.addComments(toProto(entity)));

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void createComment(CreateCommentRequest request, StreamObserver<Comment> responseObserver) {
        if (request.getAuthorName().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Author name cannot be empty")
                    .asRuntimeException());
            return;
        }

        if (request.getContent().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Content cannot be empty")
                    .asRuntimeException());
            return;
        }

        PostEntity post = postRepository.findById(request.getPostId()).orElse(null);
        if (post == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Post not found with id: " + request.getPostId())
                    .asRuntimeException());
            return;
        }

        CommentEntity entity = CommentEntity.builder()
                .post(post)
                .authorName(request.getAuthorName())
                .content(request.getContent())
                .approved(false)
                .build();

        CommentEntity saved = commentRepository.save(entity);

        responseObserver.onNext(toProto(saved));
        responseObserver.onCompleted();
    }

    @Override
    public void moderateComment(ModerateCommentRequest request, StreamObserver<Comment> responseObserver) {
        CommentEntity entity = commentRepository.findById(request.getId()).orElse(null);

        if (entity == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Comment not found with id: " + request.getId())
                    .asRuntimeException());
            return;
        }

        entity.setApproved(request.getApprove());
        CommentEntity saved = commentRepository.save(entity);

        responseObserver.onNext(toProto(saved));
        responseObserver.onCompleted();
    }

    @Override
    public void deleteComment(DeleteCommentRequest request, StreamObserver<Empty> responseObserver) {
        if (!commentRepository.existsById(request.getId())) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Comment not found with id: " + request.getId())
                    .asRuntimeException());
            return;
        }

        commentRepository.deleteById(request.getId());

        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }

    private Comment toProto(CommentEntity entity) {
        return Comment.newBuilder()
                .setId(entity.getId())
                .setPostId(entity.getPost().getId())
                .setAuthorName(entity.getAuthorName())
                .setContent(entity.getContent())
                .setCreatedAt(entity.getCreatedAt().toEpochMilli())
                .setApproved(entity.isApproved())
                .build();
    }
}
