    ALTER TABLE app_user
    DROP CONSTRAINT IF EXISTS app_user_role_check;

ALTER TABLE app_user
    ADD CONSTRAINT app_user_role_check
        CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'));

ALTER TABLE program
    ADD COLUMN IF NOT EXISTS image_url TEXT;

CREATE UNIQUE INDEX IF NOT EXISTS program_title_key ON program (title);

INSERT INTO app_user (username, email, password_hash, role)
VALUES (
           'admin',
           'admin@viatech.eu',
           '$2a$10$cOGg7eN7ylyb1.Co1Nyw6Oox.t/kWtU6/NRtS5Gri2CuweUh638v2',
        --test1234
           'ADMIN'
       )
    ON CONFLICT (email) DO NOTHING;