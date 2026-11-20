ALTER TABLE grammar ALTER COLUMN id RESTART WITH 1;

INSERT INTO grammar (title, content)
VALUES
('State of being', '<p>One</p>'),
('Negative verbs', '<p>Two</p>'),
('Te form', '<p>Three</p>');