package community.api.service;

import community.api.auth.JwtProvider;
import community.api.dto.LoginResult;
import community.api.dto.UserRequestDto;
import community.api.entity.RefreshToken;
import community.api.entity.User;
import community.api.exception.UnauthorizedException;
import community.api.repository.RefreshTokenRepository;
import community.api.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserLoginTest {

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtProvider jwtProvider;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("로그인 성공 시 accessToken, refreshToken을 반환한다")
    void login_ReturnToken() {
        UserRequestDto.Login request = mock(UserRequestDto.Login.class);

        User user = mock(User.class);

        when(request.getEmail()).thenReturn("elin@example.com");
        when(request.getPassword()).thenReturn("UserPassword1!");
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("elin@example.com");
        when(user.getPassword()).thenReturn("encodedPassword");
        when(user.getNickname()).thenReturn("엘린");

        when(userRepository.findByEmailAndDeletedAtIsNull("elin@example.com")).thenReturn(user);
        when(passwordEncoder.matches("UserPassword1!", "encodedPassword")).thenReturn(true);
        when(jwtProvider.createAccessToken(1L, "elin@example.com", "엘린")).thenReturn("accessToken");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refreshToken");
        when(jwtProvider.getAccessTokenValidityInMilliseconds()).thenReturn(3600000L);

        LoginResult result = userService.login(request);

        assertEquals("accessToken", result.getResponse().getAccessToken());
        assertEquals("refreshToken", result.getRefreshToken());
        assertEquals(3600000L, result.getResponse().getExpiresIn());
    }

    @Test
    @DisplayName("로그인 성공 시 기존 refreshToken을 삭제하고 새로운 refresToken을 저장한다")
    void login_SaveRefreshToken() {
        UserRequestDto.Login request = mock(UserRequestDto.Login.class);
        User user = mock(User.class);

        when(request.getEmail()).thenReturn("elin@example.com");
        when(request.getPassword()).thenReturn("UserPassword1!");
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("elin@example.com");
        when(user.getPassword()).thenReturn("encodedPassword");
        when(user.getNickname()).thenReturn("엘린");

        when(userRepository.findByEmailAndDeletedAtIsNull("elin@example.com")).thenReturn(user);
        when(passwordEncoder.matches("UserPassword1!", "encodedPassword")).thenReturn(true);
        when(jwtProvider.createAccessToken(1L, "elin@example.com", "엘린")).thenReturn("accessToken");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refreshToken");
        when(jwtProvider.getAccessTokenValidityInMilliseconds()).thenReturn(3600000L);

        userService.login(request);

        ArgumentCaptor<RefreshToken> refreshTokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);

        verify(refreshTokenRepository).deleteByUserId(1L);
        verify(refreshTokenRepository).save(refreshTokenCaptor.capture());

        RefreshToken savedRefreshToken = refreshTokenCaptor.getValue();

        assertEquals("refreshToken", savedRefreshToken.getToken());
        assertEquals(1L, savedRefreshToken.getUserId());
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 로그인하면 예외가 발생한다")
    void login_NotFoundEmail_ThrowUnauthorizedException() {
        UserRequestDto.Login request = mock(UserRequestDto.Login.class);

        when(request.getEmail()).thenReturn("elin@example.com");
        when(userRepository.findByEmailAndDeletedAtIsNull("elin@example.com")).thenReturn(null);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class, () -> userService.login(request));

        assertEquals("login_failed", exception.getCode());

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtProvider, never()).createAccessToken(any(), any(), any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("비밀번호가 일치하지 않으면 예외가 발생한다")
    void login_WrongPassword_ThrowUnauthorizedException() {
        UserRequestDto.Login request = mock(UserRequestDto.Login.class);
        User user = mock(User.class);

        when(request.getEmail()).thenReturn("elin@example.com");
        when(request.getPassword()).thenReturn("WrongPassword00!");
        when(user.getPassword()).thenReturn("encodedPassword");

        when(userRepository.findByEmailAndDeletedAtIsNull("elin@example.com")).thenReturn(user);
        when(passwordEncoder.matches("WrongPassword00!", "encodedPassword")).thenReturn(false);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class, () -> userService.login(request));

        assertEquals("login_failed", exception.getCode());

        verify(jwtProvider, never()).createAccessToken(any(), any(), any());
        verify(jwtProvider, never()).createRefreshToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }
}
