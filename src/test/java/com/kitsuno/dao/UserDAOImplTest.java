package com.kitsuno.dao;

import com.kitsuno.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/user_data.sql")
class UserDAOImplTest {

    private static final String ENCODED_PASSWORD = "$2a$10$" + "c".repeat(53);

    @Autowired
    private UserDAOImpl userDAO;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testFindByIdExisting() {
        Optional<User> user = userDAO.findById(1);

        assertThat(user).isPresent();
        assertThat(user.get().getUsername()).isEqualTo("user1");
        assertThat(user.get().getEmail()).isEqualTo("user1@example.com");
    }

    @Test
    void testFindByIdNonExisting() {
        assertThat(userDAO.findById(999)).isEmpty();
    }

    @Test
    void testFindByUsernameExisting() {
        Optional<User> user = userDAO.findByUsername("user1");

        assertThat(user).isPresent();
        assertThat(user.get().getUsername()).isEqualTo("user1");
        assertThat(user.get().getEmail()).isEqualTo("user1@example.com");
    }

    @Test
    void testFindByUsernameNonExisting() {
        assertThat(userDAO.findByUsername("user0")).isEmpty();
    }

    @Test
    void testFindByUsernameIsExactMatch() {
        assertThat(userDAO.findByUsername("user")).isEmpty();
        assertThat(userDAO.findByUsername("user12")).isEmpty();
    }

    @Test
    void testFindByEmailExisting() {
        Optional<User> user = userDAO.findByEmail("user2@example.com");

        assertThat(user).isPresent();
        assertThat(user.get().getUsername()).isEqualTo("user2");
        assertThat(user.get().getEmail()).isEqualTo("user2@example.com");
    }

    @Test
    void testFindByEmailNonExisting() {
        assertThat(userDAO.findByEmail("user0@example.com")).isEmpty();
    }

    @Test
    void testFindByApiKeyExisting() {
        Optional<User> user = userDAO.findByApiKey("apikey1");

        assertThat(user).isPresent();
        assertThat(user.get().getUsername()).isEqualTo("user1");
    }

    @Test
    void testFindByApiKeyNonExisting() {
        assertThat(userDAO.findByApiKey("apikey0")).isEmpty();
    }

    @Test
    void testFindByVerificationTokenExisting() {
        User user = userDAO.findByUsername("user2").orElseThrow();
        user.setPassword(ENCODED_PASSWORD);
        user.setVerificationToken("token-123");
        entityManager.flush();
        entityManager.clear();

        Optional<User> found = userDAO.findByVerificationToken("token-123");

        assertThat(found).isPresent();
        assertThat(found.get().getUsername()).isEqualTo("user2");
    }

    @Test
    void testFindByVerificationTokenNonExisting() {
        assertThat(userDAO.findByVerificationToken("no-such-token")).isEmpty();
    }

    @Test
    void testSaveUser() {
        LocalDate before = LocalDate.now();
        User newUser = new User("user3", "user3@example.com", ENCODED_PASSWORD, true);
        newUser.setApiKey("apikey3");

        User savedUser = userDAO.save(newUser);
        entityManager.flush();
        entityManager.clear();

        assertThat(savedUser.getId()).isPositive();

        User reloaded = userDAO.findById(savedUser.getId()).orElseThrow();

        assertThat(reloaded).isNotSameAs(savedUser);
        assertThat(reloaded.getUsername()).isEqualTo("user3");
        assertThat(reloaded.getEmail()).isEqualTo("user3@example.com");
        assertThat(reloaded.getPassword()).isEqualTo(ENCODED_PASSWORD);
        assertThat(reloaded.getApiKey()).isEqualTo("apikey3");
        assertThat(reloaded.isEnabled()).isTrue();
        assertThat(reloaded.getJoinDate()).isBetween(before, LocalDate.now());
        assertThat(userDAO.findByUsername("user3")).isPresent();
        assertThat(userDAO.findByApiKey("apikey3")).isPresent();
    }

    @Test
    void testSaveUserPersistsChangesToAnAlreadyManagedUser() {
        User user = userDAO.findByUsername("user1").orElseThrow();
        user.setPassword(ENCODED_PASSWORD);
        user.setApiKey("rotated-key");

        userDAO.save(user);
        entityManager.flush();
        entityManager.clear();

        assertThat(userDAO.findByApiKey("rotated-key")).isPresent();
        assertThat(userDAO.findByApiKey("apikey1")).isEmpty();
    }

    @Test
    void testSaveUserWithPasswordThatIsNotAHashIsRejected() {
        User newUser = new User("user3", "user3@example.com", "plainpassword", true);

        assertThatThrownBy(() -> {
            userDAO.save(newUser);
            entityManager.flush();
        }).satisfiesAnyOf(
                thrown -> assertThat(thrown).isInstanceOf(ConstraintViolationException.class),
                thrown -> assertThat(thrown).hasRootCauseInstanceOf(ConstraintViolationException.class));
    }

    @Test
    void testSaveUserDuplicateUsernameIsRejected() {
        User duplicate = new User("user1", "other@example.com", ENCODED_PASSWORD, true);

        assertThatThrownBy(() -> {
            userDAO.save(duplicate);
            entityManager.flush();
        }).isInstanceOfAny(PersistenceException.class, DataAccessException.class);
    }

    @Test
    void testSaveUserDuplicateEmailIsRejected() {
        User duplicate = new User("otheruser", "user1@example.com", ENCODED_PASSWORD, true);

        assertThatThrownBy(() -> {
            userDAO.save(duplicate);
            entityManager.flush();
        }).isInstanceOfAny(PersistenceException.class, DataAccessException.class);
    }

    @Test
    void testSaveUserDuplicateApiKeyIsRejected() {
        User duplicate = new User("otheruser", "other@example.com", ENCODED_PASSWORD, true);
        duplicate.setApiKey("apikey1");

        assertThatThrownBy(() -> {
            userDAO.save(duplicate);
            entityManager.flush();
        }).isInstanceOfAny(PersistenceException.class, DataAccessException.class);
    }
}