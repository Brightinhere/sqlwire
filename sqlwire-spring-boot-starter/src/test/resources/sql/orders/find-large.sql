-- Don't let this apostrophe, or :this, or a ? be taken for a parameter
SELECT o.*
FROM orders o
WHERE o.total >= :minimum /* inclusive */
ORDER BY o.total DESC; -- biggest first
