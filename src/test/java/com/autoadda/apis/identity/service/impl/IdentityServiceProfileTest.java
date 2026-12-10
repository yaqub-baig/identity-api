package com.autoadda.apis.identity.service.impl;

import com.autoadda.apis.identity.dao.UserRepository;
import com.autoadda.apis.identity.entity.User;
import com.autoadda.apis.identity.exception.InvalidInputException;
import com.autoadda.apis.identity.request.UserUpdateRequest;
import com.autoadda.apis.identity.response.GenericResponse;
import com.autoadda.apis.identity.response.UserResponse;
import com.autoadda.apis.identity.util.Gender;
import com.autoadda.apis.identity.util.LanguageSpoken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Gender, nationality and languages on the user profile. */
@ExtendWith(MockitoExtension.class)
class IdentityServiceProfileTest {

    private static final String MOBILE = "+971501234567";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private IdentityServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(7).firstName("Sara").lastName("Khan").mobileNumber(MOBILE).isVerified(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(MOBILE, null, List.of()));
        lenient().when(userRepository.findByMobileNumber(MOBILE)).thenReturn(Optional.of(user));
        lenient().when(userRepository.findById(7)).thenReturn(Optional.of(user));
        lenient().when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static UserUpdateRequest request() {
        return new UserUpdateRequest();
    }

    @Test
    void updatesAndReturnsProfileFields() {
        UserUpdateRequest req = request();
        req.setGender(Gender.FEMALE);
        req.setNationality("ae");
        req.setLanguagesSpoken(Set.of(LanguageSpoken.ARABIC, LanguageSpoken.ENGLISH));

        GenericResponse res = service.updateUserProfile(req);

        assertEquals(Gender.FEMALE, user.getGender());
        assertEquals("AE", user.getNationality());
        assertEquals(Set.of(LanguageSpoken.ARABIC, LanguageSpoken.ENGLISH), user.getLanguagesSpoken());
        UserResponse body = (UserResponse) res.getBody();
        assertEquals(Gender.FEMALE, body.getGender());
        assertEquals("AE", body.getNationality());
        assertEquals(Set.of(LanguageSpoken.ARABIC, LanguageSpoken.ENGLISH), body.getLanguagesSpoken());
    }

    @Test
    void nullFieldsLeaveProfileUnchangedAndEmptyLanguagesClears() {
        user.setGender(Gender.MALE);
        user.setNationality("IN");
        user.getLanguagesSpoken().add(LanguageSpoken.HINDI);

        UserUpdateRequest req = request();
        req.setFirstName("Sam");
        service.updateUserProfile(req);
        assertEquals(Gender.MALE, user.getGender());
        assertEquals("IN", user.getNationality());
        assertEquals(Set.of(LanguageSpoken.HINDI), user.getLanguagesSpoken());

        req = request();
        req.setLanguagesSpoken(Set.of());
        service.updateUserProfile(req);
        assertTrue(user.getLanguagesSpoken().isEmpty());
    }

    @Test
    void rejectsInvalidNationalityWithoutSaving() {
        UserUpdateRequest req = request();
        req.setNationality("UAE");

        assertThrows(InvalidInputException.class, () -> service.updateUserProfile(req));
        verify(userRepository, never()).save(any());
        assertNull(user.getNationality());
    }

    @Test
    void getUserIncludesProfileFields() {
        user.setGender(Gender.FEMALE);
        user.setNationality("PK");
        user.getLanguagesSpoken().add(LanguageSpoken.URDU);

        UserResponse res = service.getUser(7);

        assertEquals(Gender.FEMALE, res.getGender());
        assertEquals("PK", res.getNationality());
        assertEquals(Set.of(LanguageSpoken.URDU), res.getLanguagesSpoken());
    }
}
