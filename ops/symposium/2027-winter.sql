-- 제20회 동계심포지엄. 같은 이름이나 같은 시작일의 국내 학술대회가 있으면 덮어쓰지 않는다.
INSERT INTO Symposium
    (title, place, title_en, place_en, startDate, finishDate, applyStart, applyFinish, sympType)
SELECT draft.title, draft.place, '', '', draft.startDate, draft.finishDate,
       draft.applyStart, draft.applyFinish, 1
FROM (
    SELECT '제20회 한국효소공학연구회 동계심포지엄' AS title,
           '제주 썬호텔 3층 더볼룸' AS place,
           DATE '2027-02-18' AS startDate,
           DATE '2027-02-20' AS finishDate,
           DATE '2026-12-16' AS applyStart,
           DATE '2027-01-31' AS applyFinish
) draft
LEFT JOIN Symposium existing
       ON existing.sympType = 1
      AND (existing.title = draft.title OR existing.startDate = draft.startDate)
WHERE existing.id IS NULL;
