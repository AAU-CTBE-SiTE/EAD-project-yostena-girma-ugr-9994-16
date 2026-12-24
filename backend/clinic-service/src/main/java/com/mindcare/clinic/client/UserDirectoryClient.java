package com.mindcare.clinic.client;

import com.mindcare.clinic.dto.UserAccountView;

public interface UserDirectoryClient {

    UserAccountView getUser(Long userId, String bearerToken);
}
