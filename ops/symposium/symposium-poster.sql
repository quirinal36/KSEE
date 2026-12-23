-- 학술대회 포스터를 관리자 화면에서 수정하기 위한 테이블. 새 WAR를 배포하기 전에 실행한다.
-- 2027-winter-posters/의 WebP 6개를 업로드 폴더(tomcat/webapps/repository/upload)에 먼저 복사한다.
CREATE TABLE IF NOT EXISTS SymposiumPoster (
    symposiumId    INT          NOT NULL,
    sortOrder      INT          NOT NULL,
    name           VARCHAR(60)  NOT NULL,
    width          INT          NOT NULL,
    height         INT          NOT NULL,
    description    VARCHAR(300) NOT NULL DEFAULT '',
    description_en VARCHAR(300) NOT NULL DEFAULT '',
    PRIMARY KEY (symposiumId, sortOrder)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 제20회 동계심포지엄에 현재 표시 중인 세 장. 이미 등록된 포스터가 있으면 추가하지 않는다.
INSERT INTO SymposiumPoster (symposiumId, sortOrder, name, width, height, description, description_en)
SELECT 45, seed.sortOrder, seed.name, 2240, 3168, seed.description, seed.description_en
FROM (
    SELECT 1 AS sortOrder, 'e5b25048-1408-49c5-89a0-c31da597ae48.webp' AS name,
           '제20회 한국효소공학연구회 동계심포지엄 포스터. 2027년 2월 18일부터 20일까지 제주 썬호텔 3층 더볼룸' AS description,
           '20th KSEE Winter Symposium poster. February 18–20, 2027, Jeju Sun Hotel, 3rd floor' AS description_en
    UNION ALL
    SELECT 2, 'ad688c6e-cd23-49cf-afcd-dec68a91f880.webp',
           '2월 18일부터 20일까지의 심포지엄 시간표와 등록 안내',
           'Symposium program for February 18–20 and registration information'
    UNION ALL
    SELECT 3, 'db53ae6d-06b5-464f-9de9-41fe3d5761ce.webp',
           '제주 썬호텔 숙박 요금 및 예약 안내. 2027년 1월 29일 오후 4시 예약 마감',
           'Jeju Sun Hotel rates and booking instructions. Reservations close January 29, 2027 at 4 pm KST'
) seed
WHERE NOT EXISTS (SELECT 1 FROM SymposiumPoster existing WHERE existing.symposiumId = 45);
