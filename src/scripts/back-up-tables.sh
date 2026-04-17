echo -n "MySQL root password: "
read -s MYSQL_PWD
echo

mysqldump -u mytestuser -p"${MYSQL_PWD}" moviedb > ./csv_package/moviedb-copy.sql
