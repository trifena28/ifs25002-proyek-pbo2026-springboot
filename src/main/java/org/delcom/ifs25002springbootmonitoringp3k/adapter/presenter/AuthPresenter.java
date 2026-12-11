package org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter;

import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AuthUseCase;

/**
 * Menjembatani form login/register dengan use case dan pesan yang ditampilkan.
 */
public class AuthPresenter {

    private final AuthUseCase authUseCase;

    public AuthPresenter(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    public AuthResult login(String username, String password) {
        try {
            return new AuthResult(true, authUseCase.login(username, password), "Login berhasil");
        } catch (ValidationException exception) {
            return new AuthResult(false, null, exception.getMessage());
        }
    }

    public AuthResult register(String username, String fullName, String password) {
        try {
            return new AuthResult(true, authUseCase.register(username, fullName, password),
                    "Registrasi berhasil, silakan login");
        } catch (ValidationException exception) {
            return new AuthResult(false, null, exception.getMessage());
        }
    }
}
