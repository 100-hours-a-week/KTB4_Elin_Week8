package community.api.service;

import community.api.dto.PostRequestDto;
import community.api.entity.Post;
import community.api.entity.User;
import community.api.exception.ForbiddenException;
import community.api.repository.PostRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @InjectMocks
    private PostService postService;

    @Mock
    private PostRepository postRepository;

    @Test
    @DisplayName("다른 사용자의 게시글을 수정하면 예외가 발생한다")
    void updatePost_OtherUser_ThrowForbiddenException() {
        PostRequestDto request = postRequest(
                "제목 수정",
                "내용 수정",
                "edit_image.png"
        );
        User owner = user(1L);

        Post post = new Post(
                owner,
                "제목",
                "내용",
                "image.png"
        );
        when(postRepository.findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(post));

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> postService.updatePost(2L, 1L, request)
        );
        assertEquals("forbidden_error", exception.getCode());
        assertEquals("제목", post.getTitle());
        assertEquals("내용", post.getContent());
        assertEquals("image.png", post.getContentImage());
    }

    private PostRequestDto postRequest(
            String title,String content, String contentImage) {
        PostRequestDto request = new PostRequestDto();

        ReflectionTestUtils.setField(request,"title", title);
        ReflectionTestUtils.setField(request, "content", content);
        ReflectionTestUtils.setField(request, "contentImage", contentImage);
        return request;
    }

    private User user(Long id) {
        User user = new User(
                "elin@example.com",
                "encodedPassword",
                "엘린",
                "profile1.png"
        );

        ReflectionTestUtils.setField(user, "id", id);

        return user;
    }
}
