package org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;

public record AuthResult(boolean success, User user, String message) {
}
