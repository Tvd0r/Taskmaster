/** Interfata Repository pentru Indicatori Progres
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app.repository;

import com.proiect.awj_app.model.ActivityItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityItemRepository extends JpaRepository<ActivityItem, Long> {
}