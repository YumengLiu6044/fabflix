#!/bin/bash

echo -n "MySQL root password: "
read -s MYSQL_PWD
echo

mysql -u mytestuser -p"${MYSQL_PWD}" < ./src/scripts/createtable.sql
mysql -u mytestuser -p"${MYSQL_PWD}" -e "SET GLOBAL autocommit = 0;"
mysql -u mytestuser -p"${MYSQL_PWD}" moviedb <  ./csv_package/movie-data.sql
mysql -u mytestuser -p"${MYSQL_PWD}" -e "COMMIT; SET GLOBAL autocommit = 1;" moviedb
mysql -u mytestuser -p"${MYSQL_PWD}" moviedb <  ./src/scripts/altertable.sql
mysql -u mytestuser -p"${MYSQL_PWD}" moviedb <  ./src/scripts/stored-procedures.sql

mvn compile
mvn exec:java -Dexec.cleanupDaemonThreads=false -Dexec.mainClass="scripts.UpdateSecurePassword"
mvn exec:java -Dexec.cleanupDaemonThreads=false -Dexec.mainClass="scripts.AddEmployeeTable"
mvn exec:java -Dexec.cleanupDaemonThreads=false -Dexec.mainClass="scripts.LoadCSVData"