-- Demo accounts. The password for all of them is: helpdesk-demo
INSERT INTO users (email, display_name, password_hash, role)
SELECT email, display_name, '{bcrypt}$2a$10$sc03hxzayORzts5CDXx1aO1NnhDV7gNZrwOrZH//i1cnK827tjfSO', role
FROM (VALUES
    ('uma@example.com',   'Uma Patel',    'USER'),
    ('leo@example.com',   'Leo Martin',   'USER'),
    ('amir@example.com',  'Amir Hassan',  'AGENT'),
    ('sofia@example.com', 'Sofia Rossi',  'AGENT')
) AS demo (email, display_name, role)
ON CONFLICT DO NOTHING;
