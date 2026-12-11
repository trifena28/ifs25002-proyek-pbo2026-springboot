package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.support.FakePasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTest {

    private InMemoryUserRepository users;
    private AuthUseCase useCase;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        useCase = new AuthUseCase(users, new FakePasswordHasher());
    }

    @Test
    void registerStoresTrimmedUserWithRoleAndHash() {
        User user = useCase.register("  budi ", " Budi Santoso ", "rahasia123");

        assertEquals(1, user.id());
        assertEquals("budi", user.username());
        assertEquals("Budi Santoso", user.fullName());
        assertEquals("H(rahasia123)", user.passwordHash());
        assertEquals(Role.USER, user.role());
        assertEquals(null, user.photoPath());
        assertEquals(user, users.findByUsername("budi").orElseThrow());
    }

    @Test
    void registerRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> useCase.register(null, "Budi", "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.register("  ", "Budi", "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.register("budi", null, "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.register("budi", " ", "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.register("budi", "Budi", null));
        assertThrows(ValidationException.class, () -> useCase.register("budi", "Budi", "pendek"));
        assertEquals("Password minimal 8 karakter",
                assertThrows(ValidationException.class,
                        () -> useCase.register("budi", "Budi", "1234567")).getMessage());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        useCase.register("budi", "Budi", "rahasia123");
        ValidationException exception = assertThrows(ValidationException.class,
                () -> useCase.register("budi", "Budi Lain", "rahasia456"));
        assertEquals("Username sudah digunakan", exception.getMessage());
    }

    @Test
    void loginReturnsUserWhenCredentialsMatch() {
        User registered = useCase.register("budi", "Budi", "rahasia123");
        User loggedIn = useCase.login(" budi ", "rahasia123");
        assertEquals(registered, loggedIn);
    }

    @Test
    void loginRejectsInvalidCredentials() {
        useCase.register("budi", "Budi", "rahasia123");

        assertThrows(ValidationException.class, () -> useCase.login(null, "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.login(" ", "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.login("budi", null));
        assertThrows(ValidationException.class, () -> useCase.login("budi", ""));

        ValidationException unknown = assertThrows(ValidationException.class,
                () -> useCase.login("tidakada", "rahasia123"));
        assertEquals("Username atau password salah", unknown.getMessage());

        ValidationException wrong = assertThrows(ValidationException.class,
                () -> useCase.login("budi", "salahbanget"));
        assertEquals("Username atau password salah", wrong.getMessage());
    }

    @Test
    void requireTextReturnsTrimmedValue() {
        assertEquals("x", AuthUseCase.requireText(" x ", "pesan"));
        assertTrue(assertThrows(ValidationException.class, () -> AuthUseCase.requireText(null, "pesan"))
                .getMessage().contains("pesan"));
    }
}
