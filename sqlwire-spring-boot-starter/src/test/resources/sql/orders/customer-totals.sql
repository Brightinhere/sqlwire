WITH totals AS (
    SELECT customer, SUM(total) AS total
    FROM orders
    GROUP BY customer
)
SELECT customer, total
FROM totals
ORDER BY total DESC;
