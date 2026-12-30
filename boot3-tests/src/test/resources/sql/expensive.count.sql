SELECT COUNT(*)
FROM item i
WHERE i.price >= :minimum;
