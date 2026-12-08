-- 봇 DM의 Gemini 호출 횟수를 하루 단위로 센다 (태평양 시간 날짜 기준)
-- scope: 'key:daon' 같은 키 그룹, 'user:123' 같은 사용자(계정)
CREATE TABLE dm_bot_usage (
                              scope       VARCHAR(50) NOT NULL,
                              usage_date  DATE        NOT NULL,
                              call_count  INT         NOT NULL DEFAULT 0,

                              PRIMARY KEY (scope, usage_date)
);