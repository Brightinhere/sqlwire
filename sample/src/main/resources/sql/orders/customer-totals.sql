-- What each customer spent, and their share of all sales
WITH totals AS (
    SELECT customer, SUM(total) AS spent
    FROM purchase
    GROUP BY customer
)
SELECT customer,
       spent,
       ROUND(100 * spent / SUM(spent) OVER ()) AS percentage
FROM totals
ORDER BY spent DESC;
