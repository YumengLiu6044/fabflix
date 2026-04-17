# Table modifications for project 2
# Movies table
ALTER TABLE movies
ADD COLUMN price DOUBLE;

UPDATE movies
SET price = RAND() * 20 + 20
WHERE price IS NULL;

# Sales table
ALTER TABLE sales
ADD COLUMN quantity INT NOT NULL DEFAULT 1,
ADD COLUMN group_id VARCHAR(36) NOT NULL DEFAULT '';

CREATE INDEX sales_group_id ON sales(group_id);

UPDATE sales
SET group_id = UUID()
WHERE 1=1;

