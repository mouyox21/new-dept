package com.debtcollector.bff.module.reclamation.repository;

import com.debtcollector.bff.module.reclamation.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUsernameOrderByEnvoyeLeDesc(String username);
    List<Notification> findByUsernameAndLuOrderByEnvoyeLeDesc(String username, Boolean lu);
}
