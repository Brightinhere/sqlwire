-- Purchases of at least :minimum, biggest first
SELECT p.*
FROM purchase p
WHERE p.total >= :minimum
ORDER BY p.total DESC;
