package org.akhq.repositories.accessmanagement;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jpa.repository.JpaRepository;
import org.akhq.models.accessmanagement.TopicAccessEntity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TopicAccessRepository extends JpaRepository<TopicAccessEntity, UUID> {

    // IgnoreCase: AD lets users log in with any username case, so grants must match regardless of it.
    List<TopicAccessEntity> findByUsernameIgnoreCase(String username);

    List<TopicAccessEntity> findByTopicName(String topicName);

    Optional<TopicAccessEntity> findByUsernameIgnoreCaseAndTopicNameAndRole(String username, String topicName, String role);

    Optional<TopicAccessEntity> findByUsernameIgnoreCaseAndPrefixAndRole(String username, String prefix, String role);

    List<TopicAccessEntity> findByUsernameIgnoreCaseAndRevokedAtIsNull(String username);

    Optional<TopicAccessEntity> findByUsernameIgnoreCaseAndTopicNameAndRoleAndRevokedAtIsNull(
            String username, String topicName, String role);

    Optional<TopicAccessEntity> findByUsernameIgnoreCaseAndPrefixAndRoleAndRevokedAtIsNull(
            String username, String prefix, String role);

    /** Marks an access revoked once; concurrent or repeated calls return 0 and preserve the first audit data. */
    @Query("UPDATE TopicAccessEntity a SET a.revokedBy = :revokedBy, a.revokedAt = :revokedAt "
        + "WHERE a.id = :id AND a.revokedAt IS NULL")
    int revoke(UUID id, String revokedBy, Instant revokedAt);
}
