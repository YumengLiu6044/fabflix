echo -n "MySQL root password: "
read -s MYSQL_PWD
echo

mysql -u mytestuser -p"${MYSQL_PWD}" moviedb < ./csv_package/moviedb-copy.sql
