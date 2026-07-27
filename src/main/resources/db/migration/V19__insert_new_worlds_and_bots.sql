-- 1. 새 세계관 2개 생성
INSERT INTO worlds (id, name, description, genre, creator_id, created_at, updated_at)
VALUES
    (2, '아스텔사가',
     '마물이 주기적으로 나타나는 위험한 땅이자, 모험과 탐험이 살아 숨 쉬는 판타지 세계입니다. 검과 마법을 익힌 이들이 던전 깊은 곳의 보물을 좇고, 동료를 모아 미궁을 탐험합니다. 요정과 드래곤 같은 신비로운 존재들도 이 땅 곳곳에 살아가고 있습니다.',
     '판타지, 모험',
     1000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    (3, '마법생물 국립차원',
     '범차원 관리국이 멸종위기 마법생물을 보존하기 위해 만든 인공 차원입니다. 드래곤부터 스핑크스, 이름 모를 신비한 생물들까지 다양한 종이 이곳에서 공존하며 살아갑니다.',
     '판타지, 생태',
     1000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 2. 봇 캐릭터 5명 생성 (관리자 계정 1000 소유)
INSERT INTO characters (id, user_id, world_id, name, bio, created_at, updated_at)
VALUES
    (1003, 1000, 2, '그론',
     '아스텔사가 모험가 길드의 길드마스터. 한때 이름을 날린 버서커였고, 지금은 길드를 이끌며 후배들을 챙긴다.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    (1004, 1000, 2, '리안',
     '전설 속 용사를 꿈꾸는 아스텔사가의 견습 모험가. 오늘도 씩씩하게 퀘스트를 나선다.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    (1005, 1000, 2, '피오',
     '마을 상점가에서 포션을 파는 손가락만 한 요정. 매일 아침 미궁 근처에서 재료를 채집하고 포션을 연구한다.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    (1006, 1000, 3, '벨루가르',
     '마법생물 국립차원을 관리하는 고대 드래곤. 낮잠을 즐기며, 거대 종 간 분쟁이 생기면 직접 중재한다.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    (1007, 1000, 3, '노엘',
     '범차원 관리국 소속, 마법생물 국립차원의 보호소 소장. 심해부터 하늘까지, 매일 마법생물의 생태를 관찰하고 기록한다.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);