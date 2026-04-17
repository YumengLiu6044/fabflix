DROP DATABASE IF EXISTS moviedb;
CREATE DATABASE IF NOT EXISTS moviedb;
USE moviedb;

CREATE TABLE movies (
    id       VARCHAR(10)  PRIMARY KEY CHECK ( LENGTH(id) > 0 ),
    title    VARCHAR(100) NOT NULL,
    year     INTEGER      NOT NULL,
    director VARCHAR(100) NOT NULL,
    UNIQUE KEY (title, year, director),
    FULLTEXT (title)
);
CREATE INDEX year_idx ON movies(year);
CREATE INDEX director_idx ON movies(director);

CREATE TABLE stars (
    id VARCHAR(10) PRIMARY KEY CHECK ( LENGTH(id) > 0 ),
    name VARCHAR(100) NOT NULL,
    birthYear INTEGER
);
CREATE INDEX name_idx ON stars(name);

CREATE TABLE stars_in_movies (
    starId VARCHAR(10) NOT NULL,
    movieId VARCHAR(10) NOT NULL,
    FOREIGN KEY (starId) REFERENCES stars(id) ON DELETE CASCADE,
    FOREIGN KEY (movieId) REFERENCES movies(id) ON DELETE CASCADE,
    PRIMARY KEY (starId, movieId)
);

CREATE TABLE genres (
    id INTEGER PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL
);

CREATE TABLE genres_in_movies (
    genreId INTEGER NOT NULL,
    movieId VARCHAR(10) NOT NULL,
    FOREIGN KEY (genreId) REFERENCES genres(id) ON DELETE CASCADE,
    FOREIGN KEY (movieId) REFERENCES movies(id) ON DELETE CASCADE,
    PRIMARY KEY (genreId, movieId)
);

CREATE TABLE creditcards (
    id VARCHAR(20) PRIMARY KEY,
    firstName VARCHAR(50) NOT NULL,
    lastName VARCHAR(50) NOT NULL,
    expiration DATE NOT NULL
);

CREATE TABLE customers (
    id INTEGER PRIMARY KEY AUTO_INCREMENT,
    firstName VARCHAR(50) NOT NULL,
    lastName VARCHAR(50) NOT NULL,
    ccId VARCHAR(20) NOT NULL,
    address VARCHAR(200) NOT NULL,
    email VARCHAR(50) NOT NULL,
    password VARCHAR(20) NOT NULL,
    FOREIGN KEY (ccId) REFERENCES creditcards(id) ON DELETE CASCADE
);
CREATE INDEX email_idx ON customers(email);

CREATE TABLE sales (
    id INTEGER PRIMARY KEY AUTO_INCREMENT,
    customerId INTEGER NOT NULL,
    movieId VARCHAR(10) NOT NULL,
    saleDate DATE NOT NULL,

    FOREIGN KEY (customerId) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (movieId) REFERENCES movies(id) ON DELETE CASCADE
);

CREATE TABLE ratings (
    movieId VARCHAR(10) PRIMARY KEY,
    rating FLOAT NOT NULL,
    numVotes INTEGER NOT NULL,

    FOREIGN KEY (movieId) REFERENCES movies(id)
);
CREATE INDEX rating_idx ON ratings(rating);