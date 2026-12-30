# Art Gallery Database Management System

A Java Swing desktop application connected to a MySQL database for managing art gallery inventory.

## Features
- Add, search, update, and delete artworks
- View all artworks in a table
- Track artist ID, exhibition ID, price, type, and availability
- JDBC connection to MySQL with prepared statements

## Tech Stack
- Java (Swing GUI)
- MySQL
- JDBC

## Screenshots
![Insert artwork](screenshots/Java_Insert.png)
![Search artwork](screenshots/Java_Select.png)
![Update artwork](screenshots/Java_Update.png)
![Delete artwork](screenshots/Java_Delete.png)

## Setup
1. Create a MySQL database and artwork table.
2. Set your database credentials as environment variables or update the connection settings in `src/GalleryApp.java`.
3. Compile and run:
```bash
javac -cp .:mysql-connector-j.jar src/*.java
java -cp .:mysql-connector-j.jar:src GalleryApp
```

## Author
Rojin Bozorgi — Computer Science (Data Science), Northeastern Illinois University
