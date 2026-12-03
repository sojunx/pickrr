INSERT INTO roles (name)
VALUES ('buyer'),
       ('seller'),
       ('admin')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users (email, password_hashed)
VALUES ('dev@mail.com', '$2a$12$zvFdQzUkOfRS.AfTSxMKZuoX3GvMEzsT1s1Eww50tS.DELqGk2QZe'),
       ('buyer@mail.com', '$2a$12$zvFdQzUkOfRS.AfTSxMKZuoX3GvMEzsT1s1Eww50tS.DELqGk2QZe'),
       ('seller@mail.com', '$2a$12$zvFdQzUkOfRS.AfTSxMKZuoX3GvMEzsT1s1Eww50tS.DELqGk2QZe')
ON CONFLICT (email) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         CROSS JOIN roles r
WHERE (u.email = 'dev@mail.com' AND r.name IN ('buyer', 'seller', 'admin'))
   OR (u.email = 'buyer@mail.com' AND r.name = 'buyer')
   OR (u.email = 'seller@mail.com' AND r.name IN ('buyer', 'seller'))
    AND NOT EXISTS (SELECT 1
                    FROM user_roles ur
                    WHERE ur.user_id = u.id
                      AND ur.role_id = r.id);