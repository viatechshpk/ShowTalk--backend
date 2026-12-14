-- Seed: votes
WITH target_poll AS (
    SELECT id
    FROM poll
    WHERE question = 'What would you rate the program out of 4 stars?'
      AND closed_at IS NULL
    ORDER BY id DESC
    LIMIT 1
), picks AS (
    SELECT
        tp.id AS poll_id,
        u.id  AS user_id,
        floor(power(random(), 0.5) * 4)::smallint AS pos
    FROM target_poll tp
    CROSS JOIN app_user u
)
INSERT INTO vote (poll_id, option_id, user_id, created_at)
SELECT
    p.poll_id,
    o.id,
    p.user_id,
    now() - random() * interval '30 minutes'
FROM picks p
JOIN poll_option o
  ON o.poll_id = p.poll_id
 AND o.position = p.pos
ON CONFLICT (poll_id, user_id) DO NOTHING;