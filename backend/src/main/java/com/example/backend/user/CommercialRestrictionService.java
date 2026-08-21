package com.example.backend.user;

import com.example.backend.common.exception.ResourceNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommercialRestrictionService {

    private final UserRepository users;

    public CommercialRestrictionService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public void requireCommercialActivityAllowed(Jwt jwt) {
        Long userId;

        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResourceNotFoundException(
                    "Authenticated user could not be resolved."
            );
        }

        User user = users.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user could not be resolved."
                        )
                );

        if (user.getCommercialRestriction() == CommercialRestriction.RESTRICTED) {
            throw new CommercialActivityRestrictedException(
                    "This account is temporarily restricted from starting new commercial activity."
            );
        }
    }
}
