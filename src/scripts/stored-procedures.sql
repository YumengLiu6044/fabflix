# Init helper table for max star_id
DROP TABLE IF EXISTS star_id_counter;
CREATE TABLE star_id_counter (
    last_id INT UNSIGNED NOT NULL
);
INSERT INTO star_id_counter(last_id)
SELECT IFNULL(MAX(CAST(SUBSTR(id, 3) AS UNSIGNED)), 0)
FROM stars;

# Init helper table for max movie_id
DROP TABLE IF EXISTS movie_id_counter;
CREATE TABLE movie_id_counter (
    last_id INT UNSIGNED NOT NULL
);
INSERT INTO movie_id_counter(last_id)
SELECT IFNULL(MAX(CAST(SUBSTR(id, 3) AS UNSIGNED)), 0)
FROM movies;

# Remove existing stored procedures
DROP PROCEDURE IF EXISTS add_star;
DROP PROCEDURE IF EXISTS add_movie;

# Add procedures
DELIMITER $$
CREATE PROCEDURE add_star(
    IN star_name VARCHAR(100),
    IN star_birth_year INT,
    OUT new_id VARCHAR(10)
)
BEGIN
    DECLARE next_num INT;
    DECLARE next_id VARCHAR(10);

    START TRANSACTION;
    SELECT last_id INTO next_num FROM star_id_counter FOR UPDATE;
    SET next_num = next_num + 1;
    UPDATE star_id_counter SET last_id = next_num;
    COMMIT;

    SET next_id = CONCAT('nm', LPAD(next_num, 7, '0'));

    INSERT INTO stars(id, name, birthYear)
    VALUES (next_id, star_name, star_birth_year);

    SET new_id = next_id;
END $$

CREATE PROCEDURE add_movie(
    IN movie_title VARCHAR(100),
    IN movie_year INT,
    IN movie_director VARCHAR(100),
    IN star_name VARCHAR(100),
    IN genre_name VARCHAR(32),
    OUT inserted_movie_id VARCHAR(10),
    OUT inserted_star_id VARCHAR(10),
    OUT inserted_genre_id INT
)
BEGIN
    DECLARE next_num INT;
    DECLARE next_movie_id VARCHAR(10);

    DECLARE star_id VARCHAR(10);
    DECLARE genre_id INT;

    # Get the next movie id and increment table
    START TRANSACTION;
    SELECT last_id INTO next_num FROM movie_id_counter FOR UPDATE;
    SET next_num = next_num + 1;
    UPDATE movie_id_counter SET last_id = next_num;

    SET next_movie_id = CONCAT('tt', LPAD(next_num, 7, '0'));

    # Insert into movies
    INSERT INTO movies VALUES
        (
            next_movie_id,
            movie_title,
            movie_year,
            movie_director,
            RAND() * 20 + 20
        )
    ;
    COMMIT;

    # Add star if not exists
    SELECT S.id INTO star_id FROM stars S WHERE S.name = star_name LIMIT 1;
    IF star_id IS NULL THEN
        CALL add_star(star_name, NULL, star_id);
    END IF;

    # Add genre if not exists
    SELECT G.id INTO genre_id FROM genres G WHERE G.name = genre_name LIMIT 1;
    IF genre_id IS NULL THEN
        INSERT INTO genres(name) VALUES (genre_name);
        SET genre_id = LAST_INSERT_ID();
    END IF;

    # Link foreign keys
    INSERT INTO stars_in_movies VALUES (star_id, next_movie_id);
    INSERT INTO genres_in_movies VALUES (genre_id, next_movie_id);

    # Return inserted ids
    SET inserted_movie_id = next_movie_id;
    SET inserted_star_id = star_id;
    SET inserted_genre_id = genre_id;

END $$
DELIMITER ;

DROP FUNCTION IF EXISTS edrec;
CREATE FUNCTION edrec RETURNS INTEGER SONAME 'libedrec.so';