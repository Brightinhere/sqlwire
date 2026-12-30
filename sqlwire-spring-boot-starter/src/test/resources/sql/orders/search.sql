SELECT * FROM orders
WHERE customer LIKE %:text% AND customer IN :customers
  AND CURRENT_DATE > CURRENT_DATE - INTERVAL :days DAY;
