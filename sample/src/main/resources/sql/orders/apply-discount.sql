UPDATE purchase
SET total = total - :discount
WHERE total >= :minimum;
