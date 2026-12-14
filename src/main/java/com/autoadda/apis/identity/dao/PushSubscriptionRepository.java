package com.autoadda.apis.identity.dao;

import com.autoadda.apis.identity.entity.PushSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PushSubscriptionRepository
        extends JpaRepository<PushSubscription, Long> {

    List<PushSubscription> findByRole(String role);

    /**
     * Returns every row for this user/token/role, oldest first. The table can hold duplicates:
     * the unique constraint on (user_id, fcm_token, role) is not reliably present in the database
     * (ddl-auto=update skips it when it cannot be created), so concurrent subscribe calls can insert twice.
     */
    List<PushSubscription> findByUserIdAndFcmTokenAndRoleOrderByIdAsc(String userId, String fcmToken, String role);

    List<PushSubscription> findByUserIdAndFcmToken(String userId, String fcmToken);

    List<PushSubscription> findByUserId(String userId);

    List<PushSubscription> findByUserIdAndRole(String userId, String role);

    void deleteByUserIdAndFcmToken(String userId, String fcmToken);

    void deleteByUserIdAndFcmTokenAndRole(String userId, String fcmToken, String role);
}
