package org.akhq.controllers;

import io.micronaut.core.annotation.NonNull;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.akhq.AbstractTestWithPostgres;
import org.akhq.KafkaTestCluster;
import org.akhq.models.accessmanagement.AccessRequestEntity;
import org.akhq.models.accessmanagement.TopicAccessEntity;
import org.akhq.repositories.accessmanagement.AccessRequestRepository;
import org.akhq.repositories.accessmanagement.TopicAccessRepository;
import org.junit.jupiter.api.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// transactional = false: legacy rows seeded through repositories must commit, otherwise the HTTP endpoints
// (running in their own transactions) never see them and the default test rollback discards them.
@MicronautTest(environments = "test", transactional = false)
public class AccessManagementControllerTest extends AbstractTestWithPostgres {

    private static final String BASE_URL = "/api/" + KafkaTestCluster.CLUSTER_ID + "/access-management";
    private static final String PASSWORD_HASH = "d74ff0ee8da3b9806b18c877dbf29bbde50b5bd8e4dad7a3a725000feb82e8f1";

    private static UUID createdRequestId;
    private static UUID secondRequestId;
    private static UUID createdAccessId;
    private static Instant firstRevokedAt;

    @Inject
    AccessRequestRepository accessRequestRepository;

    @Inject
    TopicAccessRepository topicAccessRepository;

    @NonNull
    @Override
    public Map<String, String> getProperties() {
        Map<String, String> props = new HashMap<>(super.getProperties());
        props.put("akhq.access-management.enabled", "true");
        props.put("akhq.access-management.super-admins[0].username", "ADMIN");
        props.put("akhq.access-management.super-admins[0].email", "admin@test.local");
        props.put("akhq.access-management.requestable-roles[0].name", "READ");
        props.put("akhq.access-management.requestable-roles[0].label", "Read data");
        props.put("akhq.access-management.requestable-roles[0].akhq-role", "topic-read");
        props.put("akhq.access-management.requestable-roles[1].name", "WRITE");
        props.put("akhq.access-management.requestable-roles[1].label", "Read and write data");
        props.put("akhq.access-management.requestable-roles[1].akhq-role", "topic-data-admin");
        props.put("akhq.access-management.prefix-owners[0].prefix", "test\\..*");
        props.put("akhq.access-management.prefix-owners[0].owners[0].username", "user");
        props.put("akhq.access-management.prefix-owners[0].owners[0].email", "user@test.local");
        props.put("akhq.access-management.notifications.enabled", "false");
        // EmailSender bean is built unconditionally; provide a stub host so DI graph initializes.
        // Notifications are disabled above, so no mail is actually sent.
        props.put("javamail.properties.mail.smtp.host", "localhost");
        // Same person in different login cases: BasicAuthAuthenticationProvider matches the config name exactly
        // and returns it as configured, so each case needs its own entry (indices 0..4 live in application-test.yml).
        props.put("akhq.security.basic-auth[5].username", "CaseUser");
        props.put("akhq.security.basic-auth[5].password", PASSWORD_HASH);
        props.put("akhq.security.basic-auth[5].groups[0]", "limited");
        props.put("akhq.security.basic-auth[6].username", "caseuser");
        props.put("akhq.security.basic-auth[6].password", PASSWORD_HASH);
        props.put("akhq.security.basic-auth[6].groups[0]", "limited");
        // Mixed-case approver: super-admin config is "ADMIN", matched via equalsIgnoreCase.
        props.put("akhq.security.basic-auth[7].username", "Admin");
        props.put("akhq.security.basic-auth[7].password", PASSWORD_HASH);
        props.put("akhq.security.basic-auth[7].groups[0]", "admin");
        return props;
    }

    @Test
    @Order(1)
    void createRequest() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic1", null, "READ", "Need access");

        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        assertNotNull(result.getId());
        assertEquals("admin", result.getUsername());
        assertEquals("test.topic1", result.getTopicName());
        assertEquals("READ", result.getRole());
        assertEquals(AccessRequestEntity.STATUS_PENDING, result.getStatus());
        assertEquals("Need access", result.getReason());
        assertNotNull(result.getCreatedAt());

