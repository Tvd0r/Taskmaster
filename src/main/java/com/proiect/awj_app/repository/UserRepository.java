/** Interfata Repository pentru User
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app.repository;

import com.proiect.awj_app.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
}