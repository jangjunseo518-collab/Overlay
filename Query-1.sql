DELETE FROM users WHERE id != 1000;

SELECT * FROM users;
SELECT * FROM worlds;

INSERT INTO follows (follower_id, following_id, created_at) VALUES
                                                                (1000, 1001, CURRENT_TIMESTAMP),  -- 다온 → 녹스
                                                                (1000, 1002, CURRENT_TIMESTAMP),  -- 다온 → 멜로
                                                                (1001, 1000, CURRENT_TIMESTAMP),  -- 녹스 → 다온
                                                                (1001, 1002, CURRENT_TIMESTAMP),  -- 녹스 → 멜로
                                                                (1002, 1000, CURRENT_TIMESTAMP),  -- 멜로 → 다온
                                                                (1002, 1001, CURRENT_TIMESTAMP);  -- 멜로 → 녹스