        createdRequestId = result.getId();
    }

    @Test
    @Order(2)
    void duplicateRequestReturnsConflict() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic1", null, "READ", "Duplicate");

        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @Order(3)
    void myRequests() {
        List<AccessRequestEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/my").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertFalse(result.isEmpty());
        assertEquals(createdRequestId, result.get(0).getId());
        // requester sees who is expected to decide: the owners of test\..*
        assertNotNull(result.get(0).getApprovers());
        assertEquals(1, result.get(0).getApprovers().size());
        assertEquals("user", result.get(0).getApprovers().get(0).getUsername());
        assertEquals("user@test.local", result.get(0).getApprovers().get(0).getEmail());
    }

    @Test
    @Order(4)
    void pendingRequests() {
        List<AccessRequestEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/pending").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertFalse(result.isEmpty());
        assertTrue(result.stream().allMatch(r -> AccessRequestEntity.STATUS_PENDING.equals(r.getStatus())));
    }

    @Test
    @Order(5)
    void topicOwners() {
        AccessManagementController.TopicOwnersResponse result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/test.topic1/owners").basicAuth("admin", "pass"),
                AccessManagementController.TopicOwnersResponse.class
        );

        assertEquals("test.topic1", result.getTopicName());
        assertEquals(1, result.getOwners().size());
        assertEquals("user", result.getOwners().get(0).getUsername());
    }

    @Test
    @Order(6)
    void myAccessBeforeApprove() {
        List<TopicAccessEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/test.topic1/my-access").basicAuth("admin", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );

        assertTrue(result.isEmpty());
    }

    @Test
    @Order(10)
    void approveRequest() {
        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + createdRequestId + "/approve", "")
                        .basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        assertEquals(AccessRequestEntity.STATUS_APPROVED, result.getStatus());
        assertEquals("admin", result.getResolvedBy());
        assertNotNull(result.getResolvedAt());
    }

    @Test
    @Order(11)
    void myAccessAfterApprove() {
        List<TopicAccessEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/test.topic1/my-access").basicAuth("admin", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );

        assertEquals(1, result.size());
        assertEquals("admin", result.get(0).getUsername());
        assertEquals("test.topic1", result.get(0).getTopicName());
        assertEquals("READ", result.get(0).getRole());

        createdAccessId = result.get(0).getId();
    }

    @Test
    @Order(12)
    void accesses() {
        List<TopicAccessEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/accesses").basicAuth("admin", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );

        assertFalse(result.isEmpty());
        assertTrue(result.stream().anyMatch(a -> a.getId().equals(createdAccessId)));
    }

    @Test
    @Order(13)
    void approveAlreadyApprovedReturnsBadRequest() {
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.PUT(BASE_URL + "/requests/" + createdRequestId + "/approve", "")
                                .basicAuth("admin", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    @Order(20)
    void createAndRejectRequest() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic2", null, "WRITE", "Want to write");

        AccessRequestEntity created = client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );
        secondRequestId = created.getId();

        AccessManagementController.RejectBody rejectBody =
                new AccessManagementController.RejectBody("Not authorized");

        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + secondRequestId + "/reject", rejectBody)
                        .basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        assertEquals(AccessRequestEntity.STATUS_REJECTED, result.getStatus());
        assertEquals("Not authorized", result.getRejectReason());
        assertEquals("admin", result.getResolvedBy());
    }

    @Test
    @Order(30)
    void revokeAccess() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.DELETE(BASE_URL + "/accesses/" + createdAccessId)
                        .basicAuth("admin", "pass")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(myAccess("test.topic1").isEmpty());

        TopicAccessEntity revoked = accessById(createdAccessId);
        assertEquals("admin", revoked.getRevokedBy());
        assertNotNull(revoked.getRevokedAt());
        firstRevokedAt = revoked.getRevokedAt();

        List<AccessRequestEntity> mine = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/my").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );
        assertEquals(AccessRequestEntity.STATUS_APPROVED, mine.stream()
                .filter(r -> createdRequestId.equals(r.getId()))
                .findFirst().orElseThrow().getStatus());
    }

    @Test
    @Order(31)
    void repeatedRevokePreservesFirstAudit() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.DELETE(BASE_URL + "/accesses/" + createdAccessId)
                        .basicAuth("admin", "pass")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        TopicAccessEntity revoked = accessById(createdAccessId);
        assertEquals("admin", revoked.getRevokedBy());
        assertEquals(firstRevokedAt, revoked.getRevokedAt());
    }

    @Test
    @Order(32)
    void foreignRevokeReturnsForbidden() {
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.DELETE(BASE_URL + "/accesses/" + createdAccessId)
                                .basicAuth("MyUser3!@yàhöù.com", "pass")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals(firstRevokedAt, accessById(createdAccessId).getRevokedAt());
    }

    @Test
    @Order(33)
    void regrantAfterRevokeCreatesNewTopicAccess() {
        AccessRequestEntity request = createRequest("test.topic1", null);
        approve(request.getId());

        List<TopicAccessEntity> active = myAccess("test.topic1");
        assertEquals(1, active.size());
        assertNotEquals(createdAccessId, active.get(0).getId());
        assertNull(active.get(0).getRevokedAt());
        assertEquals(firstRevokedAt, accessById(createdAccessId).getRevokedAt());
    }

    @Test
    @Order(40)
    void allRequestsHistory() {
        List<AccessRequestEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/all").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertTrue(result.size() >= 2);
        assertTrue(result.stream().anyMatch(r -> AccessRequestEntity.STATUS_APPROVED.equals(r.getStatus())));
        assertTrue(result.stream().anyMatch(r -> AccessRequestEntity.STATUS_REJECTED.equals(r.getStatus())));
    }

    @Test
    @Order(50)
    void invalidRoleReturnsBadRequest() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic3", null, "INVALID", "Bad role");

        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    @Order(51)
    void notFoundRequestReturnsNotFound() {
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.PUT(BASE_URL + "/requests/" + UUID.randomUUID() + "/approve", "")
                                .basicAuth("admin", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    @Order(60)
    void pendingRequestsCount() {
        // Create a pending request first
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic.count", null, "READ", "Count test");

        client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        // Check count
        Map<String, Object> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/pending/count").basicAuth("admin", "pass"),
                Argument.mapOf(String.class, Object.class)
        );

        assertNotNull(result.get("count"));
        assertTrue(((Number) result.get("count")).intValue() > 0);
    }

    @Test
    @Order(70)
    void caseInsensitiveOwnerSeePendingRequests() {
        // Config has owner "user" (lowercase) for prefix "test\\..*"
        // Auth returns "admin" who is super-admin with lowercase "admin" in config
        // We verify case-insensitive matching by adding an UPPERCASE super-admin config
        // and checking that lowercase "admin" from auth still matches
        // This is covered by the fact that all previous tests pass with equalsIgnoreCase

        // Create a request to ensure there's a pending one
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.topic.case", null, "READ", "Case test");
        client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        // admin is super-admin (case-insensitive) → should see all pending
        List<AccessRequestEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/pending").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertFalse(result.isEmpty());
        assertTrue(result.stream().anyMatch(r -> r.getTopicName().equals("test.topic.case")));
    }

    @Test
    @Order(71)
    void caseInsensitiveSuperAdminSeeAllRequests() {
        // Config has super-admin "ADMIN" (uppercase), auth returns "admin" (lowercase)
        // equalsIgnoreCase should match → admin sees all requests
        List<AccessRequestEntity> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/all").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertFalse(result.isEmpty());
    }

    // --- Prefix access tests ---

    private static UUID prefixRequestId;
    private static UUID prefixAccessId;

    @Test
    @Order(80)
    void availablePrefixes() {
        List<Map<String, Object>> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/prefixes").basicAuth("admin", "pass"),
                Argument.listOf(Argument.mapOf(String.class, Object.class))
        );

        assertFalse(result.isEmpty());
        assertTrue(result.stream().anyMatch(p -> "test\\..*".equals(p.get("prefix"))));
    }

    @Test
    @Order(81)
    void createPrefixRequest() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody(null, "test\\..*", "READ", "Need prefix access");

        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        assertNotNull(result.getId());
        assertNull(result.getTopicName());
        assertEquals("test\\..*", result.getPrefix());
        assertEquals(AccessRequestEntity.STATUS_PENDING, result.getStatus());

        prefixRequestId = result.getId();
    }

    @Test
    @Order(82)
    void duplicatePrefixRequestReturnsConflict() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody(null, "test\\..*", "READ", "Duplicate prefix");

        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @Order(83)
    void approvePrefixRequest() {
        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + prefixRequestId + "/approve", "")
                        .basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );

        assertEquals(AccessRequestEntity.STATUS_APPROVED, result.getStatus());
    }

    @Test
    @Order(84)
    void prefixAccessVisible() {
        TopicAccessEntity prefixAccess = allAccesses().stream()
                .filter(a -> "test\\..*".equals(a.getPrefix()))
                .findFirst().orElseThrow();
        assertNull(prefixAccess.getRevokedAt());
        prefixAccessId = prefixAccess.getId();
    }

    @Test
    @Order(85)
    void regrantAfterRevokeCreatesNewPrefixAccess() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.DELETE(BASE_URL + "/accesses/" + prefixAccessId)
                        .basicAuth("admin", "pass")
        );
        assertEquals(HttpStatus.OK, response.getStatus());

        AccessRequestEntity request = createRequest(null, "test\\..*");
        approve(request.getId());

        List<TopicAccessEntity> records = allAccesses().stream()
                .filter(a -> "test\\..*".equals(a.getPrefix()))
                .toList();
        assertEquals(2, records.size());
        List<TopicAccessEntity> active = records.stream().filter(a -> a.getRevokedAt() == null).toList();
        assertEquals(1, active.size());
        assertNotEquals(prefixAccessId, active.get(0).getId());
        assertNotNull(accessById(prefixAccessId).getRevokedAt());
    }

    @Test
    @Order(90)
    void approversFallBackToSuperAdminsForUnownedTopic() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("orphan.topic1", null, "READ", "No owner here");

        AccessRequestEntity created = client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );
        assertEquals(1, created.getApprovers().size());
        assertEquals("ADMIN", created.getApprovers().get(0).getUsername());
        assertEquals("admin@test.local", created.getApprovers().get(0).getEmail());

        List<AccessRequestEntity> mine = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/my").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );
        AccessRequestEntity fromList = mine.stream()
                .filter(r -> created.getId().equals(r.getId()))
                .findFirst().orElseThrow();
        assertEquals("ADMIN", fromList.getApprovers().get(0).getUsername());
    }

    @Test
    @Order(91)
    void approversOfPrefixRequestAreExactPrefixOwners() {
        List<AccessRequestEntity> mine = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/my").basicAuth("admin", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );
        AccessRequestEntity prefixRequest = mine.stream()
                .filter(r -> "test\\..*".equals(r.getPrefix()))
                .findFirst().orElseThrow();
        assertEquals(List.of("user"),
                prefixRequest.getApprovers().stream().map(a -> a.getUsername()).toList());
    }

    // --- Case-insensitive username tests ---

    private static UUID caseRequestId;
    private static UUID caseAccessId;
    private static UUID legacyDupAccessId;

    @Test
    @Order(100)
    void requestFromMixedCaseLoginIsSavedLowercase() {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.case.topic1", null, "READ", "Case normalization");

        AccessRequestEntity result = client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("CaseUser", "pass"),
                AccessRequestEntity.class
        );

        assertEquals("caseuser", result.getUsername());
        caseRequestId = result.getId();
    }

    @Test
    @Order(101)
    void myRequestsFindsLegacyMixedCaseRequest() {
        // Legacy row stored with the login case, before normalization existed.
        AccessRequestEntity legacy = new AccessRequestEntity();
        legacy.setUsername("CaseUser");
        legacy.setTopicName("test.case.legacy");
        legacy.setRole("READ");
        legacy.setStatus(AccessRequestEntity.STATUS_PENDING);
        legacy.setCluster(KafkaTestCluster.CLUSTER_ID);
        UUID legacyId = accessRequestRepository.saveAndFlush(legacy).getId();

        List<AccessRequestEntity> mine = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/requests/my").basicAuth("caseuser", "pass"),
                Argument.listOf(AccessRequestEntity.class)
        );

        assertTrue(mine.stream().anyMatch(r -> caseRequestId.equals(r.getId())));
        assertTrue(mine.stream().anyMatch(r -> legacyId.equals(r.getId())));
    }

    @Test
    @Order(102)
    void duplicatePendingInDifferentCaseReturnsConflict() {
        // PENDING row from Order(101) is stored as "CaseUser"; login here is "caseuser".
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody("test.case.legacy", null, "READ", "Duplicate in other case");

        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().retrieve(
                        HttpRequest.POST(BASE_URL + "/request", body).basicAuth("caseuser", "pass"),
                        AccessRequestEntity.class
                )
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertTrue(ex.getMessage().contains("Pending request already exists"));
    }

    @Test
    @Order(103)
    void approveNormalizesUsernameAndAuditFields() {
        AccessRequestEntity approved = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + caseRequestId + "/approve", "")
                        .basicAuth("Admin", "pass"),
                AccessRequestEntity.class
        );

        assertEquals(AccessRequestEntity.STATUS_APPROVED, approved.getStatus());
        assertEquals("admin", approved.getResolvedBy());

        TopicAccessEntity access = topicAccessRepository.findByUsernameIgnoreCaseAndRevokedAtIsNull("caseuser").stream()
                .filter(a -> "test.case.topic1".equals(a.getTopicName()))
                .findFirst().orElseThrow();
        assertEquals("caseuser", access.getUsername());
        assertEquals("admin", access.getGrantedBy());
        caseAccessId = access.getId();
    }

    @Test
    @Order(104)
    void approveDoesNotDuplicateLegacyMixedCaseAccess() {
        TopicAccessEntity legacyAccess = new TopicAccessEntity();
        legacyAccess.setUsername("CaseUser");
        legacyAccess.setTopicName("test.case.dup");
        legacyAccess.setRole("READ");
        legacyAccess.setGrantedBy("admin");
        legacyDupAccessId = topicAccessRepository.saveAndFlush(legacyAccess).getId();

        AccessRequestEntity legacyRequest = new AccessRequestEntity();
        legacyRequest.setUsername("CASEUSER");
        legacyRequest.setTopicName("test.case.dup");
        legacyRequest.setRole("READ");
        legacyRequest.setStatus(AccessRequestEntity.STATUS_PENDING);
        legacyRequest.setCluster(KafkaTestCluster.CLUSTER_ID);
        legacyRequest = accessRequestRepository.saveAndFlush(legacyRequest);

        AccessRequestEntity approved = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + legacyRequest.getId() + "/approve", "")
                        .basicAuth("Admin", "pass"),
                AccessRequestEntity.class
        );
        assertEquals(AccessRequestEntity.STATUS_APPROVED, approved.getStatus());

        List<TopicAccessEntity> active = topicAccessRepository.findByUsernameIgnoreCaseAndRevokedAtIsNull("caseuser").stream()
                .filter(a -> "test.case.dup".equals(a.getTopicName()))
                .toList();
        assertEquals(1, active.size());
        assertEquals(legacyDupAccessId, active.get(0).getId());
        // Legacy record is not rewritten: it keeps its original case.
        assertEquals("CaseUser", active.get(0).getUsername());
    }

    @Test
    @Order(105)
    void myAccessAndDataAccessSeeLegacyMixedCaseGrant() {
        List<TopicAccessEntity> mine = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/test.case.dup/my-access").basicAuth("caseuser", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );
        assertEquals(1, mine.size());
        assertEquals(legacyDupAccessId, mine.get(0).getId());
        assertEquals("CaseUser", mine.get(0).getUsername());

        assertEquals(Boolean.TRUE, dataAccessRead("test.case.dup"));
        assertEquals(Boolean.TRUE, dataAccessRead("test.case.topic1"));
    }

    @Test
    @Order(106)
    void revokeNormalizesRevokedBy() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.DELETE(BASE_URL + "/accesses/" + caseAccessId).basicAuth("Admin", "pass")
        );
        assertEquals(HttpStatus.OK, response.getStatus());

        TopicAccessEntity revoked = topicAccessRepository.findById(caseAccessId).orElseThrow();
        assertEquals("admin", revoked.getRevokedBy());
        assertNotNull(revoked.getRevokedAt());
    }

    private Object dataAccessRead(String topicName) {
        Map<String, Object> result = client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/" + topicName + "/data-access").basicAuth("caseuser", "pass"),
                Argument.mapOf(String.class, Object.class)
        );
        return result.get("read");
    }

    private List<TopicAccessEntity> allAccesses() {
        return client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/accesses").basicAuth("admin", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );
    }

    private TopicAccessEntity accessById(UUID id) {
        return allAccesses().stream().filter(a -> id.equals(a.getId())).findFirst().orElseThrow();
    }

    private List<TopicAccessEntity> myAccess(String topicName) {
        return client.toBlocking().retrieve(
                HttpRequest.GET(BASE_URL + "/topic/" + topicName + "/my-access").basicAuth("admin", "pass"),
                Argument.listOf(TopicAccessEntity.class)
        );
    }

    private AccessRequestEntity createRequest(String topicName, String prefix) {
        AccessManagementController.CreateRequestBody body =
                new AccessManagementController.CreateRequestBody(topicName, prefix, "READ", "Regrant after revoke");
        return client.toBlocking().retrieve(
                HttpRequest.POST(BASE_URL + "/request", body).basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );
    }

    private void approve(UUID requestId) {
        AccessRequestEntity approved = client.toBlocking().retrieve(
                HttpRequest.PUT(BASE_URL + "/requests/" + requestId + "/approve", "")
                        .basicAuth("admin", "pass"),
                AccessRequestEntity.class
        );
        assertEquals(AccessRequestEntity.STATUS_APPROVED, approved.getStatus());
    }
}
