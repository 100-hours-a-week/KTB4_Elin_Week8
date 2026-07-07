package community.api.service;

import community.api.dto.UserRequestDto;
import community.api.dto.UserResponseDto;
import community.api.entity.User;
import community.api.exception.ConflictException;
import community.api.repository.RefreshTokenRepository;
import community.api.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserUpdateTest {

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    @DisplayName("회원정보 수정 성공 시 닉네임과 프로필 이미지를 수정한다")
    void update() {
        UserRequestDto.UpdateProfile request = mock(UserRequestDto.UpdateProfile.class);

        User user = new User(
                "elin@example.com",
                "encodedPassword",
                "엘린",
                "profile1.png"
        );

        when(request.getNickname()).thenReturn("엘린이");
        when(request.getProfileImage()).thenReturn("profile2.png");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponseDto.UpdateProfile result = userService.updateProfile(1L, request);

        assertEquals("엘린이", result.getNickname());
        assertEquals("profile2.png", result.getProfileImage());
    }
    @Test
    @DisplayName("이미 존재하는 닉네임으로 회원정보 수정하면 예외가 발생한다")
    void update_DuplicatedNickname_ThrowConflictException() {
        UserRequestDto.UpdateProfile request = mock(UserRequestDto.UpdateProfile.class);
        User user = mock(User.class);

        when(request.getNickname()).thenReturn("이미있는닉네임");
        when(user.getNickname()).thenReturn("엘린");
        when(user.getDeletedAt()).thenReturn(null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByNickname("이미있는닉네임")).thenReturn(true);

        ConflictException exception = assertThrows(ConflictException.class,() -> userService.updateProfile(1L, request));

        assertEquals("duplicated_nickname", exception.getCode());

        verify(user, never()).updateProfile(any(), any());
    }

    @Test
    @DisplayName("비밀번호 변경 시 새 비밀번호를 암호화하여 저장한다")
    void update_EncodeNewPassword() {
        UserRequestDto.UpdatePassword request = mock(UserRequestDto.UpdatePassword.class);
        User user = mock(User.class);

        when(request.getPassword()).thenReturn("NewPassword1!");
        when(user.getId()).thenReturn(1L);
        when(user.getDeletedAt()).thenReturn(null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("NewPassword1!")).thenReturn("encodedNewPassword");

        UserResponseDto.UpdatePassword result = userService.updatePassword(1L, request);

        verify(passwordEncoder).encode("NewPassword1!");
        verify(user).updatePassword("encodedNewPassword");

        assertEquals(1L, result.getUserId());
    }

    @Test
    @DisplayName("회원 탈퇴 시 사용자 삭제하고 refreshToken도 삭제한다")
    void update_DeleteUserAndRefreshToken() {
        User user = mock(User.class);

        when(user.getId()).thenReturn(1L);
        when(user.getDeletedAt()).thenReturn(null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteUser(1L);

        verify(user).delete();
        verify(refreshTokenRepository).deleteByUserId(1L);
    }
}
