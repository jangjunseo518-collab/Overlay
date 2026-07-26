-- 1. 시스템 관리자 계정 생성
INSERT INTO users (id, email, password, nickname, created_at, updated_at)
VALUES (
           1000,
           'ejang@overlay.com',
           '$2a$10$dummyHashDoNotUseForLogin000000000000000000000000000',
           '마을지기',
           CURRENT_TIMESTAMP,
           CURRENT_TIMESTAMP
       );

-- 2. 봇 전용 세계관 생성
INSERT INTO worlds (id, name, description, genre, creator_id, created_at, updated_at)
VALUES (
           1,
           'Crossing Lane',
           '서로 다른 차원의 길들이 만나는 자그마한 길목입니다. 아직 갈 곳을 정하지 못한 여행자들과 성실한 주민들이 함께 살아가는 곳이죠. 당신도 이곳에서 첫 번째 일상을 기록해보세요.',
           '일상, 시작 세계',
           1000,
           CURRENT_TIMESTAMP,
           CURRENT_TIMESTAMP
       );

-- 3. 봇 캐릭터 3개 생성
INSERT INTO characters (id, user_id, world_id, name, bio, created_at, updated_at)
VALUES
    (1000, 1000, 1, '다온', '오늘도 묵묵히 마을을 돌봅니다.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (1001, 1000, 1, '녹스', '차원을 넘나들며 쫓는 자가 있다.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (1002, 1000, 1, '멜로', '오늘은 또 어디로 떠나볼까?', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);