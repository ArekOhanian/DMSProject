## developed by
Arek Ohanian
Nabin Thapa
Emma Kwafo

# SmartHomeHub
This is a JavaFX desktop application demoing a management software for a MYSQL database

# Requirements

-Java JDK 17 or newer (you can check your java version by running 'java -version')
- Apachie Maven 3.8 or newer (you can check with 'mvn -version')
-MySQL Server 8.x, running on your machine

# setup
# 1. get the code

```
git clone https://github.com/<ArekOhanian>/<DBMSProject>.git
cd <DBMSProject>
```

# 2. Create the Database
DBMSProject.sql drops and recreates a database name dbmsproject if you have a database with that name back it up first

run the script against your MySQL server (use whatever port you like, default is 3306):

```
mysql -u root -p -P 3306 < DBMSProject.sql
```

or open the provided sql file in MySQL workbench and run the script it will create the nessesary tables trigers and sample data

## 3. Configure the database connection

copy the example config from the resources folder and edit it


then in src/main/resources/db.properties, set 

url 'jdbc:mysql://localhost:<port>/dbmsproject?...' change the port to the one you are using for your database
user  your MySQL username
password your MySQL password

this file is in the gitignore so it should not commit your password

# running the application

From the folder that contains the pom.xml

run 'mvn clean javafx:run' in the terminal

## Built with

Java 17, JavaFX 21, Maven, MySQL 8, JDBC
