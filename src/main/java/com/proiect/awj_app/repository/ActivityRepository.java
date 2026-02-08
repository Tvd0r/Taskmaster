/** Interfata Repository pentru Activitati
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app.repository;

import com.proiect.awj_app.model.Activity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findByUserId(Long userId);
    List<Activity> findAllByStatusAndStartDateBefore(String status, LocalDateTime date);
}