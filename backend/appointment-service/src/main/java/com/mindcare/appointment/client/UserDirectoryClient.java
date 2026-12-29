package com.mindcare.appointment.client;

import com.mindcare.appointment.dto.UserAccountView;

public interface UserDirectoryClient {

    UserAccountView getCurrentUser(String bearerToken);

    UserAccountView getUser(Long userId, String bearerToken);
}
