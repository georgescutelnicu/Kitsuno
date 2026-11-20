ALTER TABLE users ALTER COLUMN id RESTART WITH 1;

INSERT INTO users (username, email, password, enabled, join_date, api_key)
VALUES
    ('user1', 'user1@example.com', '$2a$10$aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa', true, CURRENT_DATE, 'apikey1'),
    ('user2', 'user2@example.com', '$2a$10$bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb', true, CURRENT_DATE, 'apikey2');