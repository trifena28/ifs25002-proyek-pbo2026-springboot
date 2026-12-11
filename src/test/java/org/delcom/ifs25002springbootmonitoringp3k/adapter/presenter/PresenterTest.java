package org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.support.FakePasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryUserRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestClock;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AuthUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenterTest {

    @Test
    void authPresenterReportsSuccessAndFailure() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        AuthUseCase authUseCase = new AuthUseCase(users, new FakePasswordHasher());
        AuthPresenter presenter = new AuthPresenter(authUseCase);

        AuthResult failedLogin = presenter.login("tidakada", "rahasia123");
        assertFalse(failedLogin.success());
        assertNull(failedLogin.user());
        assertEquals("Username atau password salah", failedLogin.message());

        AuthResult registered = presenter.register("budi", "Budi", "rahasia123");
        assertTrue(registered.success());
        assertEquals("Budi", registered.user().fullName());
        assertEquals("Registrasi berhasil, silakan login", registered.message());

        AuthResult duplicate = presenter.register("budi", "Budi", "rahasia123");
        assertFalse(duplicate.success());
        assertEquals("Username sudah digunakan", duplicate.message());

        AuthResult loggedIn = presenter.login("budi", "rahasia123");
        assertTrue(loggedIn.success());
        assertEquals("Login berhasil", loggedIn.message());
        assertEquals("budi", loggedIn.user().username());
        assertEquals(loggedIn, new AuthResult(true, loggedIn.user(), "Login berhasil"));
    }

    @Test
    void dashboardPresenterCombinesSummaryMedicinesAndCategories() {
        InMemoryMedicineRepository medicines = new InMemoryMedicineRepository();
        medicines.save(new Medicine(null, "Paracetamol", "Analgesik", "strip", 2, 5, null, null,
                LocalDateTime.of(2026, 5, 1, 8, 0)));
        medicines.save(new Medicine(null, "Kasa", "Alat Kesehatan", "pak", 10, 5, null, null,
                LocalDateTime.of(2026, 5, 2, 8, 0)));
        DashboardPresenter presenter = new DashboardPresenter(
                new MedicineUseCase(medicines, TestClock.fixed()));

        DashboardData data = presenter.load(null, null, MedicineSort.NAME);

        assertEquals(2, data.summary().totalTypes());
        assertEquals(12, data.summary().totalUnits());
        assertEquals(List.of("Kasa", "Paracetamol"), data.medicines().stream().map(Medicine::name).toList());
        assertEquals(List.of("Alat Kesehatan", "Analgesik"), data.categories());
        assertEquals(data, new DashboardData(data.summary(), data.medicines(), data.categories()));
        assertEquals(data.hashCode(), data.hashCode());
        assertTrue(data.toString().contains("medicines"));
    }

    @Test
    void userRecordEqualityInPresenterResult() {
        User user = new User(1, "budi", "h", "Budi", Role.USER, null);
        AuthResult first = new AuthResult(true, user, "ok");
        AuthResult second = new AuthResult(true, user, "ok");
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("ok"));
    }
}
